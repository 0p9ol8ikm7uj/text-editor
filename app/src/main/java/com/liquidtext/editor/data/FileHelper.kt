package com.liquidtext.editor.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.io.IOException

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
            // Some document providers only grant temporary session permissions.
        } catch (_: IllegalArgumentException) {
            // Non-persistable URI scheme (e.g. file://).
        }
    }

    fun readText(context: Context, uri: Uri): Result<String> = runCatching {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open file for reading.")
        inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    /**
     * Overwrites (rewrites) the exact target file URI in place.
     * Uses mode "wt" (write + truncate) to guarantee no stale trailing bytes remain.
     */
    fun rewriteText(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        val outputStream = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri, "w")
            ?: throw IOException("Cannot open file for writing. Try Save As instead.")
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
            "${base}_edited$ext"
        } else {
            "${originalName}_edited.txt"
        }
    }
}
