package app.anchor.detect

/** What the detector can ask about the current screen. The service backs this with AccessibilityNodeInfo; tests use fakes. */
interface ScreenProbe {
    /** True if a node with this full view id ("pkg:id/name") is visible to the user. */
    fun hasVisibleViewId(fullId: String): Boolean

    /** True if some visible node's content description satisfies [match]. Walks a bounded number of nodes. */
    fun anyVisibleDescription(match: (String) -> Boolean): Boolean

    /** Text of the first node whose view id ends in ":id/<one of names>", or null. */
    fun textOfViewId(names: List<String>): String?
}

sealed interface Verdict {
    data object Clear : Verdict
    /** A short-video feed is on screen. [leaveApp] means go Home rather than Back. */
    data class Shorts(val appId: String, val leaveApp: Boolean) : Verdict
}

class ShortsDetector(private val rules: RuleSet, browserPackages: Set<String>) {
    private val byPackage: Map<String, AppRule> =
        rules.apps.flatMap { rule -> rule.packages.map { it to rule } }.toMap()
    private val browsers: Set<String> = browserPackages - byPackage.keys

    /** Packages the accessibility service should listen to. */
    val watchedPackages: Set<String> = byPackage.keys + browsers

    /** Which switchable id (app rule or "browser") a package belongs to, or null if we ignore it. */
    fun idFor(packageName: String): String? =
        byPackage[packageName]?.id ?: if (packageName in browsers) rules.browser.id else null

    fun detect(packageName: String, probe: ScreenProbe): Verdict {
        val rule = byPackage[packageName]
        if (rule != null) return detectApp(packageName, rule, probe)
        if (packageName in browsers) return detectBrowser(probe)
        return Verdict.Clear
    }

    private fun detectApp(packageName: String, rule: AppRule, probe: ScreenProbe): Verdict {
        if (rule.wholeApp) return Verdict.Shorts(rule.id, leaveApp = true)
        if (rule.viewIds.any { probe.hasVisibleViewId("$packageName:id/$it") }) return Verdict.Shorts(rule.id, false)
        if (rule.descriptions.isNotEmpty()) {
            val prefixes = rule.descriptions.map { it.lowercase() }
            val hit = probe.anyVisibleDescription { desc ->
                val d = desc.lowercase()
                prefixes.any { d.startsWith(it) }
            }
            if (hit) return Verdict.Shorts(rule.id, false)
        }
        return Verdict.Clear
    }

    private fun detectBrowser(probe: ScreenProbe): Verdict {
        val url = probe.textOfViewId(rules.browser.urlBarIds)?.lowercase() ?: return Verdict.Clear
        return if (rules.browser.urlPatterns.any { url.contains(it) }) Verdict.Shorts(rules.browser.id, false) else Verdict.Clear
    }
}
