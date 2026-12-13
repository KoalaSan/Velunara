package com.velunara.browser.update

import android.content.Context
import android.app.Activity
import androidx.activity.ComponentActivity

// Stub: Google Play In-App Updates was removed from the FOSS build.
class VelunaraPlayUpdateManager private constructor() {

    companion object {
        @Volatile
        private var instance: VelunaraPlayUpdateManager? = null

        @JvmStatic
        fun getInstance(context: Context): VelunaraPlayUpdateManager {
            return instance ?: synchronized(this) {
                instance ?: VelunaraPlayUpdateManager().also { instance = it }
            }
        }
    }

    fun checkForUpdates(activity: ComponentActivity, isLaunchCheck: Boolean) { }

    fun registerListener(activity: ComponentActivity) { }

    fun unregisterListener() { }

    fun onResume(activity: ComponentActivity) { }

    fun completeUpdate() { }

    fun openPlayStore(context: Context) { }
}
