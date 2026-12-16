package com.velunara.browser.compose.menu

import android.app.Dialog
import com.velunara.browser.ui.theme.VelunaraText
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.R
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.ui.containment.VelunaraBadgeVariant
import com.velunara.browser.ui.containment.VelunaraGroup
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupShape
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.containment.rememberVelunaraGroupPressScale
import com.velunara.browser.ui.glass.LocalVelunaraGlassSource
import com.velunara.browser.ui.glass.VelunaraGlassContainer
import com.velunara.browser.ui.kit.Card
import com.velunara.browser.ui.theme.AppFont
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.ui.theme.defaultPaletteId
import com.velunara.browser.ui.theme.isDynamicColorSupported
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.view.VelunaraToast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class PopupAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val variant: VelunaraBadgeVariant,
    val onClick: () -> Unit,
)

/**
 * VelunaraPopupBlockedSheet
 * Brave-inspired pop-up blocked sheet built with Material 3 Expressive and Liquid Glass.
 * Surfaces blocked pop-ups with immediate actions: Always Allow, Open in New Tab,
 * Background Tab, Private Tab, Copy Link, or Dismiss.
 */
@Composable
fun VelunaraPopupBlockedSheet(
    targetUrl: String,
    isIncognito: Boolean,
    onDismiss: () -> Unit,
    onAllowOnce: () -> Unit,
    onAlwaysAllow: () -> Unit,
    onOpenInBackground: () -> Unit,
    onOpenInIncognito: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedId by remember { mutableStateOf<String?>(null) }

    val domain = remember(targetUrl) {
        try {
            Uri.parse(targetUrl).host?.takeIf { it.isNotBlank() } ?: VelunaraAndroidUtils.domain(targetUrl)
        } catch (_: Throwable) {
            VelunaraAndroidUtils.domain(targetUrl)
        }
    }

    fun choose(id: String, action: () -> Unit) {
        if (selectedId != null) return
        selectedId = id
        scope.launch {
            delay(120)
            dispatchPopupAction(action, onDismiss)
        }
    }

    val actions = remember(targetUrl, onAlwaysAllow, onAllowOnce, onOpenInBackground, onOpenInIncognito) {
        listOf(
            PopupAction("always_allow", "Always allow pop-ups from this site", Icons.Rounded.CheckCircle, VelunaraBadgeVariant.PRIMARY, onAlwaysAllow),
            PopupAction("open_new_tab", "Open in new tab", Icons.Rounded.Tab, VelunaraBadgeVariant.SECONDARY, onAllowOnce),
            PopupAction("open_bg_tab", "Open in background tab", Icons.Rounded.OpenInBrowser, VelunaraBadgeVariant.SECONDARY, onOpenInBackground),
            PopupAction("open_incognito_tab", "Open in private tab", Icons.Rounded.VisibilityOff, VelunaraBadgeVariant.TERTIARY, onOpenInIncognito),
            PopupAction("copy_url", "Copy link address", Icons.Rounded.Link, VelunaraBadgeVariant.SURFACE_TONAL) {
                VelunaraAndroidUtils.copy(context, targetUrl)
                VelunaraToast.show(context, "Pop-up link copied")
            },
        )
    }

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val menuShape = RoundedCornerShape(32.dp)

    VelunaraGlassContainer(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .heightIn(max = 520.dp),
        enabled = isGlass,
        live = true,
    ) {
        Surface(
            shape = menuShape,
            color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = if (isGlass) 0.dp else 2.dp,
            shadowElevation = if (isGlass) 0.dp else 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isGlass) Modifier.liquidGlassChrome(menuShape, enabled = true) else Modifier),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VelunaraGroupIconBadge(
                        icon = Icons.Rounded.Security,
                        variant = VelunaraBadgeVariant.PRIMARY,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pop-up blocked",
                            style = VelunaraText.sheetTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = domain ?: targetUrl,
                            style = VelunaraText.rowSubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Actions Group
                VelunaraGroup(
                    rowCount = actions.size,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) { index, position ->
                    val action = actions[index]
                    PopupBlockedRow(
                        action = action,
                        position = position,
                        selected = selectedId == action.id,
                        onClick = { choose(action.id, action.onClick) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Dismiss
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    PopupBlockedRow(
                        action = PopupAction(
                            id = "dismiss",
                            label = "Keep blocking",
                            icon = Icons.Rounded.Close,
                            variant = VelunaraBadgeVariant.SURFACE_TONAL,
                            onClick = {}
                        ),
                        position = VelunaraGroupPosition.SINGLE,
                        selected = selectedId == "dismiss",
                        onClick = { choose("dismiss") {} }
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupBlockedRow(
    action: PopupAction,
    position: VelunaraGroupPosition,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberVelunaraGroupPressScale(interactionSource)
    val shape = velunaraGroupShape(position)
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val container = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainer

    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .scale(pressScale)
            .then(if (isGlass) Modifier.liquidGlassChrome(shape, enabled = true, sheenIntensity = 0.45f) else Modifier),
        glass = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VelunaraGroupIconBadge(
                icon = action.icon,
                variant = action.variant,
                size = 38.dp,
                iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = action.label,
                style = VelunaraText.rowTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

object VelunaraPopupBlockedBridge {
    @JvmStatic
    @JvmOverloads
    fun show(
        activity: ComponentActivity,
        targetUrl: String,
        isIncognito: Boolean,
        onAllowOnce: () -> Unit,
        onAlwaysAllow: () -> Unit,
        onDismiss: () -> Unit = {},
    ) {
        try { com.velunara.browser.live.VelunaraLiveActionBus.postSimple(com.velunara.browser.live.LiveEventKind.POPUP_BLOCKED, "popup", "Pop-up blocked", targetUrl.take(60)) } catch (_: Throwable) {}
        val resolved = java.util.concurrent.atomic.AtomicBoolean(false)
        fun completeOnce(block: () -> Unit) {
            if (resolved.compareAndSet(false, true)) {
                block()
            }
        }
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                completeOnce(onDismiss)
                return@runOnUiThread
            }
            try {
                val dialog = Dialog(activity, R.style.VelunaraContextMenuDialogTheme)
                val composeView = ComposeView(activity).apply {
                    setViewTreeLifecycleOwner(activity)
                    setViewTreeViewModelStoreOwner(activity)
                    setViewTreeSavedStateRegistryOwner(activity)
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                    setContent {
                        val sp = PreferenceManager.getDefaultSharedPreferences(activity)
                        val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                        val paletteId = sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId
                        val isAmoled = sp.getBoolean("sp_amoled", false)
                        val dynamicColor = sp.getBoolean("useDynamicColor", isDynamicColorSupported)

                        val fontState = com.velunara.browser.ui.theme.rememberFontState()
                        val colorStyle = remember(styleName) {
                            try { ColorStyle.valueOf(styleName) } catch (_: Throwable) { ColorStyle.TONAL_SPOT }
                        }

                        VelunaraExpressiveTheme(
                            dynamicColor = dynamicColor,
                            useAmoled = isAmoled,
                            fontState = fontState,
                            colorStyle = colorStyle,
                            paletteId = paletteId,
                        ) {
                            val hostSource = activity.findViewById<android.view.View>(R.id.main)
                                ?: activity.findViewById(android.R.id.content)
                            CompositionLocalProvider(
                                LocalVelunaraGlassSource provides hostSource
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wrapContentHeight(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    VelunaraPopupBlockedSheet(
                                        targetUrl = targetUrl,
                                        isIncognito = isIncognito,
                                        onDismiss = {
                                            dialog.dismiss()
                                            completeOnce(onDismiss)
                                        },
                                        onAllowOnce = { completeOnce(onAllowOnce) },
                                        onAlwaysAllow = { completeOnce(onAlwaysAllow) },
                                        onOpenInBackground = {
                                            completeOnce(onDismiss)
                                            (activity as? com.velunara.browser.activity.MainActivity)?.addAlbum(null, targetUrl, false, isIncognito)
                                        },
                                        onOpenInIncognito = {
                                            completeOnce(onDismiss)
                                            (activity as? com.velunara.browser.activity.MainActivity)?.addAlbum(null, targetUrl, true, true)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                dialog.setContentView(composeView)
                dialog.window?.let { window ->
                    window.setBackgroundDrawableResource(android.R.color.transparent)
                    window.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                    window.setGravity(Gravity.CENTER)
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    window.setDimAmount(0.55f)
                }
                dialog.setCanceledOnTouchOutside(true)
                dialog.setOnCancelListener { completeOnce(onDismiss) }
                dialog.setOnDismissListener { completeOnce(onDismiss) }
                dialog.show()
            } catch (e: Exception) {
                e.printStackTrace()
                completeOnce(onDismiss)
            }
        }
    }
}
