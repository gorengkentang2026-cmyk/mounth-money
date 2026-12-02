package com.keuangan.bulanan.data.local

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore

object AutoBackupHelper {

    fun saveAutoBackup(context: Context, email: String, jsonContent: String) {
        if (email.isBlank() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val safeName = "finansialku_${email.lowercase().replace(Regex("[^a-z0-9]"), "_")}.json"
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI

        runCatching {
            // Delete previous mirror owned by this app so only the latest backup remains
            resolver.delete(
                collection,
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf(safeName)
            )
            val cv = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Finansialku")
            }
            val uri = resolver.insert(collection, cv) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
            }
        }
    }
}
