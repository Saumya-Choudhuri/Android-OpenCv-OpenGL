package com.saumya.edgeviewer.ui

import android.content.Context
import android.opengl.GLSurfaceView
import android.util.AttributeSet

class EdgeSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
    }
}
