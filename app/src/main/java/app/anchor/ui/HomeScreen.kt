package app.anchor.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.anchor.anchor
import app.anchor.policy.Pause
import app.anchor.service.PauseNotifier
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val app = ctx.anchor
    val state by app.settings.state.collectAsState()
    val hasPin by app.settings.hasPin.collectAsState()

    var setup by remember { mutableStateOf(SystemChecks.status(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { setup = SystemChecks.status(ctx) }

    // Boot clock: matches how pauses are timed, and is immune to clock changes.
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val paused = state.isPaused(now)
    LaunchedEffect(state.pauseEndElapsed) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            if (!state.isPaused(now) && setup.ready) break
            if (!setup.ready) setup = SystemChecks.status(ctx)
            delay(1_000)
        }
    }

    // Anything that loosens blocking goes through the PIN, if one is set.
    var pinGate by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    fun guarded(reason: String, action: () -> Unit) { if (hasPin) pinGate = reason to action else action() }
    var creatingPin by remember { mutableStateOf(false) }
    var showDisclosure by remember { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        setup = SystemChecks.status(ctx)
    }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val weekStart = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
    val blockedToday by remember(todayStart) { app.db.blocks().totalSince(todayStart) }.collectAsState(0)
    val perApp by remember(todayStart) { app.db.blocks().perAppSince(todayStart) }.collectAsState(emptyList())
    val perDay by remember(weekStart) { app.db.blocks().perDaySince(weekStart) }.collectAsState(emptyList())

    Column(
        Modifier.fillMaxSize().background(Palette.bg).systemBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Anchor, null, tint = Palette.mint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text("ANCHOR", fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 3.sp, color = Palette.text)
        }

        StatusHero(
            ready = setup.ready,
            enabled = state.enabled,
            paused = paused,
            remainingMs = state.pauseRemainingMs(now),
            pausedUntil = state.pausedUntil,
            pauseLeft = state.pauseLeftFraction(now),
        )

        if (!setup.ready || !setup.battery || !setup.notifications) {
            SetupCard(
                setup = setup,
                onAccessibility = {
                    if (app.settings.accessibilityConsent) ctx.startActivity(SystemChecks.accessibilitySettings())
                    else showDisclosure = true
                },
                onRestricted = { ctx.startActivity(SystemChecks.appInfo(ctx)) },
                onBattery = { ctx.startActivity(SystemChecks.batterySettings(ctx)) },
                onNotifications = {
                    if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else ctx.startActivity(SystemChecks.notificationSettings(ctx))
                },
            )
        }

        if (state.enabled) {
            PauseCard(
                paused = paused,
                remainingMs = state.pauseRemainingMs(now),
                pauseLeft = state.pauseLeftFraction(now),
                onPause = { minutes ->
                    guarded("Unlock to pause blocking for $minutes minutes.") {
                        val until = app.settings.pause(minutes)
                        PauseNotifier.show(ctx, until)
                    }
                },
                onResume = { app.settings.resume(); PauseNotifier.clear(ctx) },
            )
        }

        StatsCard(blockedToday, perApp.map { app.rules.nameOf(it.appId) to it.count }, weekStart, perDay.associate { it.day to it.count }, today)

        Card {
            SectionTitle("Blocked apps")
            Spacer(Modifier.height(4.dp))
            app.rules.allIds.forEach { id ->
                val on = id !in state.disabledApps
                ToggleRow(app.rules.nameOf(id), on) { want ->
                    if (want) app.settings.setAppEnabled(id, true)
                    else guarded("Unlock to stop blocking ${app.rules.nameOf(id)}.") { app.settings.setAppEnabled(id, false) }
                }
            }
        }

        Card {
            SectionTitle("Protection")
            ToggleRow("Blocking", state.enabled) { want ->
                if (want) app.settings.setEnabled(true)
                else guarded("Unlock to turn ANCHOR off.") { app.settings.setEnabled(false); PauseNotifier.clear(ctx) }
            }
            Spacer(Modifier.height(8.dp))
            if (hasPin) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("Change PIN", Icons.Rounded.Lock) { guarded("Unlock to change the PIN.") { creatingPin = true } }
                    Pill("Remove PIN", Icons.Rounded.LockOpen) { guarded("Unlock to remove the PIN.") { app.settings.clearPin() } }
                }
            } else {
                Text("Set a PIN so pausing or switching blocking off takes a moment's thought.", color = Palette.muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Pill("Set PIN", Icons.Rounded.Lock) { creatingPin = true }
            }
        }

        Text(
            "ANCHOR has no internet access. It only looks at the screen inside the apps listed above and your browsers.",
            color = Palette.muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "Privacy policy",
            color = Palette.mint, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable {
                runCatching { ctx.startActivity(SystemChecks.privacyPolicy()) }
            }.padding(vertical = 6.dp),
        )
    }

    pinGate?.let { (reason, action) ->
        VerifyPinDialog(reason, app.settings::checkPin, onDismiss = { pinGate = null }) { pinGate = null; action() }
    }
    if (showDisclosure) AccessibilityDisclosure(
        onDecline = { showDisclosure = false },
        onAgree = {
            app.settings.giveAccessibilityConsent()
            showDisclosure = false
            ctx.startActivity(SystemChecks.accessibilitySettings())
        },
    )
    if (creatingPin) CreatePinDialog(onDismiss = { creatingPin = false }) { app.settings.setPin(it); creatingPin = false }
}

