package com.velunara.browser.util

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.view.View
import android.widget.Toast
import com.velunara.browser.R
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager
import com.velunara.browser.compose.mlkit.VelunaraImageScannerBridge
import com.velunara.browser.lens.VelunaraLensBridge
import com.velunara.browser.ui.components.VelunaraAiSearchBridge
import com.velunara.browser.ui.components.VelunaraVoiceSearchBridge
import com.velunara.browser.unit.VelunaraBrowserUtils
import com.velunara.browser.view.VelunaraToast
import com.velunara.browser.widget.VelunaraSearchWidgetProvider
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.Arrays
import java.util.Objects

// Kotlin utility handler encapsulating Intent dispatching, file URI opening, deep link routing, and widget actions for MainActivity.
object BrowserIntentHandler {

    private const val TAG = "BrowserIntentHandler"

    @JvmStatic
    fun readTextFromUri(context: Context, uri: Uri): String {
        val stringBuilder = StringBuilder()
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    var line: String? = reader.readLine()
                    while (line != null) {
                        stringBuilder.append(line).append("\n")
                        line = reader.readLine()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return stringBuilder.toString()
    }

    @JvmStatic
    fun copyHtmlToCache(context: Context, contentUri: Uri): File? {
        return try {
            val cacheDir = context.cacheDir
            val tempFile = File(cacheDir, "local_preview_" + System.currentTimeMillis() + ".html")
            context.contentResolver.openInputStream(contentUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
