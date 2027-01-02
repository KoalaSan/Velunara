package com.velunara.browser.download

import mozilla.components.browser.state.state.content.DownloadState
import mozilla.components.feature.downloads.filewriter.DownloadFileWriter
import mozilla.components.support.utils.DownloadFileUtils
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException

class VelunaraPrivateUpdateFilesTest {
    @get:Rule val folder = TemporaryFolder()

    private val url = "https://github.com/KoalaSan/Velunara/releases/download/v1.2.23/Velunara-1.2.23-arm64-v8a.apk"
    private val name = "Velunara_v1_2_23_abcdef.update"

    @Test fun scopedStorageUpdateWritesPrivateFileWithoutSafAndResumes() {
        val files = VelunaraPrivateUpdateFiles(folder.root)
        val ordinary = mock<DownloadFileWriter>()
        val errors = mutableListOf<String>()
        val writer = VelunaraPrivateUpdateFileWriter(files, ordinary, { it == url }, { errors.add(it) })
        val state = DownloadState(url = url, fileName = name, directoryPath = files.directory.absolutePath)
        val bytes = ByteArray(150_000) { (it % 251).toByte() }
        var latest: DownloadState? = null
        // This is the same DownloadFileWriter entry point called by Mozilla on Android 10+.
        writer.useFileStream(state, false, true, { latest = it }) {
            ByteArrayInputStream(bytes, 0, 60_000).copyTo(it)
        }
        assertEquals(state, latest)
        val partial = File(files.directory, name)
        assertEquals(60_000L, partial.length())
        writer.useFileStream(state.copy(currentBytesCopied = 60_000), true, true, {}) {
            ByteArrayInputStream(bytes, 60_000, bytes.size - 60_000).copyTo(it)
        }
        assertArrayEquals(bytes, partial.readBytes())
        assertTrue(errors.isEmpty())
        verifyNoInteractions(ordinary)
    }

    @Test fun stalePartialFailsAndRetryCanRestartWithoutAppendingWrongBytes() {
        val files = VelunaraPrivateUpdateFiles(folder.root)
        val writer = VelunaraPrivateUpdateFileWriter(files, mock(), { true }, {})
        val state = DownloadState(url = url, fileName = name, directoryPath = files.directory.absolutePath)
        writer.useFileStream(state, false, true, {}) { it.write(byteArrayOf(1, 2)) }
        assertThrows(IOException::class.java) {
            writer.useFileStream(state.copy(currentBytesCopied = 3), true, true, {}) { it.write(3) }
        }
        writer.useFileStream(state, false, true, {}) { it.write(byteArrayOf(4, 5, 6)) }
        assertArrayEquals(byteArrayOf(4, 5, 6), File(files.directory, name).readBytes())
    }

    @Test fun unverifiedOrInvalidNamesDoNotWrite() {
        val files = VelunaraPrivateUpdateFiles(folder.root)
        val errors = mutableListOf<String>()
        val writer = VelunaraPrivateUpdateFileWriter(files, mock(), { false }, { errors.add(it) })
        val state = DownloadState(url = url, fileName = name, directoryPath = files.directory.absolutePath)
        assertThrows(IOException::class.java) { writer.useFileStream(state, false, true, {}) { it.write(1) } }
        assertEquals(listOf(url), errors)
        assertFalse(files.directory.exists())
        assertNull(files.file(files.directory.absolutePath, "../evil.update"))
        assertNull(files.file(files.directory.absolutePath, "Velunara_v1_2_23.apk"))
        assertNull(files.file(folder.root.absolutePath, name))
    }

    @Test fun privateBytesCannotBeSharedOrOpenedAndDeletionUsesInternalFile() {
        val files = VelunaraPrivateUpdateFiles(folder.root)
        val state = DownloadState(url = url, fileName = name, directoryPath = files.directory.absolutePath)
        files.write(state, false) { it.write(42) }
        val ordinary = mock<DownloadFileUtils>()
        val utils = VelunaraPrivateUpdateFileUtils(files, ordinary)
        val directory = files.directory.absolutePath
        assertTrue(utils.fileExists(directory, name))
        assertNull(utils.findShareableDownloadFileUri(name, directory))
        assertNull(utils.createOpenFileIntent(name, directory, "application/octet-stream"))
        assertFalse(utils.openFile(name, directory, "application/octet-stream"))
        assertFalse(utils.renameFile(directory, name, "app.apk"))
        assertTrue(utils.deleteMediaFile(mock(), name, directory))
        assertFalse(utils.fileExists(directory, name))
        verifyNoInteractions(ordinary)
    }

    @Test fun ordinaryDownloadsUseOriginalWriterWithScopedFlagUnchanged() {
        val files = VelunaraPrivateUpdateFiles(folder.root)
        var delegated = false
        val ordinary = object : DownloadFileWriter {
            override fun useFileStream(download: DownloadState, append: Boolean, shouldUseScopedStorage: Boolean,
                                        onUpdateState: (DownloadState) -> Unit, block: (java.io.OutputStream) -> Unit) {
                delegated = shouldUseScopedStorage && !append
                onUpdateState(download)
            }
        }
        val writer = VelunaraPrivateUpdateFileWriter(files, ordinary, { false }, {})
        val state = DownloadState(url = "https://example.com/file", fileName = "normal.txt", directoryPath = folder.root.absolutePath)
        writer.useFileStream(state, false, true, {}) { fail("Ordinary writer controls stream") }
        assertTrue(delegated)
        assertFalse(files.directory.exists())
    }
}
