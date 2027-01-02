package com.velunara.browser.download

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import mozilla.components.browser.state.state.content.DownloadState
import mozilla.components.feature.downloads.filewriter.DownloadFileWriter
import mozilla.components.support.utils.DownloadFileUtils
import java.io.File
import java.io.IOException
import java.io.OutputStream

/**
 * The updater's unverified bytes belong to internal cache, never to MediaStore or SAF.
 * Mozilla 161's scoped-storage writer treats every non-default path as a SAF tree URI.
 * Delegate all ordinary downloads; handle only this exact, private staging directory.
 */
internal class VelunaraPrivateUpdateFiles(cacheDir: File) {
    val directory = File(cacheDir, "suite-update-downloads")
    private val allowedName = Regex("Velunara_v[A-Za-z0-9_]+(?:\\([0-9]+\\))?\\.update")

    fun isDirectory(path: String): Boolean = runCatching {
        File(path).canonicalFile == directory.canonicalFile
    }.getOrDefault(false)

    fun file(path: String, name: String?): File? = runCatching {
        if (!isDirectory(path) || name == null || !allowedName.matches(name)) return@runCatching null
        val root = directory.canonicalFile
        val candidate = File(root, name)
        // Reject traversal, symlinks and other unexpected destinations.
        if (candidate.canonicalFile != candidate || candidate.parentFile != root) null else candidate
    }.getOrNull()

    fun write(download: DownloadState, append: Boolean, block: (OutputStream) -> Unit) {
        val target = file(download.directoryPath, download.fileName) ?: throw IOException("Invalid private update destination")
        if (!directory.exists() && !directory.mkdirs()) throw IOException("Update cache unavailable")
        if (!directory.isDirectory) throw IOException("Update cache unavailable")
        if (append && (!target.isFile || target.length() != download.currentBytesCopied)) {
            throw IOException("Update partial file is missing or incomplete")
        }
        target.outputStream(append).buffered().use(block)
    }

    private fun File.outputStream(append: Boolean) = java.io.FileOutputStream(this, append)
}

internal class VelunaraPrivateUpdateFileWriter(
    private val files: VelunaraPrivateUpdateFiles,
    private val delegate: DownloadFileWriter,
    private val allows: (String) -> Boolean,
    private val onFailure: (String) -> Unit,
) : DownloadFileWriter {
    override fun useFileStream(
        download: DownloadState,
        append: Boolean,
        shouldUseScopedStorage: Boolean,
        onUpdateState: (DownloadState) -> Unit,
        block: (OutputStream) -> Unit,
    ) {
        if (!files.isDirectory(download.directoryPath)) {
            delegate.useFileStream(download, append, shouldUseScopedStorage, onUpdateState, block)
            return
        }
        try {
            if (download.private || !allows(download.url)) throw IOException("Unverified update")
            onUpdateState(download)
            files.write(download, append, block)
        } catch (e: IOException) {
            onFailure(download.url)
            throw e
        }
    }
}

/** Mozilla's resume/delete checks must also use the internal file, not query a SAF provider. */
internal class VelunaraPrivateUpdateFileUtils(
    private val files: VelunaraPrivateUpdateFiles,
    private val delegate: DownloadFileUtils,
) : DownloadFileUtils by delegate {
    override fun fileExists(directoryPath: String, fileName: String?): Boolean =
        if (files.isDirectory(directoryPath)) files.file(directoryPath, fileName)?.isFile == true
        else delegate.fileExists(directoryPath, fileName)

    override fun findDownloadFileUri(fileName: String?, directoryPath: String): Uri? =
        if (files.isDirectory(directoryPath)) files.file(directoryPath, fileName)?.takeIf(File::isFile)?.let(Uri::fromFile)
        else delegate.findDownloadFileUri(fileName, directoryPath)

    override fun deleteMediaFile(contentResolver: ContentResolver, fileName: String?, directoryPath: String): Boolean =
        if (files.isDirectory(directoryPath)) files.file(directoryPath, fileName)?.delete() == true
        else delegate.deleteMediaFile(contentResolver, fileName, directoryPath)

    override fun findShareableDownloadFileUri(fileName: String?, directoryPath: String): Uri? =
        if (files.isDirectory(directoryPath)) null else delegate.findShareableDownloadFileUri(fileName, directoryPath)

    override fun createOpenFileIntent(fileName: String?, directoryPath: String, downloadContentType: String?): Intent? =
        if (files.isDirectory(directoryPath)) null else delegate.createOpenFileIntent(fileName, directoryPath, downloadContentType)

    override fun openFile(fileName: String?, directoryPath: String, contentType: String?): Boolean =
        !files.isDirectory(directoryPath) && delegate.openFile(fileName, directoryPath, contentType)

    override fun renameFile(directoryPath: String, oldName: String?, newName: String): Boolean =
        !files.isDirectory(directoryPath) && delegate.renameFile(directoryPath, oldName, newName)
}
