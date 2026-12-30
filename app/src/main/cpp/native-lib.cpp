#include <jni.h>
#include <smb2/smb2.h>
#include <smb2/libsmb2.h>
#include <thread>
#include <atomic>
#include <map>
#include <mutex>
#include <poll.h>
#include <cerrno>
#include <vector>
#include <string>
#include <cstring>
#include <chrono>

static std::mutex g_smb2Mutex;
static std::mutex g_loopMutex;

struct ConnectCallbackContext {
    JavaVM* jvm;
    jobject javaCallback;
    jmethodID onConnectResult;
};

void connect_callback(struct smb2_context *smb2, int status,
        void *command_data, void *private_data) {

    auto* ctx = static_cast<ConnectCallbackContext*>(private_data);
    if (!ctx) {
        return;
    }

    bool isError = (status != 0);
    const char* errorMessage = nullptr;

    if (isError) {
        int err = nterror_to_errno(status);

        const char* nStr = nterror_to_str(status);

        errorMessage = smb2_get_error(smb2);

        if (!errorMessage || errorMessage[0] == '\0') {
            errorMessage = nStr;
        }

        (void)err;
    }

    JNIEnv* env = nullptr;
    bool attached = false;

    if (ctx->jvm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        if (ctx->jvm->AttachCurrentThread(&env, nullptr) != JNI_OK) {
            delete(ctx);
            return;
        }
        attached = true;
    }

    if (env && ctx->javaCallback && ctx->onConnectResult) {
        jboolean jSuccess = isError ? JNI_FALSE : JNI_TRUE;
        jstring jErrorMessage = nullptr;

        if (isError && errorMessage) {
            jErrorMessage = env->NewStringUTF(errorMessage);
        }

        env->CallVoidMethod(ctx->javaCallback,
                            ctx->onConnectResult,
                            jSuccess,
                            jErrorMessage
                            );

        if (env->ExceptionCheck()) {
            env->ExceptionDescribe();
            env->ExceptionClear();
        }

        if (jErrorMessage) {
            env->DeleteLocalRef(jErrorMessage);
        }
    }

    if (env && ctx->javaCallback) {
        env->DeleteGlobalRef(ctx->javaCallback);
    }

    if (attached) {
        ctx->jvm->DetachCurrentThread();
    }
    delete ctx;
}

struct SmbFileEntry {
    std::string name;
    std::string path;
    uint64_t size = 0;
    uint64_t modifiedTime = 0;
    bool isDirectory = false;
};

struct ListFilesCallbackContext {
    JavaVM* jvm;
    jobject javaCallback;
    jmethodID onListFilesResult;

    std::vector<SmbFileEntry> files;
    std::string parentPath;
};

static jclass g_SmbFileInfoCls = nullptr;

static void cacheSmbFileInfoClass(JNIEnv* env) {
    if (g_SmbFileInfoCls != nullptr) return;

    jclass local = env->FindClass("com/example/snapharbor/network/smb/SmbFileInfo");
    if (!local) {
        env->ExceptionClear();
        return;
    }
    g_SmbFileInfoCls = static_cast<jclass>(env->NewGlobalRef(local));
    env->DeleteLocalRef(local);
}

static jobjectArray buildSmbFileInfoArray(
        JNIEnv* env,
        const std::vector<SmbFileEntry>& entries
) {
    if (!env) return nullptr;


    jclass cls = g_SmbFileInfoCls;
    if (!cls) return nullptr;

    jmethodID ctor = env->GetMethodID(
            cls, "<init>",
            "(Ljava/lang/String;Ljava/lang/String;ZJ)V");
    if (!ctor) {
        return nullptr;
    }

    const auto n = static_cast<jsize>(entries.size());
    jobjectArray arr = env->NewObjectArray(n, cls, nullptr);
    if (!arr) {
        return nullptr;
    }

    for (jsize i = 0; i < n; ++i) {
        const SmbFileEntry& e = entries[static_cast<size_t>(i)];

        jstring jName = env->NewStringUTF(e.name.c_str());
        jstring jPath = env->NewStringUTF(e.path.c_str());
        if (!jName || !jPath) {
            if (jName) env->DeleteLocalRef(jName);
            if (jPath) env->DeleteLocalRef(jPath);
            continue;
        }

        jobject obj = env->NewObject(
                cls, ctor,
                jName,
                jPath,
                e.isDirectory ? JNI_TRUE : JNI_FALSE,
                static_cast<jlong>(e.size)
        );

        env->DeleteLocalRef(jName);
        env->DeleteLocalRef(jPath);

        if (obj != nullptr) {
            env->SetObjectArrayElement(arr, i, obj);
            env->DeleteLocalRef(obj);
        }

        if (env->ExceptionCheck()) {
            env->ExceptionDescribe();
            env->ExceptionClear();
        }
    }

    return arr;
}

