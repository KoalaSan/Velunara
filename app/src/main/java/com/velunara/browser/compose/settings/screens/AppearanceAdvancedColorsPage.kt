package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.components.VelunaraSpring

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.icons.imagetoolbox.AutoAwesome
import com.velunara.browser.ui.icons.imagetoolbox.HyperOS
import com.velunara.browser.ui.icons.imagetoolbox.ImageToolboxIcons
import com.velunara.browser.ui.icons.imagetoolbox.ToggleOn
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.theme.VelunaraText
import com.velunara.browser.ui.theme.layout.UiExperience
import com.velunara.browser.ui.theme.layout.VelunaraLayoutState
import com.velunara.browser.ui.theme.layout.VelunaraLayoutSettings
import com.velunara.browser.ui.theme.layout.VelunaraSwitchType
import com.velunara.browser.ui.theme.layout.VelunaraSliderType
import com.velunara.browser.ui.theme.layout.VelunaraShapeType
import com.velunara.browser.ui.theme.layout.VelunaraContainmentShapeChoice
import com.velunara.browser.ui.theme.layout.VelunaraBadgeShape
import com.velunara.browser.ui.theme.layout.rememberVelunaraLayoutSettings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.preference.PreferenceManager
import androidx.appcompat.app.AppCompatDelegate
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraLanguages
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import com.velunara.browser.ui.theme.trackRevealOrigin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.Card
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.compose.settings.viewmodel.AppearanceSettingsViewModel
import com.velunara.browser.ui.components.*
import com.velunara.browser.ui.theme.*
import com.velunara.browser.unit.VelunaraHighRefreshRateManager
import com.velunara.browser.widget.VelunaraSearchWidgetProvider
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import androidx.compose.runtime.saveable.rememberSaveable
import com.velunara.browser.ui.theme.ThemeReveal

@Composable
fun AppearanceAdvancedColorsPage(
    reveal: ThemeReveal,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    viewModel: AppearanceSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val paletteId by viewModel.paletteId.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    val themeSp = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val customRevision = com.velunara.browser.ui.theme.VelunaraThemePrefs.revision
    var pickerSlot by remember { mutableStateOf(-1) } // 0 primary, 1 secondary, 2 tertiary
    val isCustomPalette = paletteId == com.velunara.browser.ui.theme.CUSTOM_PALETTE_ID && !dynamicColor

    AppearanceSubPageScaffold(
        title = "Custom palette colors",
        subtitle = "Customize primary seed, secondary and tertiary colors",
        pageSeed = "appearance_advanced_colors",
        onBack = onBack,
        modifier = modifier
    ) {
        VelunaraSettingsSection(
            title = "Custom palette colors",
            icon = Icons.Rounded.Tune,
            cardId = "appearance_advanced_colors",
            targetHighlightId = targetHighlightItemId
        ) {
            if (isCustomPalette) {
                val spec = remember(customRevision) { com.velunara.browser.ui.theme.VelunaraCustomPalette.spec(context) }
                com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 3) { index, position ->
                    val (slotTitle, slotColor, slotHint) = when (index) {
                        0 -> Triple("Primary colour", spec.seed, "Seed for the whole palette")
                        1 -> Triple("Secondary colour", spec.secondary, "Auto: derived from the primary")
                        else -> Triple("Tertiary colour", spec.tertiary, "Auto: derived from the primary")
                    }
                    com.velunara.browser.ui.containment.VelunaraGroupListRow(
                        position = position,
                        onClick = { pickerSlot = index },
                        leading = {
                            Box(
                                Modifier.size(40.dp).clip(ExpressiveButtonShape)
                                    .background(if (slotColor != 0) Color(slotColor) else MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                if (slotColor == 0) Text("Auto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        content = {
                            Text(slotTitle, style = VelunaraText.rowTitle, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                if (slotColor != 0) "#%06X".format(slotColor and 0xFFFFFF) else slotHint,
                                style = VelunaraText.rowSubtitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailing = if (index > 0 && slotColor != 0) {
                            {
                                TextButton(onClick = {
                                    reveal.reveal {
                                        themeSp.edit().putInt(
                                            if (index == 1) com.velunara.browser.ui.theme.VelunaraCustomPalette.KEY_SECONDARY
                                            else com.velunara.browser.ui.theme.VelunaraCustomPalette.KEY_TERTIARY, 0
                                        ).apply()
                                        VelunaraSearchWidgetProvider.updateAllWidgets(context)
                                    }
                                }) { Text("Reset") }
                            }
                        } else null
                    )
                }
            } else {
                Surface(
                    shape = com.velunara.browser.ui.containment.velunaraGroupShape(com.velunara.browser.ui.containment.VelunaraGroupPosition.SINGLE),
                    color = com.velunara.browser.ui.containment.velunaraGroupSurfaceColor(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Custom palette not active",
                            style = VelunaraText.cardTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Select the 'Custom' palette preset on the Theme & Colors page (with Material You disabled) to customize your primary seed, secondary and tertiary colors.",
                            style = VelunaraText.cardBody,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AppearanceCustomColorPickerDialog(
                slot = pickerSlot,
                reveal = reveal,
                onDismiss = { pickerSlot = -1 }
            )
        }
    }
}
