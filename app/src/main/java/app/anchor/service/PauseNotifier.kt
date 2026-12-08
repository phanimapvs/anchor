package app.anchor.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.anchor.R
import app.anchor.ui.MainActivity

/** Shows a countdown while blocking is paused; it disappears by itself when blocking resumes. */
object PauseNotifier {
    private const val CHANNEL = "pause"
    private const val ID = 10

    fun show(context: Context, until: Long) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Pause timer", NotificationManager.IMPORTANCE_LOW))
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_anchor)
            .setContentTitle("Blocking paused")
            .setContentText("Shorts and Reels blocking comes back on by itself.")
            .setWhen(until)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .apply { if (Build.VERSION.SDK_INT >= 24) setChronometerCountDown(true) }
            .setTimeoutAfter(until - System.currentTimeMillis())
            .setOngoing(true)
            .setContentIntent(open)
            .build()
        nm.notify(ID, n)
    }

    fun clear(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(ID)
}
