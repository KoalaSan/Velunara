package com.velunara.browser.compose.menu

import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.*
import org.junit.Test

class PopupActionDispatchTest {
    @Test fun allowWinsOverDismissalAndCompletesThePromptOnlyOnce() {
        val resolved = AtomicBoolean(false)
        val decisions = mutableListOf<Boolean>()
        fun complete(allow: Boolean) {
            if (resolved.compareAndSet(false, true)) decisions.add(allow)
        }
        var closed = false
        dispatchPopupAction(
            action = { complete(true) },
            dismiss = { closed = true; complete(false) }
        )
        assertEquals(listOf(true), decisions)
        assertTrue(closed)
    }

    @Test fun dismissalStillDeniesAnUnresolvedPrompt() {
        var decision: Boolean? = null
        dispatchPopupAction(action = {}, dismiss = { decision = false })
        assertEquals(false, decision)
    }

    @Test fun failingActionStillClosesTheDialog() {
        var closed = false
        try {
            dispatchPopupAction(action = { throw IllegalStateException("test") }, dismiss = { closed = true })
            fail("Action failure should propagate")
        } catch (_: IllegalStateException) {
            assertTrue(closed)
        }
    }
}
