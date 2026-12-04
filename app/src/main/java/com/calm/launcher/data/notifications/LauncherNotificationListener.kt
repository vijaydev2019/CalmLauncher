package com.calm.launcher.data.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Bound by the system only after the user grants notification access. Revocation unbinds it and clears the store. */
@AndroidEntryPoint
class LauncherNotificationListener : NotificationListenerService() {
    @Inject lateinit var store: NotificationStore

    override fun onListenerConnected() {
        store.service = this
        store.replaceAll(try { activeNotifications } catch (e: SecurityException) { null })
    }

    override fun onListenerDisconnected() {
        store.service = null
        store.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) { store.post(sbn) }

    override fun onNotificationRemoved(sbn: StatusBarNotification) { store.remove(sbn.key) }
}
