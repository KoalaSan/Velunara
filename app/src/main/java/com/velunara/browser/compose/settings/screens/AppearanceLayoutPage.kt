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
fun AppearanceLayoutPage(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    viewModel: AppearanceSettingsViewModel = hiltViewModel()
) {
    val floatingTabBar by viewModel.floatingTabBar.collectAsStateWithLifecycle()
    val onFloatingTabBarChange: (Boolean) -> Unit = viewModel::setFloatingTabBar

    AppearanceSubPageScaffold(
        title = stringResource(R.string.ap_layout_shapes),
        subtitle = stringResource(R.string.ap_layout_shapes_desc),
        pageSeed = "appearance_layout",
        onBack = onBack,
        modifier = modifier
    ) {
        VelunaraSettingsSection(
            title = "Tab bar",
            iconRes = com.velunara.browser.R.drawable.layers_filled,
            cardId = "appearance_layout",
            highlightIds = listOf("appearance_floating_tab_bar"),
            targetHighlightId = targetHighlightItemId
        ) {
            // Floating Tab Bar Toggle
            com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                title = stringResource(R.string.ui_floating_tab_bar),
                subtitle = stringResource(R.string.ui_show_the_bottom_bar_as),
                icon = Icons.Rounded.SpaceBar,
                checked = floatingTabBar,
                position = com.velunara.browser.ui.containment.VelunaraGroupPosition.SINGLE,
                onCheckedChange = onFloatingTabBarChange
            )
            VelunaraDesktopTabBarModeRow()
        }

        // Section 3b: Expressive Layout & Controls (Ported from ImageToolbox)
        VelunaraLayoutSettingsSection(
            targetHighlightItemId = targetHighlightItemId
        )

        // Button Shapes & Expressive Keyboard Geometry
        VelunaraSettingsSection(
            title = "Button Shapes",
            iconRes = com.velunara.browser.R.drawable.icon_cookie,
            cardId = "appearance_button_shapes",
            targetHighlightId = targetHighlightItemId
        ) {
            VelunaraButtonShapePicker()
        }

        // Text selection toolbar (Material 3 Expressive / liquid glass), app-wide.
        com.velunara.browser.ui.selection.VelunaraSelectionToolbarSettingsSection(targetHighlightId = targetHighlightItemId)
    }
}

/**
 * Auto / Always / Never choice for the desktop-style tab strip. Auto shows it on tablets and wide
 * landscape windows (>= 600dp), Always forces it on phones too, Never hides it.
 */
@androidx.compose.runtime.Composable
private fun VelunaraDesktopTabBarModeRow() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var mode by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(
            com.velunara.browser.compose.tabs.VelunaraDesktopTabBarBridge.getMode(context)
        )
    }
    val modeItems = listOf(
        com.velunara.browser.compose.tabs.VelunaraDesktopTabBarBridge.MODE_AUTO to R.string.ui_desktop_tab_bar_auto,
        com.velunara.browser.compose.tabs.VelunaraDesktopTabBarBridge.MODE_ALWAYS to R.string.ui_desktop_tab_bar_always,
        com.velunara.browser.compose.tabs.VelunaraDesktopTabBarBridge.MODE_NEVER to R.string.ui_desktop_tab_bar_never
    ).map { (value, label) -> com.velunara.browser.ui.components.ExpressiveSegmentItem(id = value, label = stringResource(label)) }
    com.velunara.browser.ui.containment.VelunaraHeroCard {
        androidx.compose.foundation.layout.Column(
            modifier = androidx.compose.ui.Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
        ) {
            // The title previously had no colour, so outside a Surface it inherited black and was
            // invisible on dark themes, leaving the subtitle orphaned.
            androidx.compose.material3.Text(
                text = stringResource(R.string.ui_desktop_tab_bar),
                style = VelunaraText.rowTitle,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
            )
            androidx.compose.material3.Text(
                text = stringResource(R.string.ui_desktop_tab_bar_subtitle),
                style = VelunaraText.rowSubtitle,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
            com.velunara.browser.ui.components.ExpressiveButtonGroup(
                items = modeItems,
                selectedId = mode,
                onItemSelected = { value ->
                    mode = value
                    com.velunara.browser.compose.tabs.VelunaraDesktopTabBarBridge.setMode(context, value)
                },
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }
}
