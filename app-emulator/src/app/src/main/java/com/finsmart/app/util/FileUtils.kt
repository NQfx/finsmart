package com.finsmart.app.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object FileUtils {

    data class PickedFile(
        val uri: Uri,
        val displayName: String,
        val sizeBytes: Long,
    )

    fun inspect(context: Context, uri: Uri): PickedFile? {
        val resolver = context.contentResolver
        var name: String = "statement"
        var size: Long = -1L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        if (size < 0) {
            size = try {
                resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: return null
            } catch (_: Exception) {
                return null
            }
        }
        return PickedFile(uri, name, size)
    }

    fun copyToCache(context: Context, uri: Uri, displayName: String): File? {
        val target = File(context.cacheDir, displayName)
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            target
        } catch (_: Exception) {
            null
        }
    }
}
