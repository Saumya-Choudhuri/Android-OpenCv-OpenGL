package com.saumya.edgeviewer.processing

import kotlin.math.roundToInt

class FrameStatsTracker {
    private var lastTimestamp = 0L
    private var fps = 0.0

    fun onFrame(timestampNanos: Long): Int {
        if (lastTimestamp != 0L) {
            val delta = timestampNanos - lastTimestamp
            if (delta > 0) {
                val instantaneous = 1_000_000_000.0 / delta.toDouble()
                fps = if (fps == 0.0) instantaneous else (fps * SMOOTHING + instantaneous * (1 - SMOOTHING))
            }
        }
        lastTimestamp = timestampNanos
        return fps.roundToInt()
    }

    companion object {
        private const val SMOOTHING = 0.6
    }
}
