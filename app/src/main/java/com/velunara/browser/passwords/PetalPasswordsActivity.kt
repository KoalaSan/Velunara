package com.velunara.browser.passwords

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraHighRefreshRateManager

// Standalone activity for Velunara Passwords & Autofill Control Center. Pointed to by [VelunaraAutofillService] settingsActivity in velunara_autofill_service_config.xml.
class VelunaraPasswordsActivity : FragmentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(VelunaraAndroidUtils.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VelunaraHighRefreshRateManager.applyHighRefreshRate(this)
        VelunaraAndroidUtils.initTheme(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            VelunaraExpressiveTheme {
                VelunaraPasswordsScreen(
                    activity = this,
                    onNavigateBack = { finish() },
                    isStandaloneActivity = true
                )
            }
        }
    }
}
