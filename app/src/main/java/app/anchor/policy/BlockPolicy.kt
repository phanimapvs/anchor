package app.anchor.policy

/**
 * Everything the blocker needs to decide, as plain values.
 *
 * Pause timing uses the monotonic boot clock (elapsedRealtime), which the user cannot change, so
 * setting the phone's clock back cannot stretch a break. The wall-clock [pausedUntil] is only for
 * showing "back on at". A reboot ends any pause (the boot clock restarts below the stored start).
 */
data class BlockState(
    val enabled: Boolean = true,
    val pausedUntil: Long = 0L,
    val pauseStartElapsed: Long = 0L,
    val pauseEndElapsed: Long = 0L,
    val disabledApps: Set<String> = emptySet(),
) {
    fun isPaused(elapsed: Long): Boolean =
        pauseEndElapsed > 0 && elapsed >= pauseStartElapsed && elapsed < pauseEndElapsed

    fun pauseRemainingMs(elapsed: Long): Long = if (isPaused(elapsed)) pauseEndElapsed - elapsed else 0L

    /** Share of the pause still left, 1 at the start and 0 when blocking resumes. */
    fun pauseLeftFraction(elapsed: Long): Float {
        if (!isPaused(elapsed)) return 0f
        return ((pauseEndElapsed - elapsed).toFloat() / (pauseEndElapsed - pauseStartElapsed)).coerceIn(0f, 1f)
    }

    fun shouldBlock(appId: String, elapsed: Long): Boolean =
        enabled && !isPaused(elapsed) && appId !in disabledApps
}

object Pause {
    /** The pause lengths offered, in minutes. */
    val OPTIONS = listOf(10, 15, 20)

    fun lengthMs(minutes: Int): Long {
        require(minutes in OPTIONS) { "Unsupported pause length $minutes" }
        return minutes * 60_000L
    }
}

/**
 * Wrong-PIN throttle. After 5 misses the PIN is locked for 30 s, doubling with each further lock
 * up to 15 min. State is persisted by the caller so closing the dialog or the app does not reset it.
 * Times are on the boot clock.
 */
data class PinLockout(val fails: Int = 0, val locks: Int = 0, val lockedUntil: Long = 0L) {
    fun isLocked(elapsed: Long) = elapsed < lockedUntil && lockedUntil - elapsed <= MAX_LOCK_MS

    fun waitMs(elapsed: Long) = if (isLocked(elapsed)) lockedUntil - elapsed else 0L

    fun onFail(elapsed: Long): PinLockout {
        val f = fails + 1
        if (f < MAX_TRIES) return copy(fails = f)
        val lock = (BASE_LOCK_MS shl locks.coerceAtMost(5)).coerceAtMost(MAX_LOCK_MS)
        return PinLockout(fails = 0, locks = locks + 1, lockedUntil = elapsed + lock)
    }

    fun onSuccess() = PinLockout()

    companion object {
        const val MAX_TRIES = 5
        const val BASE_LOCK_MS = 30_000L
        const val MAX_LOCK_MS = 15 * 60_000L
    }
}

enum class BlockAction { BACK, HOME }

/**
 * Turns "shorts seen" into an action. Back is gentle, but some apps bounce straight back into the feed,
 * so a third hit inside [windowMs] escalates to Home. Repeats closer than [minGapMs] are ignored so one
 * screen change does not fire several Backs.
 */
class Escalator(private val windowMs: Long = 4_000, private val threshold: Int = 3, private val minGapMs: Long = 700) {
    private val hits = ArrayDeque<Long>()
    private var last = Long.MIN_VALUE / 2

    /** Returns the action to take now, or null if it is too soon after the previous one. */
    fun next(now: Long, leaveApp: Boolean): BlockAction? {
        if (now - last < minGapMs) return null
        last = now
        while (hits.isNotEmpty() && now - hits.first() > windowMs) hits.removeFirst()
        hits.addLast(now)
        return if (leaveApp || hits.size >= threshold) {
            hits.clear()
            BlockAction.HOME
        } else BlockAction.BACK
    }
}
