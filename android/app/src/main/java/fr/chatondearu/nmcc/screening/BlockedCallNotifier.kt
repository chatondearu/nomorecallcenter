package fr.chatondearu.nmcc.screening

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import fr.chatondearu.nmcc.MainActivity
import fr.chatondearu.nmcc.R
import fr.chatondearu.nmcc.ui.theme.NmccBrand

private const val CHANNEL_ID = "blocked_calls_silent"

// The first channel made a sound. An app cannot lower the importance of an existing
// channel, so the silent one has a new id and the old one is deleted (AND-17).
private const val LEGACY_CHANNEL_ID = "blocked_calls"

/** One local notification after a silent reject. No-op when the pref is off (caller decides). */
fun postBlockedCallNotification(context: Context, number: String, pattern: String?, eventKey: String) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    if (Build.VERSION.SDK_INT >= 33) {
        val granted = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return
    }
    if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        // A user who turned the old channel off keeps it off.
        val muted = nm.getNotificationChannel(LEGACY_CHANNEL_ID)?.importance ==
            NotificationManager.IMPORTANCE_NONE
        val importance =
            if (muted) NotificationManager.IMPORTANCE_NONE else NotificationManager.IMPORTANCE_LOW
        nm.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Appels bloqués", importance))
    }
    val detail = if (pattern.isNullOrBlank()) number else "$number · $pattern"
    // Tapping opens this call in the journal (AND-17).
    val open = PendingIntent.getActivity(
        context,
        number.hashCode(),
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_EVENT_KEY, eventKey)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = Notification.Builder(context, CHANNEL_ID)
        .setContentIntent(open)
        .setSmallIcon(R.drawable.ic_stat_nmcc)
        .setColor(NmccBrand.pine.toArgb())
        .setContentTitle("Appel bloqué")
        .setContentText(detail)
        .setAutoCancel(true)
        .build()
    nm.notify(number.hashCode(), notification)
}
