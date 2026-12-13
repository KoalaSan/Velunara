package com.velunara.browser.unit

/**
 * Registry of all languages supported by Velunara Browser.
 * Each entry provides the BCP-47 tag, native script display name,
 * and English language name for search and clarity.
 */
data class VelunaraLanguage(
    val tag: String,
    val nativeName: String,
    val englishName: String
) {
    val displayLabel: String
        get() = if (tag == "system") {
            nativeName
        } else if (nativeName.equals(englishName, ignoreCase = true)) {
            nativeName
        } else {
            "$nativeName ($englishName)"
        }
}

object VelunaraLanguages {

    val ALL_LANGUAGES: List<VelunaraLanguage> = listOf(
        VelunaraLanguage("system", "System Default", "Follow Device Language"),
        VelunaraLanguage("en", "English", "English"),
        VelunaraLanguage("hi-Latn", "Hinglish", "Hindi in English"),
        VelunaraLanguage("hi", "हिन्दी", "Hindi"),
        VelunaraLanguage("es", "Español", "Spanish"),
        VelunaraLanguage("fr", "Français", "French"),
        VelunaraLanguage("de", "Deutsch", "German"),
        VelunaraLanguage("zh", "中文 (简体)", "Chinese Simplified"),
        VelunaraLanguage("zh-rTW", "中文 (繁體)", "Chinese Traditional"),
        VelunaraLanguage("ar", "العربية", "Arabic"),
        VelunaraLanguage("pt", "Português", "Portuguese"),
        VelunaraLanguage("ru", "Русский", "Russian"),
        VelunaraLanguage("ja", "日本語", "Japanese"),
        VelunaraLanguage("it", "Italiano", "Italian"),
        VelunaraLanguage("nl", "Nederlands", "Dutch"),
        VelunaraLanguage("pl", "Polski", "Polish"),
        VelunaraLanguage("tr", "Türkçe", "Turkish"),
        VelunaraLanguage("vi", "Tiếng Việt", "Vietnamese"),
        VelunaraLanguage("id", "Bahasa Indonesia", "Indonesian"),
        VelunaraLanguage("cs", "Čeština", "Czech"),
        VelunaraLanguage("el", "Ελληνικά", "Greek"),
        VelunaraLanguage("et", "Eesti", "Estonian"),
        VelunaraLanguage("fa", "فارسی", "Persian"),
        VelunaraLanguage("he", "עברית", "Hebrew"),
        VelunaraLanguage("hu", "Magyar", "Hungarian"),
        VelunaraLanguage("ro", "Română", "Romanian"),
        VelunaraLanguage("sv", "Svenska", "Swedish"),
        VelunaraLanguage("sr", "Српски", "Serbian Cyrillic"),
        VelunaraLanguage("b+sr+Latn", "Srpski", "Serbian Latin"),
        VelunaraLanguage("uk", "Українська", "Ukrainian")
    )

    fun findLanguage(tag: String?): VelunaraLanguage {
        if (tag.isNullOrBlank() || tag == "system") return ALL_LANGUAGES.first()
        return ALL_LANGUAGES.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
            ?: ALL_LANGUAGES.first()
    }
}
