package com.velunara.browser.activity

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.velunara.browser.R
import com.velunara.browser.compose.settings.VelunaraSettingsBridge
import com.velunara.browser.compose.settings.SettingsCategory
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraBrowserUtils
import com.velunara.browser.unit.VelunaraHighRefreshRateManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
open class SettingsActivity : AppCompatActivity() {

    companion object {
        /**
         * Optional String extra naming a [SettingsCategory] enum constant (e.g.
         * "API_INTEGRATIONS"). When present, Settings opens straight to that category's
         * page instead of the root category list so the user lands directly on the actual
         * page they asked for, not a list they then have to tap through themselves.
         */
        const val EXTRA_SETTINGS_CATEGORY = "settings_category"
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(VelunaraAndroidUtils.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VelunaraHighRefreshRateManager.applyHighRefreshRate(this)
        VelunaraAndroidUtils.initTheme(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val sp = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (sp.getBoolean("sp_immersive_fullscreen", false)) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }

        var initialCategory = SettingsCategory.OVERVIEW
        val requestedCategory = intent?.getStringExtra(EXTRA_SETTINGS_CATEGORY)
        if (requestedCategory != null) {
            try {
                initialCategory = SettingsCategory.valueOf(requestedCategory)
            } catch (_: IllegalArgumentException) {
                // Unknown/typo'd category name - fall back to the overview rather than crash.
            }
        }

        setContentView(VelunaraSettingsBridge.createSettingsView(this, initialCategory) {
            finish()
        })
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_help, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == android.R.id.home) {
            finish()
        } else if (menuItem.itemId == R.id.menu_help) {
            // Help opens the in-app About page: no external destination is assumed.
            setContentView(VelunaraSettingsBridge.createSettingsView(this, SettingsCategory.ABOUT) { finish() })
        }
        return true
    }
}
