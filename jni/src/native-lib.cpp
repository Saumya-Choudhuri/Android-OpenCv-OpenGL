#include <jni.h>
#include <android/log.h>
#include <cstdint>
#include <opencv2/imgproc.hpp>
#include <opencv2/core.hpp>

namespace {
constexpr const char* TAG = "EdgeProcessorNative";
constexpr int MODE_RAW = 0;
constexpr int MODE_EDGE = 1;

void processFrame(uint8_t* input, uint8_t* output, int width, int height, int mode) {
    const int yuvHeight = height + height / 2;
    cv::Mat yuv(yuvHeight, width, CV_8UC1, input);
    cv::Mat rgba(height, width, CV_8UC4, output);
    cv::cvtColor(yuv, rgba, cv::COLOR_YUV2RGBA_NV21);

    if (mode == MODE_EDGE) {
        cv::Mat gray;
        cv::cvtColor(rgba, gray, cv::COLOR_RGBA2GRAY);
        cv::Mat edges;
        cv::Canny(gray, edges, 80.0, 160.0);
        cv::cvtColor(edges, rgba, cv::COLOR_GRAY2RGBA);
    }
}
}

extern "C" JNIEXPORT void JNICALL
Java_com_saumya_edgeviewer_processing_NativeFrameProcessor_process(
        JNIEnv* env,
        jobject /* this */,
        jbyteArray inputArray,
        jbyteArray outputArray,
        jint width,
        jint height,
        jint mode) {
    const int expectedInput = width * height * 3 / 2;
    const int expectedOutput = width * height * 4;

    if (env->GetArrayLength(inputArray) < expectedInput || env->GetArrayLength(outputArray) < expectedOutput) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Invalid buffer sizes for processing");
        return;
    }

    jboolean isCopy = JNI_FALSE;
    auto* inputData = reinterpret_cast<uint8_t*>(env->GetByteArrayElements(inputArray, &isCopy));
    auto* outputData = reinterpret_cast<uint8_t*>(env->GetByteArrayElements(outputArray, nullptr));

    try {
        processFrame(inputData, outputData, width, height, mode);
    } catch (const cv::Exception& error) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "OpenCV failure: %s", error.what());
    }

    env->ReleaseByteArrayElements(inputArray, reinterpret_cast<jbyte*>(inputData), JNI_ABORT);
    env->ReleaseByteArrayElements(outputArray, reinterpret_cast<jbyte*>(outputData), 0);
}
