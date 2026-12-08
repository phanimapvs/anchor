package app.anchor.service

import android.view.accessibility.AccessibilityNodeInfo
import app.anchor.detect.ScreenProbe

/** Answers the detector's questions from the live window tree. */
class NodeProbe(private val root: AccessibilityNodeInfo, private val maxNodes: Int = 500) : ScreenProbe {
    private val pkg = root.packageName?.toString().orEmpty()

    override fun hasVisibleViewId(fullId: String): Boolean =
        root.findAccessibilityNodeInfosByViewId(fullId).any { it.isVisibleToUser }

    override fun anyVisibleDescription(match: (String) -> Boolean): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        var seen = 0
        while (queue.isNotEmpty() && seen < maxNodes) {
            val node = queue.removeFirst()
            seen++
            val desc = node.contentDescription
            if (desc != null && node.isVisibleToUser && match(desc.toString())) return true
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::addLast)
        }
        return false
    }

    override fun textOfViewId(names: List<String>): String? {
        for (name in names) {
            val hit = root.findAccessibilityNodeInfosByViewId("$pkg:id/$name").firstOrNull { !it.text.isNullOrBlank() }
            if (hit != null) return hit.text.toString()
        }
        return null
    }
}
