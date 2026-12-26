/*
 * VelunaraDeleteScreen.kt
 * Material 3 Expressive Clear Browsing Data / Delete History Screen for Velunara Browser.
 * Fully follows app theme, color scheme, expressiveness, expressive feature tiles,
 * with Velunara's shared grouped toggle rows.
 */

package com.velunara.browser.compose.settings

import android.content.SharedPreferences
import com.velunara.browser.ui.theme.VelunaraText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.R
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraHeroCard
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.velunaraGroupShape
import com.velunara.browser.ui.containment.VelunaraSectionLabel
import com.velunara.browser.ui.theme.*
import com.velunara.browser.unit.VelunaraBrowserUtils
import androidx.compose.ui.res.stringResource

object VelunaraDeleteBridge {
    @JvmStatic
    @JvmOverloads
    fun createDeleteView(
        activity: ComponentActivity,
        onBackPress: Runnable,
        backgroundSnapshot: androidx.compose.ui.graphics.ImageBitmap? = null
    ): ComposeView {
        val snapshotBitmap = backgroundSnapshot ?: com.velunara.browser.predictive.VelunaraContentSnapshot.current?.asImageBitmap()
        return ComposeView(activity).apply {
            setViewTreeLifecycleOwner(activity)
            setViewTreeViewModelStoreOwner(activity)
            setViewTreeSavedStateRegistryOwner(activity)
            setViewTreeOnBackPressedDispatcherOwner(activity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val sp = remember { androidx.preference.PreferenceManager.getDefaultSharedPreferences(context) }

                var styleName by remember { mutableStateOf(sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT") }
                var paletteId by remember { mutableStateOf(sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId) }
                var dynamicColor by remember { mutableStateOf(sp.getBoolean("useDynamicColor", isDynamicColorSupported)) }
                var isAmoled by remember { mutableStateOf(sp.getBoolean("sp_amoled", false)) }
                var themeConfigName by remember { mutableStateOf(sp.getString("sp_theme_config", "FOLLOW_SYSTEM") ?: "FOLLOW_SYSTEM") }

                DisposableEffect(sp) {
                    val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        if (key == null || key == "sp_color_style" || key == "sp_palette_id" || key == "useDynamicColor" || key == "sp_amoled" || key == "sp_theme_config") {
                            styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                            paletteId = sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId
                            dynamicColor = sp.getBoolean("useDynamicColor", isDynamicColorSupported)
                            isAmoled = sp.getBoolean("sp_amoled", false)
                            themeConfigName = sp.getString("sp_theme_config", "FOLLOW_SYSTEM") ?: "FOLLOW_SYSTEM"
                        }
                    }
                    sp.registerOnSharedPreferenceChangeListener(listener)
                    onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
                }

                val fontState = com.velunara.browser.ui.theme.rememberFontState()
                val colorStyle = remember(styleName) {
                    try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }
                }
                val themeConfig = remember(themeConfigName) {
                    try { ThemeConfig.valueOf(themeConfigName) } catch (e: Exception) { ThemeConfig.FOLLOW_SYSTEM }
                }
                val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
                val isDarkTheme = when (themeConfig) {
                    ThemeConfig.FOLLOW_SYSTEM -> systemDark
                    ThemeConfig.LIGHT -> false
                    ThemeConfig.DARK -> true
                }

                VelunaraExpressiveTheme(
                    darkTheme = isDarkTheme,
                    dynamicColor = dynamicColor,
                    useAmoled = isAmoled,
                    fontState = fontState,
                    colorStyle = colorStyle,
                    paletteId = paletteId
                ) {
                    VelunaraDeleteScreen(
                        backgroundSnapshot = snapshotBitmap,
                        onBackPress = { onBackPress.run() }
                    )
                }
            }
            addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: android.view.View) {}
                override fun onViewDetachedFromWindow(v: android.view.View) {
                    removeOnAttachStateChangeListener(this)
                    com.velunara.browser.predictive.VelunaraContentSnapshot.clear()
                }
            })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraDeleteScreen(
    backgroundSnapshot: androidx.compose.ui.graphics.ImageBitmap? = null,
    onBackPress: () -> Unit
) {
    val context = LocalContext.current
    val localizedResources = androidx.compose.ui.platform.LocalResources.current
    val sp = remember { androidx.preference.PreferenceManager.getDefaultSharedPreferences(context) }

    var clearHistory by remember { mutableStateOf(sp.getBoolean("sp_clear_history", false)) }
    var clearCache by remember { mutableStateOf(sp.getBoolean("sp_clear_cache", false)) }
    var clearIndexedDB by remember { mutableStateOf(sp.getBoolean("sp_clearIndexedDB", false)) }
    var clearCookie by remember { mutableStateOf(sp.getBoolean("sp_clear_cookie", false)) }
    var clearPermissions by remember { mutableStateOf(sp.getBoolean("sp_clear_permissions", false)) }
    var clearAutofill by remember { mutableStateOf(sp.getBoolean("sp_clear_autofill", false)) }
    var clearDatabase by remember { mutableStateOf(sp.getBoolean("sp_deleteDatabase", false)) }
    var clearSettings by remember { mutableStateOf(sp.getBoolean("sp_clear_settings", false)) }
    var clearTabsOnExit by remember { mutableStateOf(sp.getBoolean(VelunaraBrowserUtils.PREF_CLEAR_TABS_ON_EXIT, false)) }
    var clearQuit by remember { mutableStateOf(sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)) }

    var cacheInfo by remember { mutableStateOf<com.velunara.browser.unit.VelunaraCacheManager.CacheSizeInfo?>(null) }
    var cacheRefreshTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(cacheRefreshTrigger) {
        cacheInfo = try {
            com.velunara.browser.unit.VelunaraCacheManager.calculateCacheSize(context)
        } catch (_: Throwable) {
            null
        }
    }

    var showConfirmDialog by remember { mutableStateOf(false) }

    if (showConfirmDialog) {
        com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.ui_clear_selected_browsing_data),
                    style = VelunaraText.dialogTitle
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.ui_this_action_will_permanently_delete),
                    style = VelunaraText.dialogBody
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        VelunaraBrowserUtils.clearBrowserData(context) {
                            cacheRefreshTrigger++
                            com.velunara.browser.view.VelunaraToast.show(context, R.string.app_ok)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.ui_clear_now))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(stringResource(R.string.ui_cancel))
                }
            }
        )
    }

    val isStandaloneActivity = (context as? android.app.Activity) is com.velunara.browser.activity.SettingsActivity
    val hasSubOverlay = showConfirmDialog

    if (hasSubOverlay) {
        androidx.activity.compose.BackHandler(enabled = true) {
            showConfirmDialog = false
        }
    }

    val content = @Composable {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
                modifier = Modifier.fillMaxSize(),
                pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "delete_page", modifier = Modifier.fillMaxSize()) },
                header = { headerModifier, headerBackdrop ->
                    ExpressiveHeader(
                        modifier = headerModifier,
                        backdrop = headerBackdrop,
                        title = localizedResources.getString(R.string.menu_delete),
                        subtitle = "Clear Browsing Data & History",
                        onBack = { if (showConfirmDialog) showConfirmDialog = false else onBackPress() }
                    )
                }
            ) { topInset ->
            Column(
                modifier = Modifier.fillMaxSize()
            ) {

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = topInset + 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    VelunaraHeroCard {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                VelunaraGroupIconBadge(Icons.Rounded.DeleteSweep)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ui_clear_browsing_data),
                                        style = VelunaraText.cardTitle
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.ui_choose_items_to_erase_settings),
                                        style = VelunaraText.cardBody,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            val info = cacheInfo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Websites & App Cache: ${info?.formattedSize ?: "Calculating…"}",
                                        style = VelunaraText.rowTitle
                                    )
                                    if (info != null) {
                                        val webBytes = (info.details["gecko_web_cache"] ?: 0L) +
                                            (info.details["app_cache"] ?: 0L) +
                                            (info.details["external_cache"] ?: 0L) +
                                            (info.details["code_cache"] ?: 0L)
                                        val siteBytes = info.details["site_storage"] ?: 0L
                                        val thumbBytes = info.details["thumbnails"] ?: 0L
                                        Text(
                                            text = "Web cache ${com.velunara.browser.unit.VelunaraCacheManager.formatBytes(webBytes)} · Site data ${com.velunara.browser.unit.VelunaraCacheManager.formatBytes(siteBytes)} · Thumbnails ${com.velunara.browser.unit.VelunaraCacheManager.formatBytes(thumbBytes)}",
                                            style = VelunaraText.caption,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                com.velunara.browser.ui.kit.FilledTonalButton(
                                    onClick = {
                                        com.velunara.browser.unit.VelunaraCacheManager.clearCache(
                                            context = context,
                                            flags = com.velunara.browser.unit.VelunaraCacheManager.Flags.ALL_CACHES
                                        ) {
                                            cacheRefreshTrigger++
                                            com.velunara.browser.view.VelunaraToast.show(context, "Cache cleared")
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Quick Clear Cache", style = VelunaraText.badge)
                                }
                            }
                        }
                    }

                    // Stack of position-aware items with RvSystemMonitor containment shape group
                    VelunaraSectionLabel("Data Categories")

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = localizedResources.getString(R.string.album_title_history),
                            subtitle = stringResource(R.string.ui_clear_visited_web_pages_and),
                            checked = clearHistory,
                            onCheckedChange = {
                                clearHistory = it
                                sp.edit().putBoolean("sp_clear_history", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = localizedResources.getString(R.string.clear_title_cache),
                            subtitle = stringResource(R.string.ui_frees_up_space_by_clearing),
                            checked = clearCache,
                            onCheckedChange = {
                                clearCache = it
                                sp.edit().putBoolean("sp_clear_cache", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SECONDARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CleaningServices,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = localizedResources.getString(R.string.setting_title_dom),
                            subtitle = stringResource(R.string.ui_local_website_data_and_offline),
                            checked = clearIndexedDB,
                            onCheckedChange = {
                                clearIndexedDB = it
                                sp.edit().putBoolean("sp_clearIndexedDB", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.TERTIARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Storage,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = localizedResources.getString(R.string.setting_title_cookie),
                            subtitle = localizedResources.getString(R.string.setting_summary_cookie_delete),
                            checked = clearCookie,
                            onCheckedChange = {
                                clearCookie = it
                                sp.edit().putBoolean("sp_clear_cookie", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Cookie,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = stringResource(R.string.ui_site_permissions_location_etc),
                            subtitle = "Reset camera, microphone, location & notification grants",
                            checked = clearPermissions,
                            onCheckedChange = {
                                clearPermissions = it
                                sp.edit().putBoolean("sp_clear_permissions", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.TERTIARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Security,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = stringResource(R.string.ui_autofill_passwords_logins),
                            subtitle = "Clear cached authentication sessions & HTTP auth credentials",
                            checked = clearAutofill,
                            onCheckedChange = {
                                clearAutofill = it
                                sp.edit().putBoolean("sp_clear_autofill", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Password,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = "Open Tabs & Session State",
                            subtitle = "Clear persisted open tabs, groups & recently closed undo list",
                            checked = clearTabsOnExit,
                            onCheckedChange = {
                                clearTabsOnExit = it
                                sp.edit().putBoolean(VelunaraBrowserUtils.PREF_CLEAR_TABS_ON_EXIT, it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SECONDARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Tab,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = localizedResources.getString(R.string.title_appDatabase),
                            subtitle = localizedResources.getString(R.string.setting_backup_sumDatabase),
                            checked = clearDatabase,
                            onCheckedChange = {
                                clearDatabase = it
                                sp.edit().putBoolean("sp_deleteDatabase", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SECONDARY,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.FolderSpecial,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = localizedResources.getString(R.string.setting_label),
                            subtitle = localizedResources.getString(R.string.setting_backup_sumSettings),
                            checked = clearSettings,
                            onCheckedChange = {
                                clearSettings = it
                                sp.edit().putBoolean("sp_clear_settings", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = null,
                                )
                            }
                        )

                        com.velunara.browser.ui.containment.VelunaraGroupControlRow(
                            title = localizedResources.getString(R.string.clear_title_quit),
                            subtitle = stringResource(R.string.ui_automatically_clear_history_cache_and),
                            checked = clearQuit,
                            onCheckedChange = {
                                clearQuit = it
                                sp.edit().putBoolean("sp_clear_quit", it).putBoolean("sp_clear_on_exit", it).apply()
                            },
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM,
                            variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.ERROR,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                VelunaraHeroCard {
                    Box(modifier = Modifier.padding(16.dp)) {
                        Button(
                            onClick = { showConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.ui_clear_selected_data),
                                style = VelunaraText.button
                            )
                        }
                    }
                }
            }
            }
        }
    }
    }

    if (!isStandaloneActivity) {
        com.velunara.browser.predictive.VelunaraPredictiveBackSurface(
            enabled = !hasSubOverlay,
            onBack = onBackPress,
        ) {
            com.velunara.browser.predictive.VelunaraScreenWrapper(backgroundSnapshot = backgroundSnapshot) {
                content()
            }
        }
    } else {
        content()
    }
}
