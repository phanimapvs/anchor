package app.anchor.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import app.anchor.policy.BlockState
import app.anchor.policy.Pause
import app.anchor.policy.PinLockout
import app.anchor.security.Pin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Result of a PIN check. */
sealed interface PinResult {
    data object Ok : PinResult
    data class Wrong(val triesLeft: Int) : PinResult
    data class Locked(val waitMs: Long) : PinResult
}

/** Small settings store. Shared by the UI and the accessibility service (same process). */
class Settings(context: Context) {
    private val sp = context.getSharedPreferences("anchor", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<BlockState> = _state.asStateFlow()

    private val _hasPin = MutableStateFlow(sp.contains(PIN_HASH))
    val hasPin: StateFlow<Boolean> = _hasPin.asStateFlow()

    /** Every write goes through here so the UI and the service see it at once (no reliance on prefs listeners). */
    private fun write(block: SharedPreferences.Editor.() -> Unit) {
        sp.edit().apply(block).commit()
        _state.value = read()
        _hasPin.value = sp.contains(PIN_HASH)
    }

    private fun read() = BlockState(
        enabled = sp.getBoolean(ENABLED, true),
        pausedUntil = sp.getLong(PAUSED_UNTIL, 0L),
        pauseStartElapsed = sp.getLong(PAUSE_START_ELAPSED, 0L),
        pauseEndElapsed = sp.getLong(PAUSE_END_ELAPSED, 0L),
        disabledApps = sp.getStringSet(DISABLED_APPS, emptySet())!!.toSet(),
    )

    /** The person agreed to the Accessibility explainer (Google Play prominent-disclosure rule). */
    val accessibilityConsent: Boolean get() = sp.getBoolean(A11Y_CONSENT, false)

    fun giveAccessibilityConsent() = write { putBoolean(A11Y_CONSENT, true) }

    fun setEnabled(on: Boolean) = write { putBoolean(ENABLED, on) }

    /** Starts a break; returns the wall-clock time it ends (for display). */
    fun pause(minutes: Int): Long {
        val length = Pause.lengthMs(minutes)
        val elapsed = SystemClock.elapsedRealtime()
        val until = System.currentTimeMillis() + length
        write {
            putLong(PAUSED_UNTIL, until)
            putLong(PAUSE_START_ELAPSED, elapsed)
            putLong(PAUSE_END_ELAPSED, elapsed + length)
        }
        return until
    }

    fun resume() = write { putLong(PAUSE_END_ELAPSED, 0L); putLong(PAUSED_UNTIL, 0L) }

    fun setAppEnabled(id: String, on: Boolean) {
        val set = state.value.disabledApps.toMutableSet()
        if (on) set.remove(id) else set.add(id)
        write { putStringSet(DISABLED_APPS, set) }
    }

    fun setPin(pin: String) {
        require(Pin.isValid(pin))
        val salt = Pin.newSalt()
        write { putString(PIN_SALT, salt); putString(PIN_HASH, Pin.hash(pin, salt)) }
    }

    fun clearPin() = write { remove(PIN_SALT); remove(PIN_HASH) }

    private fun lockout() = PinLockout(sp.getInt(PIN_FAILS, 0), sp.getInt(PIN_LOCKS, 0), sp.getLong(PIN_LOCKED_UNTIL, 0L))

    private fun saveLockout(l: PinLockout) =
        write { putInt(PIN_FAILS, l.fails); putInt(PIN_LOCKS, l.locks); putLong(PIN_LOCKED_UNTIL, l.lockedUntil) }

    /** Checks the PIN with a persistent wrong-guess throttle. With no PIN set, always Ok. */
    fun checkPin(pin: String): PinResult {
        val salt = sp.getString(PIN_SALT, null) ?: return PinResult.Ok
        val hash = sp.getString(PIN_HASH, null) ?: return PinResult.Ok
        val now = SystemClock.elapsedRealtime()
        val l = lockout()
        if (l.isLocked(now)) return PinResult.Locked(l.waitMs(now))
        return if (Pin.verify(pin, salt, hash)) {
            saveLockout(l.onSuccess()); PinResult.Ok
        } else {
            val next = l.onFail(now)
            saveLockout(next)
            if (next.isLocked(now)) PinResult.Locked(next.waitMs(now)) else PinResult.Wrong(PinLockout.MAX_TRIES - next.fails)
        }
    }

    private companion object {
        const val ENABLED = "enabled"
        const val A11Y_CONSENT = "a11y_consent"
        const val PAUSED_UNTIL = "paused_until"
        const val PAUSE_START_ELAPSED = "pause_start_elapsed"
        const val PAUSE_END_ELAPSED = "pause_end_elapsed"
        const val DISABLED_APPS = "disabled_apps"
        const val PIN_SALT = "pin_salt"
        const val PIN_HASH = "pin_hash"
        const val PIN_FAILS = "pin_fails"
        const val PIN_LOCKS = "pin_locks"
        const val PIN_LOCKED_UNTIL = "pin_locked_until"
    }
}
