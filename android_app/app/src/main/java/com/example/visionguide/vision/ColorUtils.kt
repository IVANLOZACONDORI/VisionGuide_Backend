package com.example.visionguide.vision

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

object ColorUtils {

    fun getDominantColorName(bitmap: Bitmap): String {
        val scaled = Bitmap.createScaledBitmap(bitmap, 40, 40, true)

        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0L

        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val pixel = scaled.getPixel(x, y)
                red += Color.red(pixel)
                green += Color.green(pixel)
                blue += Color.blue(pixel)
                count++
            }
        }

        val r = (red / count).toInt()
        val g = (green / count).toInt()
        val b = (blue / count).toInt()

        return when {
            r < 40 && g < 40 && b < 40 -> "negro"
            r > 220 && g > 220 && b > 220 -> "blanco"
            abs(r - g) < 15 && abs(g - b) < 15 -> "gris"
            r > g && r > b -> "rojo"
            g > r && g > b -> "verde"
            b > r && b > g -> "azul"
            else -> "indefinido"
        }
    }
}