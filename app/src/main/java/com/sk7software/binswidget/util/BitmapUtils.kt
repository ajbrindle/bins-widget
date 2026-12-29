package com.sk7software.binswidget.util

import android.graphics.Bitmap
import android.graphics.Color

object BitmapUtils {
    fun makeWhiteTransparent(bitmap: Bitmap): Bitmap {
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        result.setHasAlpha(true)
        val width = result.width
        val height = result.height
        val pixels = IntArray(width * height)
        result.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val p = pixels[i]
            // If the pixel is pure white or very close to it
            if (Color.red(p) > 240 && Color.green(p) > 240 && Color.blue(p) > 240) {
                // Make it completely transparent so the widget background shows through
                pixels[i] = Color.TRANSPARENT
            }
        }
        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }
}
