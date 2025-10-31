package com.saumya.edgeviewer.camera

import android.graphics.ImageFormat
import android.media.Image

fun Image.toNv21(): ByteArray {
    require(format == ImageFormat.YUV_420_888) { "Unsupported image format: $format" }

    val width = width
    val height = height
    val ySize = width * height
    val nv21 = ByteArray(ySize + (ySize / 2))

    val yBuffer = planes[0].buffer
    val uBuffer = planes[1].buffer
    val vBuffer = planes[2].buffer

    yBuffer.get(nv21, 0, ySize)

    val chromaRowStride = planes[1].rowStride
    val chromaPixelStride = planes[1].pixelStride
    val uvHeight = height / 2

    val uArray = ByteArray(uBuffer.remaining())
    val vArray = ByteArray(vBuffer.remaining())
    uBuffer.get(uArray)
    vBuffer.get(vArray)

    var outputIndex = ySize
    for (row in 0 until uvHeight) {
        val rowOffset = row * chromaRowStride
        var column = 0
        while (column < width) {
            val uvIndex = rowOffset + column * chromaPixelStride
            val vValue = vArray.getOrElse(uvIndex) { 0 }
            val uValue = uArray.getOrElse(uvIndex) { 0 }
            nv21[outputIndex++] = vValue
            nv21[outputIndex++] = uValue
            column++
        }
    }

    yBuffer.rewind()
    uBuffer.rewind()
    vBuffer.rewind()

    return nv21
}
