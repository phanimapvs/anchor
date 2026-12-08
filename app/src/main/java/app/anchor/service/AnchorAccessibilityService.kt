package app.anchor.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import app.anchor.anchor
import app.anchor.data.BlockEvent
import app.anchor.detect.ShortsDetector
import app.anchor.detect.Verdict
import app.anchor.policy.BlockAction
import app.anchor.policy.Escalator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

/**
 * Watches only short-video apps and browsers. When a Shorts/Reels player is on screen and blocking is on,
 * it presses Back (or Home for apps that are nothing but a feed).
 */
class AnchorAccessibilityService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val escalator = Escalator()
    private lateinit var detector: ShortsDetector
    private var lastToast = 0L
    private var lastExpand = 0L

    private val check = Runnable { sweep() }
    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onServiceConnected() {
        detector = ShortsDetector(anchor.rules, anchor.browserPackages())
        serviceInfo = serviceInfo.apply { packageNames = detector.watchedPackages.toTypedArray() }
        running = true
        // No screen event fires when a pause runs out, so look again the moment it ends.
        uiScope.launch {
            anchor.settings.state.distinctUntilChangedBy { it.pauseEndElapsed to it.enabled }.collect { state ->
                main.removeCallbacks(check)
                val left = state.pauseRemainingMs(SystemClock.elapsedRealtime())
                main.postDelayed(check, if (left > 0) left + 300 else 300)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!::detector.isInitialized) return
        val pkg = event.packageName?.toString() ?: return
        val id = detector.idFor(pkg) ?: return
        if (!anchor.settings.state.value.shouldBlock(id, SystemClock.elapsedRealtime())) return
        // Coalesce bursts of content-change events into one look at the screen.
        main.removeCallbacks(check)
        val delay = if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) 0L else 120L
        main.postDelayed(check, delay)
    }

    /** Looks at the focused window and any picture-in-picture window. */
    private fun sweep() {
        val now = SystemClock.elapsedRealtime()
        val state = anchor.settings.state.value
        rootInActiveWindow?.let { root ->
            val pkg = root.packageName?.toString() ?: return@let
            val id = detector.idFor(pkg) ?: return@let
            if (state.shouldBlock(id, now)) inspect(pkg, root)
        }
        // A Short shrunk into a floating mini-player keeps playing after Back/Home. Bring it back
        // full screen; the next screen event then backs out of it like any other Short.
        val pip = runCatching { windows }.getOrNull().orEmpty().filter { it.isInPictureInPictureMode }
        for (w in pip) {
            val root = w.root ?: continue
            val pkg = root.packageName?.toString() ?: continue
            val id = detector.idFor(pkg) ?: continue
            if (!state.shouldBlock(id, now)) continue
            if (detector.detect(pkg, NodeProbe(root)) !is Verdict.Shorts) continue
            if (now - lastExpand < 3_000) continue
            lastExpand = now
            packageManager.getLaunchIntentForPackage(pkg)?.let {
                startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
            }
        }
    }

    private fun inspect(pkg: String, root: android.view.accessibility.AccessibilityNodeInfo) {
        val verdict = detector.detect(pkg, NodeProbe(root)) as? Verdict.Shorts ?: return
        val action = escalator.next(SystemClock.uptimeMillis(), verdict.leaveApp) ?: return
        performGlobalAction(if (action == BlockAction.HOME) GLOBAL_ACTION_HOME else GLOBAL_ACTION_BACK)
        notifyBlocked(verdict.appId)
        val event = BlockEvent(at = System.currentTimeMillis(), appId = verdict.appId, action = action.name)
        scope.launch { anchor.db.blocks().insert(event) }
    }

    private fun notifyBlocked(appId: String) {
        val now = SystemClock.uptimeMillis()
        if (now - lastToast < 3_000) return
        lastToast = now
        Toast.makeText(this, "ANCHOR kept you out of ${anchor.rules.nameOf(appId)}", Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        running = false
        main.removeCallbacks(check)
        scope.cancel()
        uiScope.cancel()
        super.onDestroy()
    }

    companion object {
        /** True while the system has the service bound in this process. */
        @Volatile var running = false
    }
}
