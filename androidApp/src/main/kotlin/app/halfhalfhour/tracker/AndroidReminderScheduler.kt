package app.halfhalfhour.tracker

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Instant

/**
 * Inexact alarms (no exact-alarm permission needed) that post one notification each.
 * Two at most are pending: the reminder and its morning follow-up.
 */
class AndroidReminderScheduler(private val context: Context) : ReminderScheduler {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val state = MutableStateFlow(current())
    override val permission: StateFlow<ReminderPermission> = state.asStateFlow()

    /** Set by the activity: launches the POST_NOTIFICATIONS request (Android 13+). */
    var permissionRequester: (() -> Unit)? = null

    private fun current(): ReminderPermission =
        if (context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()) {
            ReminderPermission.GRANTED
        } else {
            ReminderPermission.DENIED
        }

    override fun refreshPermission() {
        state.value = current()
    }

    override fun requestPermission() {
        val requester = permissionRequester
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && requester != null) requester() else openSystemSettings()
    }

    override fun openSystemSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    override fun schedule(at: Instant, followUp: Instant) {
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilliseconds(), pending(REMINDER_CODE))
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, followUp.toEpochMilliseconds(), pending(FOLLOW_UP_CODE))
    }

    override fun cancel() {
        alarms.cancel(pending(REMINDER_CODE))
        alarms.cancel(pending(FOLLOW_UP_CODE))
    }

    private fun pending(code: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        code,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val REMINDER_CODE = 1
        const val FOLLOW_UP_CODE = 2
    }
}

/** Posts the reminder. Tapping it opens the app on Today, scrolled to the current slot. */
class ReminderReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission") // checked with areNotificationsEnabled() first
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Logging reminders", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(ReminderText.TITLE)
            .setContentText(ReminderText.BODY)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL_ID = "log-reminders"
        const val NOTIFICATION_ID = 1
    }
}
