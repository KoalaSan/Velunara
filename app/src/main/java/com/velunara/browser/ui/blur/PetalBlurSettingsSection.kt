/*
 * MIT License
 * Copyright (c) 2026 Velunara Browser
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.velunara.browser.ui.blur

import android.content.SharedPreferences
import com.velunara.browser.ui.theme.VelunaraText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.velunara.browser.ui.components.ExpressiveButtonGroup
import com.velunara.browser.ui.components.ExpressiveSegmentItem
import com.velunara.browser.ui.components.VelunaraSlider
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.VelunaraSettingsToggleRow

private class BlurSurfaceRow(
    val surface: VelunaraBlurSurface,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)

private val SURFACE_ROWS = listOf(
    BlurSurfaceRow(VelunaraBlurSurface.OVERFLOW_MENU, "Overflow menu", "Blur the page behind the three-dot menu", Icons.Rounded.MoreVert),
    BlurSurfaceRow(VelunaraBlurSurface.SHEETS, "Bottom sheets", "Blur behind every bottom sheet in the app", Icons.Rounded.VerticalAlignBottom),
    BlurSurfaceRow(VelunaraBlurSurface.DIALOGS, "Dialogs", "Blur behind permission, confirmation and info dialogs", Icons.Rounded.Layers),
    BlurSurfaceRow(VelunaraBlurSurface.TAB_MANAGER, "Tab manager sheets", "Blur behind the tab glance and workspace sheets", Icons.Rounded.Tab),
    BlurSurfaceRow(VelunaraBlurSurface.MEDIA, "Media player", "Blur behind queue, lyrics and player sheets", Icons.Rounded.PlayArrow),
)

/**
 * Appearance → "Background blur". Independent of Liquid Glass: it blurs what is behind a surface in
 * Material 3 Expressive and in Liquid Glass alike. Reads and writes SharedPreferences directly.
 */
@Composable
fun VelunaraBlurSettingsSection(targetHighlightId: String? = null) {
    val context = LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }

    var masterOn by remember(sp) { mutableStateOf(sp.getBoolean(VelunaraBlurPrefs.KEY_ENABLED, true)) }
    var strength by remember(sp) { mutableFloatStateOf(VelunaraBlurPrefs.strengthDp(sp)) }
    var dim by remember(sp) { mutableFloatStateOf(VelunaraBlurPrefs.dim(sp)) }
    var method by remember(sp) { mutableStateOf(VelunaraBlurPrefs.method(sp)) }
    // Bumped on any blur pref change so the per-surface rows re-read (e.g. after a backup restore).
    var revision by remember(sp) { mutableStateOf(0) }

    DisposableEffect(sp) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith(VelunaraBlurPrefs.PREFIX)) {
                masterOn = sp.getBoolean(VelunaraBlurPrefs.KEY_ENABLED, true)
                strength = VelunaraBlurPrefs.strengthDp(sp)
                dim = VelunaraBlurPrefs.dim(sp)
                method = VelunaraBlurPrefs.method(sp)
                revision++
            }
        }
        sp.registerOnSharedPreferenceChangeListener(listener)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    // Live: battery saver or an OEM policy can switch the OS blur off while this screen is open.
    val state = rememberVelunaraBlurState(VelunaraBlurSurface.SHEETS)
    val osAvailable = VelunaraBlurPrefs.isOsBlurAvailable(context)

    VelunaraSettingsSection(
        title = "Background blur",
        icon = Icons.Rounded.BlurOn,
        cardId = "appearance_background_blur",
        targetHighlightId = targetHighlightId
    ) {
        Text(
            text = "Blurs the live page behind menus, sheets and dialogs. Works the same with Material 3 Expressive and Liquid Glass, and never changes the surface itself.",
            style = VelunaraText.cardBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        VelunaraSettingsToggleRow(
            title = "Background blur",
            subtitle = "Live blur behind menus, sheets and dialogs",
            icon = Icons.Rounded.BlurCircular,
            checked = masterOn,
            position = VelunaraGroupPosition.SINGLE,
            onCheckedChange = {
                masterOn = it
                sp.edit().putBoolean(VelunaraBlurPrefs.KEY_ENABLED, it).apply()
            }
        )
        if (masterOn) {
            Text(
                text = "Blur method",
                style = VelunaraText.sectionHeader,
                color = MaterialTheme.colorScheme.onSurface
            )
            ExpressiveButtonGroup(
                items = listOf(
                    ExpressiveSegmentItem(id = VelunaraBlurMethod.AUTO.id, label = "Auto", icon = Icons.Rounded.AutoAwesome),
                    ExpressiveSegmentItem(id = VelunaraBlurMethod.SYSTEM.id, label = "System", icon = Icons.Rounded.BlurOn),
                    ExpressiveSegmentItem(id = VelunaraBlurMethod.IN_APP.id, label = "In-app", icon = Icons.Rounded.Layers)
                ),
                selectedId = method.id,
                onItemSelected = {
                    method = VelunaraBlurMethod.fromId(it)
                    sp.edit().putString(VelunaraBlurPrefs.KEY_METHOD, it).apply()
                },
                modifier = Modifier.fillMaxWidth()
            )
            val running = VelunaraBlurPrefs.resolveMode(method, osAvailable)
            VelunaraSettingsToggleRowNote(
                when (running) {
                    VelunaraBlurMode.SYSTEM -> "Using system blur."
                    VelunaraBlurMode.IN_APP ->
                        if (method == VelunaraBlurMethod.AUTO && !osAvailable)
                            "System blur is switched off on this device, so Velunara uses its own in-app blur."
                        else "Using in-app blur."
                    VelunaraBlurMode.NONE ->
                        "System blur isn't available on this device or in battery saver; a dim is used instead. Try Auto or In-app."
                }
            )
        }
        if (masterOn) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SliderHeader("Blur strength", "${Math.round(strength)} dp")
                VelunaraSlider(
                    value = strength,
                    onValueChange = {
                        strength = it
                        sp.edit().putFloat(VelunaraBlurPrefs.KEY_STRENGTH, it).apply()
                    },
                    valueRange = 0f..VelunaraBlurPrefs.MAX_STRENGTH_DP,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SliderHeader("Dim over blur", "${Math.round(dim * 100)}%")
                VelunaraSlider(
                    value = dim,
                    onValueChange = {
                        dim = it
                        sp.edit().putFloat(VelunaraBlurPrefs.KEY_DIM, it).apply()
                    },
                    valueRange = 0f..VelunaraBlurPrefs.MAX_DIM,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = "Where to blur",
                style = VelunaraText.sectionHeader,
                color = MaterialTheme.colorScheme.onSurface
            )
            SURFACE_ROWS.forEachIndexed { index, row ->
                // `revision` is read so the toggle re-reads the pref after external changes.
                val checked = revision.let { VelunaraBlurPrefs.surfaceToggle(sp, row.surface) }
                VelunaraSettingsToggleRow(
                    title = row.title,
                    subtitle = row.subtitle,
                    icon = row.icon,
                    checked = checked,
                    position = when (index) {
                        0 -> VelunaraGroupPosition.TOP
                        SURFACE_ROWS.lastIndex -> VelunaraGroupPosition.BOTTOM
                        else -> VelunaraGroupPosition.MIDDLE
                    },
                    onCheckedChange = {
                        sp.edit().putBoolean(row.surface.key, it).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun SliderHeader(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = VelunaraText.rowTitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = VelunaraText.value,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun VelunaraSettingsToggleRowNote(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary
        )
        Text(
            text = text,
            style = VelunaraText.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
