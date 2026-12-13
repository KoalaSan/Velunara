package com.velunara.browser.download

import mozilla.components.concept.fetch.Request
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for Download Consolidation Stage E:
 * Quality, Reliability & Hardening
 */
class DownloadStageETest {

    @Test
    fun testSmartDownloadRouter_Categorization() {
        assertEquals(VelunaraSmartDownloadRouter.Category.IMAGES, VelunaraSmartDownloadRouter.getCategory("photo.jpg", null))
        assertEquals(VelunaraSmartDownloadRouter.Category.VIDEO, VelunaraSmartDownloadRouter.getCategory("movie.mp4", null))
        assertEquals(VelunaraSmartDownloadRouter.Category.AUDIO, VelunaraSmartDownloadRouter.getCategory("song.mp3", null))
        assertEquals(VelunaraSmartDownloadRouter.Category.DOCUMENTS, VelunaraSmartDownloadRouter.getCategory("manual.pdf", null))
        assertEquals(VelunaraSmartDownloadRouter.Category.PACKAGES, VelunaraSmartDownloadRouter.getCategory("app.apk", null))
        assertEquals(VelunaraSmartDownloadRouter.Category.GENERAL, VelunaraSmartDownloadRouter.getCategory("archive.dat", null))
    }

    @Test
    fun testSmartDownloadRouter_RelativePathGeneration() {
        val relPath = VelunaraSmartDownloadRouter.getRelativePath("avatar.png", "image/png")
        assertEquals("Download/Velunara/Images/", relPath)

        val docPath = VelunaraSmartDownloadRouter.getRelativePath("report.pdf", "application/pdf")
        assertEquals("Download/Velunara/Documents/", docPath)
    }

    @Test
    fun testRangeHeaders_InjectsRangeAndIfRange() {
        val request = Request(url = "https://example.com/asset.bin")
        val headers = VelunaraParallelFetchClient.rangeHeadersFor(
            request = request,
            from = 0L,
            to = 1048575L,
            etag = "\"etag-val-123\""
        )

        assertEquals("bytes=0-1048575", headers.get("Range"))
        assertEquals("\"etag-val-123\"", headers.get("If-Range"))
    }
}