@Composable
private fun StatusHero(ready: Boolean, enabled: Boolean, paused: Boolean, remainingMs: Long, pausedUntil: Long, pauseLeft: Float) {
    val (title, subtitle, color) = when {
        !ready -> Triple("Finish setup", "Blocking starts once ANCHOR's accessibility service is on.", Palette.amber)
        !enabled -> Triple("Blocking is off", "Shorts and Reels are allowed.", Palette.red)
        paused -> Triple(
            "Paused ${formatRemaining(remainingMs)}",
            "Back on at ${DateTimeFormatter.ofPattern("h:mm a").format(Instant.ofEpochMilli(pausedUntil).atZone(ZoneId.systemDefault()))}",
            Palette.amber,
        )
        else -> Triple("Blocking all", "Shorts, Reels and Spotlight are kept away.", Palette.mint)
    }
    // While paused the ring drains smoothly over the chosen break and the icon breathes.
    val target = when {
        paused -> pauseLeft
        ready && enabled -> 1f
        else -> 0.15f
    }
    val fraction by animateFloatAsState(target, tween(if (paused) 1_000 else 600, easing = LinearEasing), label = "ring")
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        1f, if (paused) 1.12f else 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse",
    )
    Card(padding = 22.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 9.dp.toPx()
                    val inset = w / 2
                    val arcSize = Size(size.width - w, size.height - w)
                    drawArc(Palette.line, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
                    drawArc(
                        Brush.sweepGradient(listOf(color.copy(alpha = 0.55f), color, color.copy(alpha = 0.55f))),
                        -90f, 360f * fraction, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round),
                    )
                }
                Icon(
                    if (paused) Icons.Rounded.PauseCircle else Icons.Rounded.Shield, null, tint = color,
                    modifier = Modifier.size(40.dp).scale(pulse),
                )
            }
            Spacer(Modifier.width(18.dp))
            Column {
                Text(title, color = Palette.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Palette.muted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SetupCard(
    setup: SetupStatus,
    onAccessibility: () -> Unit,
    onRestricted: () -> Unit,
    onBattery: () -> Unit,
    onNotifications: () -> Unit,
) {
    Card {
        SectionTitle("Setup")
        Step(
            done = setup.accessibility,
            title = "Turn on ANCHOR in Accessibility",
            detail = if (setup.accessibility && !setup.running) "It's on but not running. Switch it off and on again."
            else "Settings › Accessibility › Installed apps › ANCHOR.",
            onClick = onAccessibility,
        )
        if (!setup.accessibility && Build.VERSION.SDK_INT >= 33) {
            Step(
                done = false,
                title = "Greyed out? Allow restricted settings",
                detail = "App info › ⋮ menu (top right) › Allow restricted settings, then try the step above again.",
                onClick = onRestricted,
            )
        }
        Step(setup.battery, "Let it run in the background", "App info › Battery › Unrestricted. Stops the phone from closing ANCHOR.", onBattery)
        Step(setup.notifications, "Allow notifications", "Shows the countdown while blocking is paused.", onNotifications)
    }
}

@Composable
private fun Step(done: Boolean, title: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = !done, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null,
            tint = if (done) Palette.mint else Palette.amber, modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = if (done) Palette.muted else Palette.text, fontWeight = FontWeight.Medium)
            if (!done) Text(detail, color = Palette.muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun PauseCard(paused: Boolean, remainingMs: Long, pauseLeft: Float, onPause: (Int) -> Unit, onResume: () -> Unit) {
    Card {
        SectionTitle(if (paused) "On a break" else "Need a break?")
        Spacer(Modifier.height(10.dp))
        if (paused) {
            val bar by animateFloatAsState(pauseLeft, tween(1_000, easing = LinearEasing), label = "bar")
            Text(
                formatRemaining(remainingMs), color = Palette.amber, fontSize = 56.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            )
            Text("left before blocking comes back", color = Palette.muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Palette.line)) {
                Box(Modifier.fillMaxWidth(bar).fillMaxHeight().clip(CircleShape).background(Palette.amber))
            }
            Spacer(Modifier.height(16.dp))
            Pill("Resume blocking now", Icons.Rounded.PlayCircle, Modifier.fillMaxWidth(), filled = true, onClick = onResume)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pause.OPTIONS.forEach { m ->
                    Box(Modifier.weight(1f)) { Pill("$m min", Icons.Rounded.PauseCircle, Modifier.fillMaxWidth()) { onPause(m) } }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Blocking comes back on by itself.", color = Palette.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatsCard(today: Int, perApp: List<Pair<String, Int>>, weekStart: Long, perDay: Map<Int, Int>, todayDate: LocalDate) {
    Card {
        SectionTitle("Kept out today")
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$today", color = Palette.text, fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text(if (today == 1) "time" else "times", color = Palette.muted, modifier = Modifier.padding(bottom = 10.dp))
        }
        if (perApp.isNotEmpty()) {
            Text(perApp.joinToString("  ·  ") { "${it.first} ${it.second}" }, color = Palette.muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(14.dp))
        val max = (perDay.values.maxOrNull() ?: 0).coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            (0..6).forEach { d ->
                val count = perDay[d] ?: 0
                val date = todayDate.minusDays((6 - d).toLong())
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(
                        Modifier.fillMaxWidth().weight(1f, fill = false)
                            .height((6 + 54f * count / max).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (d == 6) Palette.mint else Palette.mintDim),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), color = Palette.muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Palette.text, modifier = Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.mint, checkedThumbColor = Palette.bg),
        )
    }
}

@Composable
private fun Pill(label: String, icon: ImageVector, modifier: Modifier = Modifier, filled: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier.clip(CircleShape)
            .background(if (filled) Palette.mint else Palette.cardHigh)
            .border(1.dp, if (filled) Color.Transparent else Palette.line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (filled) Palette.bg else Palette.mint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = if (filled) Palette.bg else Palette.text, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text.uppercase(), color = Palette.muted, fontSize = 12.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Card(padding: androidx.compose.ui.unit.Dp = 18.dp, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.card)
            .border(1.dp, Palette.line, RoundedCornerShape(24.dp)).padding(padding),
    ) { content() }
}

private fun formatRemaining(ms: Long): String {
    val s = (ms + 999) / 1000
    return "%d:%02d".format(s / 60, s % 60)
}
