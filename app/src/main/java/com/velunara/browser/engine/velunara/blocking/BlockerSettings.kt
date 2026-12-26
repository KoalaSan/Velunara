package com.velunara.browser.engine.velunara.blocking

data class BlockerSettings(
    val blockAdsAndTrackers: Boolean = true,
    val hideCookieConsent: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
)
