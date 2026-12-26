package com.velunara.browser.util

/**
 * Single source of truth for Velunara Browser's official external destinations.
 *
 * Rules:
 *  - Never point these at another project's repository, account, website or mailbox.
 *  - Values stay null while no verified, authorized destination exists; the UI must then
 *    hide the corresponding entry instead of opening a dead or third-party link.
 *  - The updater only runs when a verified release source is configured here.
 */
object VelunaraOfficialLinks {

    private const val OWNER = "KoalaSan"
    private const val REPO = "Velunara"

    // Official repository, owned by the project's author.
    val REPOSITORY_URL: String = "https://github.com/$OWNER/$REPO"
    /** Machine-readable endpoint used only by the updater and changelog loader. */
    val RELEASES_URL: String = "https://api.github.com/repos/$OWNER/$REPO/releases"
    /** Human-readable page used for every external link opened in a browser. */
    val RELEASES_PAGE_URL: String = "https://github.com/$OWNER/$REPO/releases"
    val ISSUES_URL: String = "https://github.com/$OWNER/$REPO/issues"
    val REPOSITORY_API: String = "https://api.github.com/repos/$OWNER/$REPO"
    val REPOSITORY_SLUG: String = "$OWNER/$REPO"

    // No verified official website exists yet.
    val WEBSITE_URL: String? = null
    val PRIVACY_POLICY_URL: String? = null
    val TERMS_URL: String? = null

    // No official support mailbox exists yet; feedback is shared through the share sheet.
    val SUPPORT_EMAIL: String? = null

    /** The in-app updater is enabled and reads releases from the official repository above. */
    const val UPDATER_ENABLED: Boolean = true

    val hasRepository: Boolean get() = !REPOSITORY_URL.isNullOrBlank()
    val hasWebsite: Boolean get() = !WEBSITE_URL.isNullOrBlank()
}
