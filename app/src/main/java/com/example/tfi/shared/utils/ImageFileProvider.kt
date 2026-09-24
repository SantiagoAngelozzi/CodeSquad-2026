package com.example.tfi.shared.utils

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object ImageFileProvider {
    fun getImageUri(context: Context): Uri {
        val tempFile = File.createTempFile(
            "img_${System.currentTimeMillis()}", ".jpg", context.cacheDir
        ).apply {
            createNewFile()
            deleteOnExit()
        }

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }
}
