package com.saumya.edgeviewer.processing

import android.util.Log

class NativeFrameProcessor {

    init {
        runCatching {
            System.loadLibrary("edge_processor")
        }.onFailure { error ->
            Log.e(TAG, "Failed to load native library", error)
        }
    }

    fun processFrame(nv21: ByteArray, width: Int, height: Int, mode: DisplayMode): ByteArray {
        val output = ByteArray(width * height * 4)
        process(nv21, output, width, height, mode.ordinal)
        return output
    }

    private external fun process(
        input: ByteArray,
        output: ByteArray,
        width: Int,
        height: Int,
        mode: Int
    )

    companion object {
        private const val TAG = "NativeFrameProcessor"
    }
}
