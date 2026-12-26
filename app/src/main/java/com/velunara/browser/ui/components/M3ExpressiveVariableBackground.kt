/*
 * MIT License
 * Copyright (c) 2026 Velunara Browser
 */

package com.velunara.browser.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// Legacy compatibility entry point for M3 Expressive Backgrounds. Forwards directly to the unified [VelunaraPageBackground] resolver and Bloom renderer.
@Deprecated("Use VelunaraPageBackground(pageKey, modifier) instead")
@Composable
fun M3ExpressiveVariableBackground(
    modifier: Modifier = Modifier,
    pageSeed: String = "expressive_page",
    showInSettings: Boolean = false
) {
    VelunaraPageBackground(pageKey = pageSeed, modifier = modifier)
}
