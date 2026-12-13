package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.icons.imagetoolbox.AutoAwesome
import com.velunara.browser.ui.icons.imagetoolbox.HyperOS
import com.velunara.browser.ui.icons.imagetoolbox.ImageToolboxIcons
import com.velunara.browser.ui.icons.imagetoolbox.ToggleOn
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.liquidGlassChrome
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
fun AppearanceWidgetsPage(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null
) {
    val context = LocalContext.current

    AppearanceSubPageScaffold(
        title = stringResource(R.string.ap_widgets),
        subtitle = stringResource(R.string.ap_widgets_desc),
        pageSeed = "appearance_widgets",
        onBack = onBack,
        modifier = modifier
    ) {
        VelunaraSettingsSection(
            title = stringResource(R.string.ap_widgets),
            icon = Icons.Rounded.Widgets,
            cardId = "appearance_search_widget",
            targetHighlightId = targetHighlightItemId
        ) {
            Text(
                "Customize colors, cookie shapes, shortcuts, corners and outline for each Velunara widget.",
                style = VelunaraText.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val widgetRows = listOf(
                Triple(com.velunara.browser.widget.glance.VelunaraWidgetKind.VELUNARA1, "Velunara #1", "Search pill with cookie badge, buttons and shortcut tiles"),
                Triple(com.velunara.browser.widget.glance.VelunaraWidgetKind.VELUNARA2, "Velunara #2", "Search field with a cookie action island"),
                Triple(com.velunara.browser.widget.glance.VelunaraWidgetKind.VELUNARA3, "Velunara #3", "Large cookie badge with an open search prompt")
            )
            widgetRows.forEachIndexed { index, (kind, title, subtitle) ->
                com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                    title = title,
                    subtitle = subtitle,
                    position = when (index) {
                        0 -> com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP
                        widgetRows.lastIndex -> com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM
                        else -> com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE
                    },
                    leadingIcon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                    onClick = {
                        context.startActivity(
                            com.velunara.browser.widget.glance.VelunaraWidgetSettingsActivity.intent(context, kind)
                        )
                    }
                )
            }
        }

        VelunaraSettingsSection(
            title = "Liquid Glass Widgets",
            icon = Icons.Rounded.AutoAwesome,
            cardId = "appearance_glass_widgets",
            targetHighlightId = targetHighlightItemId
        ) {
            Text(
                "Real-time refracted wallpaper glass bars for your home screen.",
                style = VelunaraText.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                title = "Customize Liquid Glass Widgets",
                subtitle = "Configure optics, wallpaper source, live wallpaper, and pin Search Bar or Pill",
                position = com.velunara.browser.ui.containment.VelunaraGroupPosition.SINGLE,
                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                onClick = {
                    context.startActivity(
                        Intent(
                            context,
                            com.velunara.browser.widget.liquidglass.VelunaraLiquidGlassSettingsActivity::class.java
                        )
                    )
                }
            )
        }
    }
}
