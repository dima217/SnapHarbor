#include <jni.h>
#include <smb2/libsmb2.h>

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

    smb2_destroy_context(smb2);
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

    smb2_set_version(smb2, SMB2_VERSION_ANY3);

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