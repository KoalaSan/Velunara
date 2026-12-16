package com.velunara.browser.compose.home

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.containment.VelunaraAlertDialog
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.unit.VelunaraBrowserUtils
import com.velunara.browser.ui.components.allSearchEngines
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

/**
 * Native Velunara Search surface. Providers remain responsible for their own result pages;
 * this screen never scrapes or proxies provider HTML. A future authorized API provider can plug
 * into the result mode without changing the home/search controls.
 */
@Composable
internal fun VelunaraSearchHome(
    onSearch: (String) -> Unit,
    onOpenBookmarks: () -> Unit,
    fallback: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    var selectedEngine by remember(prefs) { mutableStateOf(readNativeSearchEngine(context, prefs)) }
    var enginePickerVisible by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val submit by rememberUpdatedState(onSearch)
    val bookmarks by rememberUpdatedState(onOpenBookmarks)

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key in setOf("sp_search_engine", "searchEngineSwitch", "sp_search_engine_custom", "sp_search_customSearches", "sp_custom_search_engines")) {
                selectedEngine = readNativeSearchEngine(context, prefs)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val engines = remember(context, selectedEngine) { allSearchEngines(context) }
    val selected = engines.firstOrNull { it.index.toString() == selectedEngine }
    val providerName = selected?.name ?: stringResource(R.string.home_search_default_engine)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "VELUNARA SEARCH",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Text(
            text = stringResource(R.string.home_search_external_results, providerName),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = query,
                    onValueChange = { query = it.take(4096) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = context.getString(R.string.ui_search) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    placeholder = { Text(stringResource(R.string.ui_search_or_type_url_2)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { submit(query) }, enabled = query.isNotBlank()) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.ui_search))
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { enginePickerVisible = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(providerName)
                    }
                    IconButton(onClick = { bookmarks() }) {
                        Icon(Icons.Rounded.Bookmarks, contentDescription = stringResource(R.string.ui_bookmarks))
                    }
                    IconButton(onClick = { submit("") }) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = stringResource(R.string.ui_search_suggestions))
                    }
                }
            }
        }
    }

    if (enginePickerVisible) {
        VelunaraAlertDialog(
            onDismissRequest = { enginePickerVisible = false },
            title = stringResource(R.string.ui_search_engine),
            content = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(engines, key = { it.index }) { engine ->
                        TextButton(
                            onClick = {
                                selectedEngine = engine.index.toString()
                                VelunaraBrowserUtils.setDefaultSearchEngine(prefs, selectedEngine)
                                enginePickerVisible = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                Text(
                                    engine.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(engine.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmText = stringResource(android.R.string.cancel),
            onConfirm = { enginePickerVisible = false },
            dismissText = null
        )
    }
}

private fun readNativeSearchEngine(context: android.content.Context, prefs: SharedPreferences): String {
    val legacy = !prefs.getString("sp_search_customSearches", "").isNullOrEmpty() ||
        (prefs.getBoolean("searchEngineSwitch", false) && !prefs.getString("sp_search_engine_custom", "").isNullOrEmpty())
    if (legacy) return "custom"
    val value = prefs.getString("sp_search_engine", "0") ?: "0"
    return value.takeIf { id -> allSearchEngines(context).any { it.index.toString() == id } } ?: "0"
}
