package app.anchor.detect

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Detection rules. Kept as data (assets/rules.json) so a broken rule after an app update is a text edit, not a rebuild. */
@Serializable
data class RuleSet(
    val version: Int,
    val apps: List<AppRule>,
    val browser: BrowserRule,
) {
    /** Every app id the person can switch on or off, browsers included. */
    val allIds: List<String> get() = apps.map { it.id } + browser.id

    fun nameOf(id: String): String = apps.firstOrNull { it.id == id }?.name ?: if (id == browser.id) browser.name else id

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): RuleSet = json.decodeFromString(serializer(), text)
    }
}

@Serializable
data class AppRule(
    val id: String,
    val name: String,
    val packages: List<String>,
    /** View id names (without the "package:id/" prefix) that only exist on the short-video player. */
    val viewIds: List<String> = emptyList(),
    /** Content descriptions that mark the player, matched as a case-insensitive prefix. */
    val descriptions: List<String> = emptyList(),
    /** The whole app is a short-video feed: leave it as soon as it opens. */
    val wholeApp: Boolean = false,
    val note: String? = null,
)

@Serializable
data class BrowserRule(
    val id: String = "browser",
    val name: String = "Browsers",
    /** View id names of address bars across common browsers. */
    val urlBarIds: List<String>,
    /** Lower-case fragments of short-video URLs. */
    val urlPatterns: List<String>,
)
