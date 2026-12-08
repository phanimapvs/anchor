package app.anchor

import app.anchor.policy.BlockAction
import app.anchor.policy.BlockState
import app.anchor.policy.Escalator
import app.anchor.policy.Pause
import app.anchor.policy.PinLockout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun paused(start: Long, minutes: Int) =
    BlockState(pauseStartElapsed = start, pauseEndElapsed = start + Pause.lengthMs(minutes))

class PolicyTest {
    @Test fun `default state blocks everything`() {
        assertTrue(BlockState().shouldBlock("youtube", 1_000))
    }

    @Test fun `pause lifts blocking until it ends`() {
        val s = paused(start = 0, minutes = 10)
        assertFalse(s.shouldBlock("youtube", 599_999))
        assertTrue(s.shouldBlock("youtube", 600_000))
    }

    @Test fun `only 10, 15 and 20 minute pauses exist`() {
        assertEquals(listOf(10, 15, 20), Pause.OPTIONS)
        assertFailsWith<IllegalArgumentException> { Pause.lengthMs(60) }
    }

    @Test fun `a reboot ends the pause`() {
        // Boot clock restarts near zero, which is before the stored start.
        val s = paused(start = 5_000_000, minutes = 20)
        assertFalse(s.isPaused(30_000))
        assertTrue(s.shouldBlock("youtube", 30_000))
    }

    @Test fun `wall clock changes cannot stretch a pause`() {
        // Only the boot clock is consulted; wall-clock pausedUntil far in the future changes nothing.
        val s = paused(start = 0, minutes = 10).copy(pausedUntil = Long.MAX_VALUE)
        assertTrue(s.shouldBlock("youtube", 600_000))
    }

    @Test fun `remaining time and fraction drain over the pause`() {
        val s = paused(start = 1_000, minutes = 10)
        assertEquals(600_000, s.pauseRemainingMs(1_000))
        assertEquals(1f, s.pauseLeftFraction(1_000))
        assertEquals(0.5f, s.pauseLeftFraction(301_000))
        assertEquals(0f, s.pauseLeftFraction(601_000))
        assertEquals(0, s.pauseRemainingMs(601_000))
    }

    @Test fun `disabled app or master switch off means no blocking`() {
        assertFalse(BlockState(disabledApps = setOf("youtube")).shouldBlock("youtube", 0))
        assertTrue(BlockState(disabledApps = setOf("youtube")).shouldBlock("instagram", 0))
        assertFalse(BlockState(enabled = false).shouldBlock("instagram", 0))
    }

    @Test fun `escalator backs twice then goes home`() {
        val e = Escalator()
        assertEquals(BlockAction.BACK, e.next(0, false))
        assertNull(e.next(300, false))
        assertEquals(BlockAction.BACK, e.next(1_000, false))
        assertEquals(BlockAction.HOME, e.next(2_000, false))
        assertEquals(BlockAction.BACK, e.next(10_000, false))
    }

    @Test fun `whole-app verdict goes home at once`() {
        assertEquals(BlockAction.HOME, Escalator().next(0, leaveApp = true))
    }
}

class PinLockoutTest {
    private fun failTimes(start: PinLockout, n: Int, at: Long): PinLockout {
        var l = start
        repeat(n) { l = l.onFail(at) }
        return l
    }

    @Test fun `five misses lock for 30 seconds`() {
        val l = failTimes(PinLockout(), 5, at = 1_000)
        assertTrue(l.isLocked(1_000))
        assertEquals(30_000, l.waitMs(1_000))
        assertFalse(l.isLocked(31_000))
    }

    @Test fun `four misses do not lock`() {
        assertFalse(failTimes(PinLockout(), 4, at = 0).isLocked(0))
    }

    @Test fun `each further lock doubles, capped at 15 minutes`() {
        var l = PinLockout()
        var t = 0L
        val waits = mutableListOf<Long>()
        repeat(8) {
            l = failTimes(l, 5, t)
            waits += l.waitMs(t)
            t = l.lockedUntil
        }
        assertEquals(listOf(30_000L, 60_000, 120_000, 240_000, 480_000, 900_000, 900_000, 900_000), waits)
    }

    @Test fun `a lock longer than the cap (stale data after reboot) is ignored`() {
        assertFalse(PinLockout(lockedUntil = 10 * 60 * 60_000L).isLocked(0))
    }

    @Test fun `success resets the count`() {
        val l = failTimes(PinLockout(), 4, 0).onSuccess()
        assertFalse(failTimes(l, 4, 0).isLocked(0))
    }
}
