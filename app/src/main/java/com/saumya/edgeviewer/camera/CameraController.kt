package com.saumya.edgeviewer.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.StreamConfigurationMap
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import android.view.Surface
import androidx.core.app.ActivityCompat
import java.util.concurrent.atomic.AtomicBoolean

class CameraController(
    private val context: Context,
    private val onFrame: (Image) -> Unit
) {

    private val cameraManager: CameraManager = context.getSystemService(CameraManager::class.java)
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewSurface: Surface? = null
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private val isRunning = AtomicBoolean(false)

    fun start(targetSize: Size, surfaceTexture: SurfaceTexture) {
        if (!isRunning.compareAndSet(false, true)) return

        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Camera permission not granted")
            isRunning.set(false)
            return
        }

        cameraThread = HandlerThread("EdgeCameraThread").apply { start() }
        cameraHandler = Handler(cameraThread!!.looper)

        imageReader = ImageReader.newInstance(
            targetSize.width,
            targetSize.height,
            android.graphics.ImageFormat.YUV_420_888,
            IMAGE_READER_BUFFER_COUNT
        ).also { reader ->
            reader.setOnImageAvailableListener({ imageReader ->
                val image = imageReader.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    onFrame(image)
                } catch (error: Throwable) {
                    Log.e(TAG, "Frame processing failure", error)
                } finally {
                    image.close()
                }
            }, cameraHandler)
        }

        surfaceTexture.setDefaultBufferSize(targetSize.width, targetSize.height)
        previewSurface = Surface(surfaceTexture)

        val cameraId = selectBackCameraId()
        if (cameraId == null) {
            Log.e(TAG, "No suitable back camera found")
            isRunning.set(false)
            return
        }

        try {
            cameraManager.openCamera(cameraId, cameraStateCallback, cameraHandler)
        } catch (error: CameraAccessException) {
            Log.e(TAG, "Failed to open camera", error)
            stop()
        }
    }

    fun stop() {
        if (!isRunning.compareAndSet(true, false)) return

        try {
            captureSession?.close()
        } catch (error: Throwable) {
            Log.w(TAG, "Error closing capture session", error)
        } finally {
            captureSession = null
        }

        try {
            cameraDevice?.close()
        } catch (error: Throwable) {
            Log.w(TAG, "Error closing camera device", error)
        } finally {
            cameraDevice = null
        }

        imageReader?.close()
        imageReader = null

        previewSurface?.release()
        previewSurface = null

        cameraThread?.quitSafely()
        try {
            cameraThread?.join()
        } catch (error: InterruptedException) {
            Log.w(TAG, "Interrupted while stopping camera thread", error)
            Thread.currentThread().interrupt()
        }
        cameraThread = null
        cameraHandler = null
    }

    private fun selectBackCameraId(): String? {
        return cameraManager.cameraIdList.firstOrNull { cameraId ->
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING)
            lensFacing == CameraCharacteristics.LENS_FACING_BACK && supportsPreview(characteristics)
        }
    }

    private fun supportsPreview(characteristics: CameraCharacteristics): Boolean {
        val configs = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        return configs?.getOutputSizes(SurfaceTexture::class.java)?.isNotEmpty() == true
    }

    private val cameraStateCallback = object : CameraDevice.StateCallback() {
        override fun onOpened(camera: CameraDevice) {
            cameraDevice = camera
            createCaptureSession(camera)
        }

        override fun onDisconnected(camera: CameraDevice) {
            Log.w(TAG, "Camera disconnected")
            camera.close()
            cameraDevice = null
        }

        override fun onError(camera: CameraDevice, error: Int) {
            Log.e(TAG, "Camera error: $error")
            camera.close()
            cameraDevice = null
            stop()
        }
    }

    private fun createCaptureSession(camera: CameraDevice) {
        val preview = previewSurface
        val readerSurface = imageReader?.surface

        if (preview == null || readerSurface == null) {
            Log.e(TAG, "Missing surfaces for capture session")
            stop()
            return
        }

        try {
            camera.createCaptureSession(listOf(preview, readerSurface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    val previewRequest = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                        set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                        addTarget(preview)
                        addTarget(readerSurface)
                    }
                    try {
                        session.setRepeatingRequest(previewRequest.build(), null, cameraHandler)
                    } catch (error: CameraAccessException) {
                        Log.e(TAG, "Failed to set repeating request", error)
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    Log.e(TAG, "Capture session configuration failed")
                }
            }, cameraHandler)
        } catch (error: CameraAccessException) {
            Log.e(TAG, "Unable to create capture session", error)
            stop()
        }
    }

    fun selectPreferredSize(): Size {
        val cameraId = selectBackCameraId() ?: return DEFAULT_SIZE
        val characteristics = cameraManager.getCameraCharacteristics(cameraId)
        val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) as? StreamConfigurationMap
            ?: return DEFAULT_SIZE
        val outputSizes = map.getOutputSizes(SurfaceTexture::class.java) ?: return DEFAULT_SIZE
        return outputSizes
            .sortedByDescending { it.width * it.height }
            .firstOrNull { it.width <= 1920 && it.height <= 1080 }
            ?: outputSizes.firstOrNull()
            ?: DEFAULT_SIZE
    }

    companion object {
        private const val TAG = "CameraController"
        private const val IMAGE_READER_BUFFER_COUNT = 3
        private val DEFAULT_SIZE = Size(1280, 720)
    }
}
