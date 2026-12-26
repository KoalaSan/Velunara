package com.velunara.browser.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.velunara.browser.ui.theme.paletteById
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.velunara.browser.R
import com.velunara.browser.ui.containment.VelunaraGroupPosition

/**
 * Layout previews for the onboarding permission cards. They exist to catch text compression and
 * clipping at small widths and large font scales during development, without shipping changes to
 * the real screen. Widths cover 320-840 dp; font scales cover 1.0-2.0x.
 */
private val mediaPermission = SetupPermission(
    id = "media",
    title = R.string.velunara_setup_media,
    reason = R.string.velunara_setup_media_reason,
    permissions = emptyList(),
    icon = Icons.Rounded.PhotoLibrary,
    optional = true
)

private val notificationsPermission = SetupPermission(
    id = "notifications",
    title = R.string.velunara_setup_notifications,
    reason = R.string.velunara_setup_notifications_reason,
    permissions = emptyList(),
    icon = Icons.Rounded.Notifications
)

private val cameraPermission = SetupPermission(
    id = "camera",
    title = R.string.velunara_setup_camera,
    reason = R.string.velunara_setup_camera_reason,
    permissions = emptyList(),
    icon = Icons.Rounded.CameraAlt,
    optional = true
)

@Composable
private fun PermissionPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionCard(notificationsPermission, isGranted = false, blocked = false, position = VelunaraGroupPosition.TOP) {}
            PermissionCard(mediaPermission, isGranted = false, blocked = true, position = VelunaraGroupPosition.MIDDLE) {}
            PermissionCard(cameraPermission, isGranted = true, blocked = false, position = VelunaraGroupPosition.BOTTOM) {}
        }
    }
}

@Preview(name = "Permisos 320dp", widthDp = 320, heightDp = 720, fontScale = 1.0f)
@Preview(name = "Permisos 360dp x1.5", widthDp = 360, heightDp = 800, fontScale = 1.5f)
@Preview(name = "Permisos 412dp x2.0", widthDp = 412, heightDp = 900, fontScale = 2.0f)
@Preview(name = "Permisos 600dp", widthDp = 600, heightDp = 900, fontScale = 1.0f)
@Preview(name = "Permisos 840dp", widthDp = 840, heightDp = 900, fontScale = 1.0f)
@Preview(name = "Permisos oscuro 393dp", widthDp = 393, heightDp = 852, fontScale = 1.3f, locale = "es", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionCardPreviews() {
    val palette = paletteById("velunara")
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) palette.dark else palette.light) {
        PermissionPreviewContent()
    }
}
