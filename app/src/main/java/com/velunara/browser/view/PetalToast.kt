package com.velunara.browser.view

import android.content.Context
import androidx.annotation.StringRes
import com.velunara.browser.ui.components.VelunaraSnackbarDispatcher
import com.velunara.browser.ui.components.VelunaraSnackbarType

/**
 * Velunara's single source of truth for transient popup messages.
 * All messages dispatch directly through VelunaraSnackbarDispatcher to be displayed
 * via the Material 3 Expressive VelunaraSnackbar component.
 */
object VelunaraToast {

    const val LENGTH_SHORT = 0
    const val LENGTH_LONG = 1

    @JvmStatic
    fun show(context: Context?, @StringRes stringResId: Int) {
        if (context == null) return
        show(context, context.getString(stringResId))
    }

    @JvmStatic
    fun show(context: Context?, @StringRes stringResId: Int, duration: Int) {
        if (context == null) return
        show(context, context.getString(stringResId), duration)
    }

    @JvmStatic
    fun show(
        context: Context?,
        @StringRes stringResId: Int,
        duration: Int,
        actionLabel: String?,
        onAction: (() -> Unit)?
    ) {
        if (context == null) return
        show(context, context.getString(stringResId), duration, actionLabel, onAction)
    }

    @JvmStatic
    fun show(
        context: Context?,
        @StringRes stringResId: Int,
        duration: Int,
        actionLabel: String?,
        onAction: Runnable?
    ) {
        if (context == null) return
        val actionCallback: (() -> Unit)? = if (onAction != null) { { onAction.run() } } else null
        show(context, context.getString(stringResId), duration, actionLabel, actionCallback)
    }

    @JvmStatic
    fun show(context: Context?, text: String?) {
        show(context, text, LENGTH_SHORT)
    }

    @JvmStatic
    fun show(context: Context?, text: String?, duration: Int) {
        show(context, text, duration, null, null as (() -> Unit)?)
    }

    @JvmStatic
    fun show(
        context: Context?,
        text: String?,
        duration: Int,
        actionLabel: String?,
        onAction: (() -> Unit)?
    ) {
        if (text.isNullOrBlank()) return

        var type = VelunaraSnackbarType.INFO
        val lower = text.lowercase()
        if (lower.contains("failed") || lower.contains("error") || lower.contains("disabled") || lower.contains("crashed")) {
            type = VelunaraSnackbarType.WARNING
        } else if (lower.contains("success") || lower.contains("saved") || lower.contains("done") || lower.contains("installed") || lower.contains("enabled")) {
            type = VelunaraSnackbarType.SUCCESS
        }

        val durationMs = if (duration == LENGTH_LONG) 4500L else 3000L

        VelunaraSnackbarDispatcher.show(
            message = text,
            type = type,
            actionLabel = actionLabel,
            durationMs = durationMs,
            onAction = onAction
        )
    }

    @JvmStatic
    fun show(
        context: Context?,
        text: String?,
        duration: Int,
        actionLabel: String?,
        onAction: Runnable?
    ) {
        val actionCallback: (() -> Unit)? = if (onAction != null) { { onAction.run() } } else null
        show(context, text, duration, actionLabel, actionCallback)
    }

    @JvmStatic
    fun show(context: Context?, text: String?, type: VelunaraSnackbarType) {
        show(context, text, type, null, null as (() -> Unit)?)
    }

    @JvmStatic
    fun show(
        context: Context?,
        text: String?,
        type: VelunaraSnackbarType,
        actionLabel: String?,
        onAction: (() -> Unit)?
    ) {
        if (text.isNullOrBlank()) return

        val durationMs = 3200L

        VelunaraSnackbarDispatcher.show(
            message = text,
            type = type,
            actionLabel = actionLabel,
            durationMs = durationMs,
            onAction = onAction
        )
    }

    @JvmStatic
    fun show(
        context: Context?,
        text: String?,
        type: VelunaraSnackbarType,
        actionLabel: String?,
        onAction: Runnable?
    ) {
        val actionCallback: (() -> Unit)? = if (onAction != null) { { onAction.run() } } else null
        show(context, text, type, actionLabel, actionCallback)
    }
}
