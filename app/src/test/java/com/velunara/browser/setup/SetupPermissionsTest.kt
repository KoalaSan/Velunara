package com.velunara.browser.setup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the onboarding permission catalogue: browsing must never depend on optional access.
 * Only notifications may be presented as recommended; camera, media, microphone and location
 * are opt-in and are requested when a page or tool actually needs them.
 */
class SetupPermissionsTest {

    @Test
    fun `only notifications is a recommended permission`() {
        val permissions = setupPermissions()
        val mandatory = permissions.filter { !it.optional }
        assertTrue(
            "Only notifications may be non-optional, found: ${mandatory.map { it.id }}",
            mandatory.all { it.id == "notifications" }
        )
    }

    @Test
    fun `camera media microphone and location are optional`() {
        val byId = setupPermissions().associateBy { it.id }
        listOf("camera", "media", "microphone", "location").forEach { id ->
            val item = byId[id]
            assertTrue("Missing permission entry $id", item != null)
            assertTrue("$id must stay optional", item?.optional == true)
        }
    }

    @Test
    fun `media entry never asks for broad storage on modern Android`() {
        val media = setupPermissions().first { it.id == "media" }
        assertFalse(media.permissions.isEmpty())
        assertTrue(
            "Media access must be granular or handled by the photo picker",
            media.permissions.none { it == "android.permission.WRITE_EXTERNAL_STORAGE" }
        )
    }
}
