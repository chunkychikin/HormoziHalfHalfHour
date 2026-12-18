package app.halfhalfhour.tracker

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.time.Clock
import kotlin.time.Instant

/** Local notifications through UNUserNotificationCenter. Two pending requests at most: the reminder and its follow-up. */
class IosReminderScheduler : ReminderScheduler {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val state = MutableStateFlow(ReminderPermission.UNKNOWN)
    override val permission: StateFlow<ReminderPermission> = state.asStateFlow()

    init {
        refreshPermission()
    }

    override fun refreshPermission() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            state.value = when (settings?.authorizationStatus) {
                UNAuthorizationStatusAuthorized, UNAuthorizationStatusProvisional, UNAuthorizationStatusEphemeral -> ReminderPermission.GRANTED
                UNAuthorizationStatusDenied -> ReminderPermission.DENIED
                else -> ReminderPermission.UNKNOWN
            }
        }
    }

    override fun requestPermission() {
        if (state.value == ReminderPermission.DENIED) {
            openSystemSettings()
            return
        }
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ ->
            refreshPermission()
        }
    }

    override fun openSystemSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any?>(), null)
    }

    override fun schedule(at: Instant, followUp: Instant) {
        cancel()
        add(REMINDER_ID, at)
        add(FOLLOW_UP_ID, followUp)
    }

    override fun cancel() {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(REMINDER_ID, FOLLOW_UP_ID))
    }

    private fun add(id: String, at: Instant) {
        val seconds = (at - Clock.System.now()).inWholeSeconds.coerceAtLeast(1).toDouble()
        val content = UNMutableNotificationContent().apply {
            setTitle(ReminderText.TITLE)
            setBody(ReminderText.BODY)
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
        center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(id, content, trigger), withCompletionHandler = null)
    }

    private companion object {
        const val REMINDER_ID = "log-reminder"
        const val FOLLOW_UP_ID = "log-reminder-follow-up"
    }
}
