package com.keuangan.bulanan.data.local

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore

object AutoBackupHelper {

    fun saveAutoBackup(context: Context, email: String, jsonContent: String) {
        val safeEmail = email.lowercase().replace(Regex("[^a-z0-9]"), "_")
        writeToDownloads(context, "finansialku_${safeEmail}.json", "${Environment.DIRECTORY_DOWNLOADS}/Finansialku", jsonContent)
    }

    fun saveDailyBackup(context: Context, email: String, dateStr: String, jsonContent: String) {
        val safeEmail = email.lowercase().replace(Regex("[^a-z0-9]"), "_")
        writeToDownloads(
            context,
            "finansialku_${safeEmail}_${dateStr}.json",
            "${Environment.DIRECTORY_DOWNLOADS}/Finansialku/Harian",
            jsonContent
        )
    }

    private fun writeToDownloads(context: Context, fileName: String, relativePath: String, jsonContent: String) {
        if (fileName.isBlank() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI

        runCatching {
            resolver.delete(
                collection,
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf(fileName)
            )
            val cv = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            }
            val uri = resolver.insert(collection, cv) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
            }
        }
    }
}
