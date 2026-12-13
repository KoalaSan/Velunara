package com.velunara.browser.setup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VelunaraSetupGateTest {
    @Test fun cleanInstallShowsSetup() = assertTrue(SetupCompletionPolicy.shouldShow(false, true, true))
    @Test fun clearedProfileShowsSetupEvenWhenInstallIsOld() = assertTrue(SetupCompletionPolicy.shouldShow(false, false, true))
    @Test fun interruptedSetupRemainsEligible() = assertTrue(SetupCompletionPolicy.shouldShow(false, false, true))
    @Test fun completedUpdateSkipsSetup() = assertFalse(SetupCompletionPolicy.shouldShow(true, false, false))
    @Test fun unmarkedProfileShowsSetupUntilExplicitlyCompleted() = assertTrue(SetupCompletionPolicy.shouldShow(false, false, false))
}
