package com.sk7software.binswidget.util
import java.io.File
import android.util.Log

fun checkCacheFiles(cacheDir: File) {
    val files = cacheDir.listFiles()?.filter { it.name.startsWith("bins_") } ?: emptyList()
    for (file in files) {
        Log.d("CheckFiles", "File: ${file.name} Size: ${file.length()}")
    }
}
