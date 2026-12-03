package com.example.creditflow.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Opens the native Android phone dialer with ACTION_DIAL so the shopkeeper confirms the call
 * without needing CALL_PHONE permission.
 */
object DialerHelper {
    fun openDialer(context: Context, phoneNumber: String?): Boolean {
        val sanitized = phoneNumber?.trim().orEmpty()
        if (sanitized.isEmpty()) return false
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${Uri.encode(sanitized)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
