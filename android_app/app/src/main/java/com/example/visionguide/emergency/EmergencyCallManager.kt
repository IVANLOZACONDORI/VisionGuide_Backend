package com.example.visionguide.emergency

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat

class EmergencyCallManager(private val context: Context) {

    fun callDirect(number: String): Boolean {
        val cleanNumber = number.replace(Regex("[^0-9+]") , "")
        if (cleanNumber.isBlank()) return false

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return false

        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleanNumber"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun call(number: String, directIfAllowed: Boolean = true): Boolean {
        return if (directIfAllowed) {
            callDirect(number)
        } else {
            val cleanNumber = number.replace(Regex("[^0-9+]") , "")
            if (cleanNumber.isBlank()) return false
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
