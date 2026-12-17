#include <jni.h>
#include <smb2/libsmb2.h>

extern "C"
JNIEXPORT jlong JNICALL
Java_com_example_snapharbor_NativeBridge_nativeCreateContext(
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
Java_com_example_snapharbor_NativeBridge_nativeVersion(
        JNIEnv* env,
        jobject /* this */
) {
    return env->NewStringUTF("SnapHarbor native library loaded!");
}