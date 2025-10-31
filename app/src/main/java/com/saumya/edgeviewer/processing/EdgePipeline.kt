package com.saumya.edgeviewer.processing

import android.media.Image
import com.saumya.edgeviewer.camera.toNv21
import com.saumya.edgeviewer.gl.EdgeRenderer
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class EdgePipeline(
    private val renderer: EdgeRenderer,
    private val nativeProcessor: NativeFrameProcessor,
    private val fpsListener: (Int) -> Unit,
    private val requestRender: () -> Unit
) {

    private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "EdgeProcessorThread").apply { priority = Thread.NORM_PRIORITY }
    }
    private val statsTracker = FrameStatsTracker()
    private val busy = AtomicBoolean(false)
    @Volatile
    private var displayMode: DisplayMode = DisplayMode.EDGE

    fun setDisplayMode(mode: DisplayMode) {
        displayMode = mode
    }

    fun submit(image: Image) {
        if (!busy.compareAndSet(false, true)) {
            return
        }

        val width = image.width
        val height = image.height
        val timestamp = image.timestamp
        val nv21 = image.toNv21()

        executor.execute {
            try {
                val rgba = nativeProcessor.processFrame(nv21, width, height, displayMode)
                renderer.updateFrame(width, height, rgba)
                val fps = statsTracker.onFrame(timestamp)
                fpsListener(fps)
                requestRender()
            } finally {
                busy.set(false)
            }
        }
    }

    fun onPause() {
        executor.execute { renderer.clear() }
    }

    fun shutdown() {
        executor.shutdown()
        try {
            executor.awaitTermination(300, TimeUnit.MILLISECONDS)
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
