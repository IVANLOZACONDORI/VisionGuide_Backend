package com.example.visionguide.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeUtils {

    fun currentHour(): Int {
        return SimpleDateFormat("HH", Locale.getDefault()).format(Date()).toInt()
    }

    fun currentTimeText(): String {
        return SimpleDateFormat("HH:mm", Locale("es", "ES")).format(Date())
    }

    fun greetingByHour(): String {
        val hour = currentHour()
        return when {
            hour in 6..11 -> "Buenos días"
            hour in 12..19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }
}