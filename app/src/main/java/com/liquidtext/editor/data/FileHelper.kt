package com.liquidtext.editor.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.io.IOException
import java.util.Locale

object FileHelper {

    fun getDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "document.txt"
    }

    fun takePersistablePermissionsIfPossible(context: Context, uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // Session-scoped permission only.
        } catch (_: IllegalArgumentException) {
            // Non-persistable scheme.
        }
    }

    fun readText(context: Context, uri: Uri): Result<String> = runCatching {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open file for reading.")
        inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun rewriteText(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        val outputStream = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri, "w")
            ?: throw IOException("Cannot write directly. Try Save as New File.")
        outputStream.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }

    fun suggestCopyFileName(originalName: String): String {
        val dotIndex = originalName.lastIndexOf('.')
        return if (dotIndex > 0) {
            val base = originalName.substring(0, dotIndex)
            val ext = originalName.substring(dotIndex)
            "${base}_copy$ext"
        } else {
            "${originalName}_copy.txt"
        }
    }

    fun formatByteSize(text: String): String {
        val bytes = text.toByteArray(Charsets.UTF_8).size
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
