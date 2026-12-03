package com.example.creditflow.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies bill photographs selected via the Android Photo Picker into app-managed internal storage
 * so they remain permanently accessible after app restarts without needing storage permissions.
 * Does not log file paths or user data.
 */
class AttachmentStorageManager(private val context: Context) {

    private val attachmentsDir: File
        get() = File(context.filesDir, "bill_attachments").apply {
            if (!exists()) mkdirs()
        }

    suspend fun copyUrisToAppStorage(uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri -> copySingleUri(uri) }
    }

    private fun copySingleUri(uri: Uri): String? {
        return try {
            val resolver = context.contentResolver
            val extension = when (resolver.getType(uri)) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val destFile = File(attachmentsDir, "bill_${UUID.randomUUID()}.$extension")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (destFile.exists() && destFile.length() > 0L) {
                destFile.absolutePath
            } else {
                destFile.delete()
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