static std::string joinSmbPath(const std::string& parent, const char* name) {
    if (!name || name[0] == '\0') return parent;

    std::string p = parent;
    while (!p.empty() && (p.front() == '/' || p.front() == '\\')) {
        p.erase(p.begin());
    }

    if (p.empty()) {
        return {name};
    }
    if (p.back() == '/' || p.back() == '\\') {
        return p + name;
    }
    return p + "/" + name;
}

static bool isDotEntry(const char* name) {
    return name && (std::strcmp(name, ".") == 0 || std::strcmp(name, "..") == 0);
}

void list_files_callback(struct smb2_context* smb2, int status, void* command_data, void* private_data) {
    auto* ctx = static_cast<ListFilesCallbackContext*>(private_data);

    if (!ctx) {
        return;
    }

    const char* errorMessage = nullptr;

    bool isError = (status != 0);

    if (isError) {
        int err = nterror_to_errno(status);
        const char* nStr = nterror_to_str(status);

        errorMessage = smb2_get_error(smb2);

        if (!errorMessage || errorMessage[0] == '\0') {
            errorMessage = nStr;
        }

        (void)err;
    }

    if (!isError && command_data != nullptr) {
        auto* dir = static_cast<struct smb2dir*>(command_data);

        struct smb2dirent* ent;
        while ((ent = smb2_readdir(smb2, dir)) != nullptr) {
            if (isDotEntry(ent->name)) continue;

            SmbFileEntry e;
            e.name = ent->name;
            e.path = joinSmbPath(ctx->parentPath, ent->name);
            e.isDirectory = (ent->st.smb2_type == SMB2_TYPE_DIRECTORY);
            e.size = static_cast<long long>(ent->st.smb2_size);
            ctx->files.push_back(std::move(e));
        }

        smb2_closedir(smb2, dir);
    }

    JNIEnv* env = nullptr;
    bool attached = false;

    if (ctx->jvm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        if (ctx->jvm->AttachCurrentThread(&env, nullptr) != JNI_OK) {
            delete ctx;
            return;
        }
        attached = true;
    }

    if (env && ctx->javaCallback && ctx->onListFilesResult) {
        jboolean jSuccess = status != 0 ? JNI_FALSE : JNI_TRUE;
        jstring jErrorMessage = nullptr;

        if (isError && errorMessage) {
            jErrorMessage = env->NewStringUTF(errorMessage);
        }


        jobjectArray jFiles = isError
                              ? nullptr
                              : buildSmbFileInfoArray(env, ctx->files);

        env->CallVoidMethod(ctx->javaCallback,
                            ctx->onListFilesResult,
                            jSuccess,
                            jErrorMessage,
                            jFiles
        );

        if (env->ExceptionCheck()) {
            env->ExceptionDescribe();
            env->ExceptionClear();
        }

        if (jErrorMessage) {
            env->DeleteLocalRef(jErrorMessage);
        }
        if (jFiles) {
            env->DeleteLocalRef(jFiles);
        }
    }

    if (env && ctx->javaCallback) {
        env->DeleteGlobalRef(ctx->javaCallback);
    }
    if (attached) {
        ctx->jvm->DetachCurrentThread();
    }
    delete(ctx);
}

