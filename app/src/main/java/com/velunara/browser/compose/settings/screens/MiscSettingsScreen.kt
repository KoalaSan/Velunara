package com.velunara.browser.compose.settings.screens
import com.velunara.browser.ui.components.scrollMotionBlur
import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.containment.VelunaraSettingsSection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.Card
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.compose.settings.viewmodel.MiscSettingsViewModel
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.containment.VelunaraGroup
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.velunaraGroupShape
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R

@Composable
fun MiscSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    viewModel: MiscSettingsViewModel = hiltViewModel()
) {
    val autoOpenApps by viewModel.autoOpenApps.collectAsStateWithLifecycle()
    val customTabsEnabled by viewModel.customTabsEnabled.collectAsStateWithLifecycle()
    val customTabsEtp by viewModel.customTabsEtp.collectAsStateWithLifecycle()

    MiscSettingsScreenContent(
        autoOpenApps = autoOpenApps,
        customTabsEnabled = customTabsEnabled,
        customTabsEtp = customTabsEtp,
        onAutoOpenAppsChange = viewModel::setAutoOpenApps,
        onCustomTabsEnabledChange = viewModel::setCustomTabsEnabled,
        onCustomTabsEtpChange = viewModel::setCustomTabsEtp,
        onNavigateBack = onNavigateBack,
        targetHighlightItemId = targetHighlightItemId,
        modifier = modifier
    )
}

@Composable
fun MiscSettingsScreenContent(
    autoOpenApps: Boolean,
    customTabsEnabled: Boolean,
    customTabsEtp: Boolean,
    onAutoOpenAppsChange: (Boolean) -> Unit,
    onCustomTabsEnabledChange: (Boolean) -> Unit,
    onCustomTabsEtpChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    targetHighlightItemId: String? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "misc_settings", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = stringResource(R.string.ui_miscellaneous),
                    subtitle = stringResource(R.string.ui_custom_tabs_external_apps_and),
                    onBack = onNavigateBack
                )
            }
        ) { topInset ->

            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize()
                    .scrollMotionBlur(scrollState)
                    .verticalScroll(scrollState, flingBehavior = com.velunara.browser.ui.theme.layout.velunaraFlingBehavior())
                    .padding(start = 16.dp, end = 16.dp, top = topInset + 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // External Applications & Custom Tabs Card
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_custom_tabs_external_links),
                    icon = Icons.Rounded.OpenInBrowser,
                    cardId = "misc_apps",
                    highlightIds = listOf("misc_custom_tabs", "misc_auto_open_apps"),
                    targetHighlightId = targetHighlightItemId
                ) {
                    com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                        position = com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP,
                        title = stringResource(R.string.ui_velunara_custom_tabs),
                        subtitle = stringResource(R.string.ui_open_links_from_external_apps),
                        icon = Icons.Rounded.OpenInBrowser,
                        checked = customTabsEnabled,
                        onCheckedChange = onCustomTabsEnabledChange
                    )

                    com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                        position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                        title = stringResource(R.string.ui_enhanced_tracking_protection),
                        subtitle = stringResource(R.string.ui_isolate_cross_site_trackers_and),
                        icon = Icons.Rounded.Security,
                        checked = customTabsEtp,
                        onCheckedChange = onCustomTabsEtpChange
                    )

                    com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                        position = com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM,
                        title = stringResource(R.string.ui_auto_open_external_apps),
                        subtitle = stringResource(R.string.ui_allow_youtube_maps_play_store),
                        icon = Icons.Rounded.Launch,
                        checked = autoOpenApps,
                        onCheckedChange = onAutoOpenAppsChange
                    )
                }

                // Velunara Hop: offline mini-game shown when a page can't load because of connectivity
                val offlineGameContext = LocalContext.current
                val offlineGamePrefs = remember(offlineGameContext) {
                    androidx.preference.PreferenceManager.getDefaultSharedPreferences(offlineGameContext)
                }
                var offlineGameEnabled by remember {
                    mutableStateOf(
                        offlineGamePrefs.getBoolean(
                            com.velunara.browser.offlinegame.VelunaraOfflineGameOverlay.PREF_ENABLED,
                            true
                        )
                    )
                }
                VelunaraSettingsSection(
                    title = stringResource(R.string.offline_game_section_title),
                    icon = Icons.Rounded.SportsEsports,
                    cardId = "misc_offline_game",
                    targetHighlightId = targetHighlightItemId
                ) {
                    com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                        position = com.velunara.browser.ui.containment.VelunaraGroupPosition.SINGLE,
                        title = stringResource(R.string.offline_game_setting_title),
                        subtitle = stringResource(R.string.offline_game_setting_subtitle),
                        icon = Icons.Rounded.SportsEsports,
                        checked = offlineGameEnabled,
                        onCheckedChange = { enabled ->
                            offlineGameEnabled = enabled
                            offlineGamePrefs.edit()
                                .putBoolean(
                                    com.velunara.browser.offlinegame.VelunaraOfflineGameOverlay.PREF_ENABLED,
                                    enabled
                                )
                                .apply()
                        }
                    )
                }

                // Quick Settings Tiles
                var showQsDialog by remember { mutableStateOf(false) }
                var showLegacyInstructionsDialog by remember { mutableStateOf(false) }

                VelunaraSettingsSection(
                    title = stringResource(R.string.quick_settings_tiles_title),
                    icon = Icons.Rounded.Widgets,
                    cardId = "misc_quick_settings",
                    targetHighlightId = targetHighlightItemId
                ) {
                    com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                        title = stringResource(R.string.quick_settings_tiles_title),
                        subtitle = stringResource(R.string.quick_settings_tiles_desc),
                        position = com.velunara.browser.ui.containment.VelunaraGroupPosition.SINGLE,
                        leadingIcon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                        onClick = {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                showQsDialog = true
                            } else {
                                showLegacyInstructionsDialog = true
                            }
                        }
                    )
                }

                if (showLegacyInstructionsDialog) {
                    com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
                        onDismissRequest = { showLegacyInstructionsDialog = false },
                        title = { Text(stringResource(R.string.quick_settings_dialog_title)) },
                        text = { Text(stringResource(R.string.quick_settings_dialog_legacy_instructions)) },
                        confirmButton = {
                            com.velunara.browser.ui.kit.TextButton(onClick = { showLegacyInstructionsDialog = false }) {
                                Text(stringResource(R.string.ui_got_it))
                            }
                        }
                    )
                }

                if (showQsDialog) {
                    val qsContext = LocalContext.current
                    com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
                        onDismissRequest = { showQsDialog = false },
                        title = { Text(stringResource(R.string.quick_settings_dialog_title)) },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 380.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                com.velunara.browser.tiles.VelunaraQuickSettingsManager.TILES.forEach { tile ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(tile.titleRes),
                                                style = VelunaraText.rowTitle
                                            )
                                            Text(
                                                text = stringResource(tile.subtitleRes),
                                                style = VelunaraText.rowSubtitle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        com.velunara.browser.ui.kit.FilledTonalButton(
                                            onClick = {
                                                com.velunara.browser.tiles.VelunaraQuickSettingsManager.requestAddTile(
                                                    context = qsContext,
                                                    tile = tile,
                                                    onShowLegacyInstructions = {
                                                        showLegacyInstructionsDialog = true
                                                    }
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(stringResource(R.string.quick_settings_add_tile_btn), style = VelunaraText.button)
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            com.velunara.browser.ui.kit.TextButton(onClick = { showQsDialog = false }) {
                                Text(stringResource(R.string.ui_got_it))
                            }
                        }
                    )
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}
