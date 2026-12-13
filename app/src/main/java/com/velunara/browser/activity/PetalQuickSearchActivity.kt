package com.velunara.browser.activity

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager
import com.velunara.browser.compose.security.VelunaraAppLockBridge
import com.velunara.browser.compose.settings.SettingsCategory
import com.velunara.browser.security.BiometricLockManager
import com.velunara.browser.ui.components.VelunaraOmniboxCommand
import com.velunara.browser.ui.components.VelunaraOmniboxPage
import com.velunara.browser.ui.components.VelunaraVoiceSearchSheet
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraBrowserUtils
import com.velunara.browser.unit.VelunaraHighRefreshRateManager
import com.velunara.browser.widget.VelunaraSearchWidgetProvider
import java.util.function.Consumer

/**
 * Lightweight standalone Quick Search Activity (Chrome/Brave `SearchActivity` parity).
 *
 * Launched by home-screen search widgets, voice search buttons, private search buttons,
 * Quick Settings search/voice tiles, launcher shortcuts, and system [Intent.ACTION_WEB_SEARCH].
 * Keeps `MainActivity` undisturbed in the background while the user searches; pressing Back
 * returns straight to the launcher/caller, and submitting hands off cleanly to a new tab
 * in [MainActivity].
 */
class VelunaraQuickSearchActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_INCOGNITO = "com.velunara.browser.extra.QUICK_SEARCH_INCOGNITO"
        const val EXTRA_START_VOICE = "com.velunara.browser.extra.QUICK_SEARCH_START_VOICE"
        const val EXTRA_INITIAL_QUERY = "com.velunara.browser.extra.QUICK_SEARCH_INITIAL_QUERY"
        const val EXTRA_OPEN_IN_NEW_TAB = "com.velunara.browser.extra.OPEN_IN_NEW_TAB"
    }

    private var isIncognitoState by mutableStateOf(false)
    private var startVoiceState by mutableStateOf(false)
    private var initialQueryState by mutableStateOf("")
    private var launchGeneration by mutableIntStateOf(0)
    private var isUnlockedState by mutableStateOf(false)
    private var unlockedAppLockThisSession = false
    private var lockPromptActive = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(VelunaraAndroidUtils.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        VelunaraAndroidUtils.initTheme(this)
        VelunaraHighRefreshRateManager.applyHighRefreshRate(this)

        applyIntentParams(intent)

        setContent {
            VelunaraExpressiveTheme {
                if (isUnlockedState) {
                    key(launchGeneration) {
                        if (startVoiceState) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() }
                                    ) { finish() }
                            ) {
                                VelunaraVoiceSearchSheet(
                                    onResult = { spoken ->
                                        val trimmed = spoken.trim()
                                        if (trimmed.isNotBlank()) {
                                            launchQueryInBrowser(trimmed)
                                        } else {
                                            finish()
                                        }
                                    },
                                    onDismiss = { finish() }
                                )
                            }
                        } else {
                            VelunaraOmniboxPage(
                                handleBackInternally = true,
                                activity = this@VelunaraQuickSearchActivity,
                                initialQuery = initialQueryState,
                                isIncognito = isIncognitoState,
                                onQuerySubmitted = { query ->
                                    launchQueryInBrowser(query)
                                },
                                onBackPress = { finish() },
                                onCommand = { command ->
                                    handleSlashCommand(command)
                                }
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }
            }
        }

        evaluateAccessAndUnlock()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntentParams(intent)
        launchGeneration++
        evaluateAccessAndUnlock()
    }

    override fun onStart() {
        super.onStart()
        if (!isUnlockedState && !lockPromptActive) {
            evaluateAccessAndUnlock()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations &&
            !isFinishing &&
            !BiometricLockManager.isPromptActive &&
            VelunaraAppLockBridge.isAppLockConfiguredAndEnabled(this)
        ) {
            isUnlockedState = false
            unlockedAppLockThisSession = false
        }
    }

    private fun applyIntentParams(intent: Intent?) {
        val sp = PreferenceManager.getDefaultSharedPreferences(this)
        val fromActionIncognito = intent?.action == VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO
        val fromActionVoice = intent?.action == VelunaraSearchWidgetProvider.ACTION_OPEN_VOICE
        isIncognitoState = (intent?.getBooleanExtra(EXTRA_INCOGNITO, false) == true) || fromActionIncognito
        startVoiceState = (intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true) || fromActionVoice
        initialQueryState = intent?.getStringExtra(EXTRA_INITIAL_QUERY)
            ?: intent?.getStringExtra(SearchManager.QUERY)
            ?: ""

        if (isIncognitoState || sp.getBoolean("sp_app_lock_enabled", false)) {
            VelunaraIncognitoSessionManager.enableIncognitoSecurity(this)
        } else {
            VelunaraIncognitoSessionManager.disableIncognitoSecurity(this)
        }
    }

    private fun evaluateAccessAndUnlock() {
        if (isFinishing || isDestroyed || lockPromptActive) return

        val sp = PreferenceManager.getDefaultSharedPreferences(this)
        val appLockRequired = VelunaraAppLockBridge.isAppLockConfiguredAndEnabled(this) && !unlockedAppLockThisSession
        val incognitoBiometricRequired = isIncognitoState &&
            sp.getBoolean("sp_biometric_incognito_tab_lock", false) &&
            BiometricLockManager.canAuthenticate(this)

        when {
            appLockRequired -> {
                isUnlockedState = false
                lockPromptActive = true
                window.decorView.post {
                    if (isFinishing || isDestroyed) {
                        lockPromptActive = false
                        return@post
                    }
                    VelunaraAppLockBridge.showLockOverlay(
                        activity = this,
                        onUnlocked = Runnable {
                            lockPromptActive = false
                            unlockedAppLockThisSession = true
                            VelunaraAppLockBridge.grantTransientHandoffUnlock()
                            if (isIncognitoState) {
                                VelunaraIncognitoSessionManager.enableIncognitoSecurity(this)
                            }
                            isUnlockedState = true
                        },
                        onCancel = Runnable {
                            lockPromptActive = false
                            finish()
                        }
                    )
                }
            }

            incognitoBiometricRequired -> {
                isUnlockedState = false
                lockPromptActive = true
                BiometricLockManager.authenticate(
                    activity = this,
                    title = getString(R.string.ui_slash_unlock_title),
                    subtitle = getString(R.string.ui_slash_unlock_subtitle),
                    onSuccess = Runnable {
                        lockPromptActive = false
                        VelunaraIncognitoSessionManager.enableIncognitoSecurity(this)
                        isUnlockedState = true
                    },
                    onError = Consumer {
                        lockPromptActive = false
                        finish()
                    }
                )
            }

            else -> {
                isUnlockedState = true
            }
        }
    }

    private fun launchQueryInBrowser(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) {
            finish()
            return
        }
        val wrapped = VelunaraBrowserUtils.queryWrapper(this, trimmed)
        val sp = PreferenceManager.getDefaultSharedPreferences(this)
        val stripTracking = sp.getBoolean("sp_strip_tracking_parameters", true)
        val finalUrl = if (
            stripTracking &&
            (wrapped.startsWith("http://", ignoreCase = true) || wrapped.startsWith("https://", ignoreCase = true))
        ) {
            VelunaraBrowserUtils.cleanTrackingParams(wrapped) ?: wrapped
        } else {
            wrapped
        }

        if (unlockedAppLockThisSession) {
            VelunaraAppLockBridge.grantTransientHandoffUnlock()
        }

        val browserIntent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(finalUrl)
            putExtra(EXTRA_OPEN_IN_NEW_TAB, true)
            putExtra("com.velunara.browser.extra.OPEN_PRIVATE_TAB", isIncognitoState)
            putExtra("velunara_force_full_browser", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(browserIntent)
        finish()
    }

    private fun handleSlashCommand(command: VelunaraOmniboxCommand) {
        if (unlockedAppLockThisSession) {
            VelunaraAppLockBridge.grantTransientHandoffUnlock()
        }
        if (command == VelunaraOmniboxCommand.SETTINGS) {
            startActivity(
                Intent(this, SettingsActivity::class.java).apply {
                    putExtra(SettingsActivity.EXTRA_SETTINGS_CATEGORY, SettingsCategory.OVERVIEW.name)
                }
            )
            finish()
            return
        }
        val mappedAction = when (command) {
            VelunaraOmniboxCommand.TABS -> VelunaraSearchWidgetProvider.ACTION_OPEN_TABS
            VelunaraOmniboxCommand.NEW_TAB -> VelunaraSearchWidgetProvider.ACTION_OPEN_NEW_TAB
            VelunaraOmniboxCommand.NEW_INCOGNITO_TAB -> VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO
            VelunaraOmniboxCommand.HISTORY -> VelunaraSearchWidgetProvider.ACTION_OPEN_HISTORY
            VelunaraOmniboxCommand.BOOKMARKS -> VelunaraSearchWidgetProvider.ACTION_OPEN_BOOKMARKS
            VelunaraOmniboxCommand.DOWNLOADS -> VelunaraSearchWidgetProvider.ACTION_OPEN_DOWNLOADS
            VelunaraOmniboxCommand.READER_MODE -> null
            VelunaraOmniboxCommand.SETTINGS -> null
        }
        if (mappedAction != null) {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    action = mappedAction
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            )
        }
        finish()
    }
}
