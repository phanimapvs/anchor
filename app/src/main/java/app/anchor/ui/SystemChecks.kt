package app.anchor.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import app.anchor.service.AnchorAccessibilityService

data class SetupStatus(val accessibility: Boolean, val running: Boolean, val battery: Boolean, val notifications: Boolean) {
    val ready get() = accessibility && running
}

object SystemChecks {
    fun status(ctx: Context) = SetupStatus(
        accessibility = accessibilityEnabled(ctx),
        running = AnchorAccessibilityService.running,
        battery = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName),
        notifications = NotificationManagerCompat.from(ctx).areNotificationsEnabled(),
    )

    private fun accessibilityEnabled(ctx: Context): Boolean {
        val me = ComponentName(ctx, AnchorAccessibilityService::class.java)
        val list = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun accessibilitySettings() = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    fun appInfo(ctx: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    /** Opens App info, where Battery › Unrestricted lives. Avoids the Play-restricted direct-request permission. */
    fun batterySettings(ctx: Context) = appInfo(ctx)

    const val PRIVACY_URL = "https://github.com/phanimapvs/anchor/blob/main/PRIVACY.md"

    fun privacyPolicy() = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))

    fun notificationSettings(ctx: Context) =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
}
