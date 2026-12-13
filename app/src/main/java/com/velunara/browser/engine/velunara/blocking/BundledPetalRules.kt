package com.velunara.browser.engine.velunara.blocking

internal object BundledVelunaraRuleGroups {
    const val Ads = "Velunara Ads"
    const val Cookies = "Velunara Cookies"
}

internal data class BundledVelunaraRules private constructor(
    val rules: List<VelunaraRule>,
) {
    val matcher = VelunaraMatcherSnapshot.compile(rules)

    val cookieCosmeticRules: List<VelunaraRule>
        get() = rules.filter { rule ->
            rule.active && rule.action == VelunaraRuleAction.Cosmetic &&
                rule.kind == VelunaraRuleKind.CosmeticCss &&
                rule.group == BundledVelunaraRuleGroups.Cookies
        }

    val adCosmeticRules: List<VelunaraRule>
        get() = rules.filter { rule ->
            rule.active && rule.action == VelunaraRuleAction.Cosmetic &&
                rule.kind == VelunaraRuleKind.CosmeticCss &&
                rule.group == BundledVelunaraRuleGroups.Ads
        }

    fun adCosmeticSelectors(pageUrl: String?): List<String> {
        if (pageUrl == null) return emptyList()
        return matcher.cosmeticRules(pageUrl, profileId = "")
            .filter { rule -> rule.group == BundledVelunaraRuleGroups.Ads }
            .mapNotNull(VelunaraRule::cosmeticSelector)
    }

    companion object {
        val Empty = BundledVelunaraRules(emptyList())

        fun parse(text: String): BundledVelunaraRules {
            val preview = VelunaraRuleFormat.parse(text)
            require(preview.isApplicable) { "Invalid bundled Velunara Rules" }
            require(preview.rules.all(::isSupportedBundledRule)) {
                "Unsupported bundled Velunara Rule"
            }
            require(preview.rules.map(VelunaraRule::id).distinct().size == preview.rules.size) {
                "Duplicate bundled Velunara Rule id"
            }
            return BundledVelunaraRules(preview.rules)
        }

        fun parseOrEmpty(text: String): BundledVelunaraRules =
            runCatching { parse(text) }.getOrDefault(Empty)

        private fun isSupportedBundledRule(rule: VelunaraRule): Boolean =
            rule.active && rule.profileId == null && when (rule.group) {
                BundledVelunaraRuleGroups.Ads -> true
                BundledVelunaraRuleGroups.Cookies ->
                    rule.action == VelunaraRuleAction.Cosmetic &&
                        rule.kind == VelunaraRuleKind.CosmeticCss
                else -> false
            }
    }
}
