package com.saumya.edgeviewer.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButtonToggleGroup
import com.saumya.edgeviewer.R
import com.saumya.edgeviewer.camera.CameraController
import com.saumya.edgeviewer.processing.DisplayMode
import com.saumya.edgeviewer.processing.EdgePipeline
import com.saumya.edgeviewer.processing.NativeFrameProcessor
import com.saumya.edgeviewer.gl.EdgeRenderer

class MainActivity : AppCompatActivity() {

    private lateinit var surfaceView: EdgeSurfaceView
    private lateinit var fpsLabel: TextView
    private lateinit var modeToggle: MaterialButtonToggleGroup

    private lateinit var cameraController: CameraController
    private lateinit var edgePipeline: EdgePipeline
    private lateinit var edgeRenderer: EdgeRenderer

    private val nativeProcessor by lazy { NativeFrameProcessor() }
    private var previewSurfaceTexture: SurfaceTexture? = null

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCameraPipeline()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        surfaceView = findViewById(R.id.edgeSurfaceView)
        surfaceView.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY

        fpsLabel = findViewById(R.id.fpsLabel)
        modeToggle = findViewById(R.id.modeToggle)

        edgeRenderer = EdgeRenderer()
        surfaceView.setRenderer(edgeRenderer)

        edgePipeline = EdgePipeline(
            renderer = edgeRenderer,
            nativeProcessor = nativeProcessor,
            fpsListener = { fps -> updateFps(fps) },
            requestRender = { surfaceView.requestRender() }
        )

        cameraController = CameraController(this) { image ->
            edgePipeline.submit(image)
        }

        setupUi()
    }

    override fun onResume() {
        super.onResume()
        surfaceView.onResume()
        ensureCameraPermission()
    }

    override fun onPause() {
        cameraController.stop()
        edgePipeline.onPause()
        surfaceView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        edgePipeline.shutdown()
        previewSurfaceTexture?.release()
        previewSurfaceTexture = null
        super.onDestroy()
    }

    private fun setupUi() {
        modeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            when (checkedId) {
                R.id.rawButton -> edgePipeline.setDisplayMode(DisplayMode.RAW)
                R.id.edgeButton -> edgePipeline.setDisplayMode(DisplayMode.EDGE)
            }
        }
        modeToggle.check(R.id.edgeButton)
    }

    private fun updateFps(fps: Int) {
        runOnUiThread {
            fpsLabel.text = formatFps(fps)
        }
    }

    private fun ensureCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                startCameraPipeline()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun startCameraPipeline() {
        val texture = previewSurfaceTexture ?: SurfaceTexture(0).also { previewSurfaceTexture = it }
        val previewSize = cameraController.selectPreferredSize()
        texture.setDefaultBufferSize(previewSize.width, previewSize.height)
        cameraController.start(previewSize, texture)
    }
}
