package com.velunara.browser.setup

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Single owner of "should the first-run setup be on screen".
 *
 * The previous `VelunaraSetupBridge.showSetup()` was never called from anywhere, so first-run never
 * appeared and `sp_welcome_shown` (read by the default-browser prompt) was never written. The setup
 * is now a Compose overlay mounted in `VelunaraRootApp`, driven by [visible].
 */
object VelunaraSetupGate {
    const val KEY_DONE = "sp_setup_v2_done"
    const val KEY_WELCOME_SHOWN = "sp_welcome_shown"
    const val KEY_XP_AWARDED = "sp_setup_xp_awarded"
    const val WELCOME_XP = 25L

    var visible: Boolean by mutableStateOf(false)
        private set

    private var evaluated = false

    // Call once from the root composable. Safe to call on every recomposition.
    fun evaluate(context: Context) {
        if (evaluated) return
        evaluated = true
        val state = statePrefs(context)
        if (state.getBoolean(KEY_DONE, false)) return
        // The dedicated state file is deliberately excluded from Android backup.  Its absence is
        // therefore the only reliable signal for a clean install or `pm clear`; default browser
        // preferences may be restored by Android and must never suppress first-run setup.
        // Users upgrading from a build that predates this state file see the flow once, then get
        // the normal update behaviour after completing or explicitly skipping it.
        visible = true
    }

    // Re-open the guided setup on demand (e.g. from Settings).
    fun show() {
        evaluated = true
        visible = true
    }

    fun complete(context: Context) {
        statePrefs(context).edit()
            .putBoolean(KEY_DONE, true)
            .putBoolean(KEY_WELCOME_SHOWN, true)
            .apply()
        visible = false
    }

    private fun statePrefs(context: Context) =
        context.applicationContext.getSharedPreferences("velunara_setup_state", Context.MODE_PRIVATE)

}

internal object SetupCompletionPolicy {
    fun shouldShow(done: Boolean, freshInstall: Boolean = false, emptyProfile: Boolean = false): Boolean =
        !done
}
