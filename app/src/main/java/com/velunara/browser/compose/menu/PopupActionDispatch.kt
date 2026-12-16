package com.velunara.browser.compose.menu

/** Resolve the user's choice before dialog dismissal can deny a pending Gecko popup prompt. */
internal fun dispatchPopupAction(action: () -> Unit, dismiss: () -> Unit) {
    try {
        action()
    } finally {
        dismiss()
    }
}
