package com.example.visionguide.vision

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.max
import kotlin.math.min

object TrafficLightUtils {

    fun detectTrafficLightState(bitmap: Bitmap, rect: Rect): String {
        val left = max(0, rect.left)
        val top = max(0, rect.top)
        val right = min(bitmap.width, rect.right)
        val bottom = min(bitmap.height, rect.bottom)

        if (right <= left || bottom <= top) return ""

        val crop = Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
        val scaled = Bitmap.createScaledBitmap(crop, 20, 40, true)

        var redScore = 0
        var greenScore = 0

        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val pixel = scaled.getPixel(x, y)
                val r = android.graphics.Color.red(pixel)
                val g = android.graphics.Color.green(pixel)
                val b = android.graphics.Color.blue(pixel)

                if (r > 150 && g < 120 && b < 120) redScore++
                if (g > 120 && r < 160 && b < 160) greenScore++
            }
        }

        return when {
            redScore > greenScore && redScore > 15 -> "en rojo"
            greenScore > redScore && greenScore > 15 -> "en verde"
            else -> ""
        }
    }
}