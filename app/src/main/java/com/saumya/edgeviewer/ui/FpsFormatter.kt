package com.saumya.edgeviewer.ui

import android.content.Context
import com.saumya.edgeviewer.R

fun Context.formatFps(fps: Int): String =
    if (fps > 0) getString(R.string.fps_value_format, fps) else getString(R.string.fps_placeholder)