extern "C"
JNIEXPORT jlong JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeCreateContext(
        JNIEnv* env,
        jobject /* this */
) {
    struct smb2_context* smb2 = smb2_init_context();

    if (smb2 == nullptr) {
        return 0;
    }

    return reinterpret_cast<jlong>(smb2);
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeVersion(
        JNIEnv* env,
        jobject /* this */
) {
    return env->NewStringUTF("SnapHarbor native library loaded!");
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeSetVersion(
        JNIEnv* env,
        jobject /* this */,
        jlong contextHandle
) {
    auto* smb2 = reinterpret_cast<struct smb2_context*>(contextHandle);

    if (smb2 == nullptr) {
        return JNI_FALSE;
    }

    {
        std::lock_guard<std::mutex> lock(g_smb2Mutex);
        smb2_set_version(smb2, SMB2_VERSION_ANY3);
    }

    return JNI_TRUE;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeConnectShare(
     JNIEnv* env,
     jobject,
     jlong contextHandle,
     jstring server,
     jstring share,
     jstring username,
     jstring password
) {
    auto* smb2 = reinterpret_cast<struct smb2_context*>(contextHandle);

    if (smb2 == nullptr ||
        server == nullptr ||
        share == nullptr ||
        username == nullptr ||
        password == nullptr) {
        return -1;
    }

    const char* serverStr = env->GetStringUTFChars(server, nullptr);
    const char* shareStr = env->GetStringUTFChars(share, nullptr);
    const char* usernameStr = env->GetStringUTFChars(username, nullptr);
    const char* passwordStr = env->GetStringUTFChars(password, nullptr);

    if (serverStr == nullptr || shareStr == nullptr ||
        usernameStr == nullptr || passwordStr == nullptr) {

        if (serverStr) env->ReleaseStringUTFChars(server, serverStr);
        if (shareStr) env->ReleaseStringUTFChars(share, shareStr);
        if (usernameStr) env->ReleaseStringUTFChars(username, usernameStr);
        if (passwordStr) env->ReleaseStringUTFChars(password, passwordStr);

        return -1;
    }

    smb2_set_password(smb2, passwordStr);

    int result = smb2_connect_share(
            smb2,
            serverStr,
            shareStr,
            usernameStr
    );

    env->ReleaseStringUTFChars(server, serverStr);
    env->ReleaseStringUTFChars(share, shareStr);
    env->ReleaseStringUTFChars(username, usernameStr);
    env->ReleaseStringUTFChars(password, passwordStr);

    return result;
}

struct EventLoopState {
    struct smb2_context* smb2{};
    std::atomic<bool> stop{false};
    std::thread* thread = nullptr;
};

static void eventLoopMain(EventLoopState* state) {
    while (!state->stop.load()) {
        struct pollfd pfd{};

        {
            std::lock_guard<std::mutex> lock(g_smb2Mutex);
            pfd.fd = smb2_get_fd(state->smb2);
            pfd.events = static_cast<short>(smb2_which_events(state->smb2));
        }

        if (pfd.fd < 0) {
            std::this_thread::sleep_for(std::chrono::milliseconds(10));
            continue;
        }

        int rc = poll(&pfd, 1, 100);
        if (rc < 0) {
            if (errno == EINTR) continue;
            break;
        }
        if (rc == 0) continue;

        {
            std::lock_guard<std::mutex> lock(g_smb2Mutex);
            if (smb2_service(state->smb2, pfd.revents) < 0) continue;
        }
    }
}

static std::map<struct smb2_context*, EventLoopState*> g_loops;

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeStartEventLoop(
        JNIEnv*, jobject, jlong contextHandle) {
    auto* smb2 = reinterpret_cast<struct smb2_context*>(contextHandle);
    if (!smb2) return JNI_FALSE;

    std::lock_guard<std::mutex> lock(g_loopMutex);
    if (g_loops.count(smb2)) return JNI_TRUE;

    auto* state = new EventLoopState();
    state->smb2 = smb2;
    state->stop.store(false);
    state->thread = new std::thread(eventLoopMain, state);
    g_loops[smb2] = state;
    return JNI_TRUE;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeStopEventLoop(
        JNIEnv*, jobject, jlong contextHandle) {
    auto* smb2 = reinterpret_cast<struct smb2_context*>(contextHandle);
    if (!smb2) return;

    EventLoopState* state = nullptr;
    {
        std::lock_guard<std::mutex> lock(g_loopMutex);
        auto it = g_loops.find(smb2);
        if (it == g_loops.end()) return;
        state = it->second;
        g_loops.erase(it);
    }

    state->stop.store(true);
    if (state->thread && state->thread->joinable()) {
        state->thread->join();
    }
    delete state->thread;
    delete state;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeConnectShareAsync(
        JNIEnv* env,
        jobject /* this */,
        jlong contextHandle,
        jstring server,
        jstring share,
        jstring username,
        jstring password,
        jobject javaCallback
) {

    auto* smb2 = reinterpret_cast<struct smb2_context*>(contextHandle);
    if (smb2 == nullptr ||
        server == nullptr ||
        share == nullptr ||
        username == nullptr ||
        password == nullptr ||
        javaCallback == nullptr) {
        return -1;
    }

    JavaVM* jvm = nullptr;
    if (env->GetJavaVM(&jvm) != JNI_OK || jvm == nullptr) {
        return -1;
    }

    jclass cls = env->GetObjectClass(javaCallback);
    if (cls == nullptr) {
        return -1;
    }
    jmethodID onConnectResult = env->GetMethodID(
            cls,
            "onConnectResult",
            "(ZLjava/lang/String;)V"
    );
    env->DeleteLocalRef(cls);
    if (onConnectResult == nullptr) {
        return -1;
    }

    auto* ctx = new ConnectCallbackContext();
    ctx->jvm = jvm;
    ctx->javaCallback = env->NewGlobalRef(javaCallback);
    ctx->onConnectResult = onConnectResult;

    if (ctx->javaCallback == nullptr) {
        delete ctx;
        return -1;
    }

    const char* serverStr = env->GetStringUTFChars(server, nullptr);
    const char* shareStr = env->GetStringUTFChars(share, nullptr);
    const char* usernameStr = env->GetStringUTFChars(username, nullptr);
    const char* passwordStr = env->GetStringUTFChars(password, nullptr);

    if (!serverStr || !shareStr || !usernameStr || !passwordStr) {
        if (serverStr) env->ReleaseStringUTFChars(server, serverStr);
        if (shareStr) env->ReleaseStringUTFChars(share, shareStr);
        if (usernameStr) env->ReleaseStringUTFChars(username, usernameStr);
        if (passwordStr) env->ReleaseStringUTFChars(password, passwordStr);
        env->DeleteGlobalRef(ctx->javaCallback);
        delete ctx;
        return -1;
    }

    int rc;
    {
    std::lock_guard<std::mutex> lock(g_smb2Mutex);
    smb2_set_password(smb2, passwordStr);

    rc = smb2_connect_share_async(
            smb2,
            serverStr,
            shareStr,
            usernameStr,
            connect_callback,
            ctx
    );
    }

    env->ReleaseStringUTFChars(server, serverStr);
    env->ReleaseStringUTFChars(share, shareStr);
    env->ReleaseStringUTFChars(username, usernameStr);
    env->ReleaseStringUTFChars(password, passwordStr);

    if (rc < 0) {
        env->DeleteGlobalRef(ctx->javaCallback);
        delete ctx;
        return rc;
    }

    return 0;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeListFiles(
        JNIEnv* env,
        jobject /* this */,
        jlong contextHandle,
        jstring path,
        jobject javaCallback
) {
    auto* smb2 = reinterpret_cast<struct smb2_context*>(contextHandle);
    if (smb2 == nullptr || path == nullptr || javaCallback == nullptr) {
        return -1;
    }

    JavaVM* jvm = nullptr;
    if (env->GetJavaVM(&jvm) != JNI_OK || jvm == nullptr) {
        return -1;
    }

    cacheSmbFileInfoClass(env);
    if (g_SmbFileInfoCls == nullptr) {
        return -1;
    }

    jclass cls = env->GetObjectClass(javaCallback);
    if (cls == nullptr) {
        return -1;
    }
    jmethodID onListFilesResult = env->GetMethodID(
            cls,
            "onListFilesResult",
            "(ZLjava/lang/String;[Lcom/example/snapharbor/network/smb/SmbFileInfo;)V"
    );
    env->DeleteLocalRef(cls);
    if (onListFilesResult == nullptr) {
        return -1;
    }

    const char* pathStr = env->GetStringUTFChars(path, nullptr);
    if (pathStr == nullptr) {
        return -1;
    }

    auto* ctx = new ListFilesCallbackContext();
    ctx->jvm = jvm;
    ctx->javaCallback = env->NewGlobalRef(javaCallback);
    ctx->onListFilesResult = onListFilesResult;
    ctx->parentPath = pathStr;

    if (ctx->javaCallback == nullptr) {
        env->ReleaseStringUTFChars(path, pathStr);
        delete ctx;
        return -1;
    }

    int rc;
    {
        std::lock_guard<std::mutex> lock(g_smb2Mutex);
        rc = smb2_opendir_async(smb2, pathStr, list_files_callback, ctx);
    }

    env->ReleaseStringUTFChars(path, pathStr);

    if (rc < 0) {
        env->DeleteGlobalRef(ctx->javaCallback);
        delete ctx;
        return rc;
    }

    return 0;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_example_snapharbor_jni_NativeBridge_nativeDestroyContext(
        JNIEnv* env,
        jobject /* this */,
        jlong contextHandle
) {
    auto* smb2 = reinterpret_cast<struct smb2_context*>(contextHandle);

    if (smb2 == nullptr) {
        return;
    }


    std::lock_guard<std::mutex> loopLock(g_loopMutex);
    if (g_loops.count(smb2)) {
        return;
    }

    std::lock_guard<std::mutex> smbLock(g_smb2Mutex);
    smb2_destroy_context(smb2);
}