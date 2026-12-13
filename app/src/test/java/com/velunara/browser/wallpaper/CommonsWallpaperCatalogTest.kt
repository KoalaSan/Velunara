package com.velunara.browser.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Test

class CommonsWallpaperCatalogTest {
    @Test
    fun keepsOnlySmallPublicDomainVideosFromCommons() {
        fun page(id: Int, license: String, host: String, size: Long) = """
            "$id": {"title":"File:Rain $id.webm","imageinfo":[{
              "mime":"video/webm","size":$size,
              "url":"https://$host/wikipedia/commons/rain$id.webm",
              "thumburl":"https://thumb.wikimedia.org/wikipedia/commons/rain$id.jpg",
              "extmetadata":{"LicenseShortName":{"value":"$license"}}
            }]}
        """.trimIndent()
        val response = """{"query":{"pages":{
            ${page(1, "CC0", "upload.wikimedia.org", 1_000_000)},
            ${page(2, "CC BY 4.0", "upload.wikimedia.org", 1_000_000)},
            ${page(3, "Public domain", "upload.wikimedia.org", 50_000_000)},
            ${page(4, "CC0", "example.com", 1_000_000)}
        }}}"""

        val videos = CommonsWallpaperCatalog.parse(response)
        assertEquals(1, videos.size)
        assertEquals("Rain 1", videos.single().title)
    }
}
