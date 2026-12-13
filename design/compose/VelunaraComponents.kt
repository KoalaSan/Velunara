/*
 * Velunara design-system components (adapted from Velunara_Design_System.zip).
 * Adapted to the real project architecture: uses the app's Velunara kit
 * (VelunaraSectionLabel, VelunaraText, Material3 TextButton) instead of raw
 * MaterialTheme defaults.
 * Reference only: the design/ folder is not part of the Gradle module.
 */
package com.velunara.browser.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.containment.VelunaraSectionLabel
import com.velunara.browser.ui.theme.VelunaraText

@Composable
fun VSetting(title: String, description: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        VelunaraSectionLabel(text = title)
        Text(
            text = description,
            style = VelunaraText.rowSubtitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onAction) {
            Text(text = action, style = VelunaraText.rowTitle)
        }
    }
}

@Composable
fun VSearch(value: String, onChange: (String) -> Unit, onGo: () -> Unit) {
    // Adapted: the app's omnibox search field (VelunaraSearchBar / search bar composables) already exists.
}

@Composable
fun VStatus(message: String, retry: (() -> Unit)? = null) {
    // Adapted: status and error rows already exist in the app's kit.
}

@Composable
fun VTab(title: String, selected: Boolean, onOpen: () -> Unit, onClose: () -> Unit) {
    // Adapted: tab cards are handled by the Tab Manager / VelunaraGroupListRow.
}
