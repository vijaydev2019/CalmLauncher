package com.calm.launcher.data.notifications

import android.app.KeyguardManager
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.StatusBarNotification
import com.calm.launcher.domain.model.NotificationAction
import com.calm.launcher.domain.model.NotificationItem
import com.calm.launcher.domain.repository.NotificationsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: NotificationStore,
) : NotificationsRepository {

    private val keyguard = context.getSystemService(KeyguardManager::class.java)

    override val items: Flow<List<NotificationItem>> =
        store.active.map { map -> map.values.mapNotNull { toItem(it) } }.flowOn(Dispatchers.Default)

    private fun toItem(sbn: StatusBarNotification): NotificationItem? {
        val n = sbn.notification ?: return null
        if (sbn.packageName == context.packageName) return null
        if (sbn.isOngoing) return null // media players, foreground services, call timers
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        // Respect Android's visibility setting: private/secret content is hidden while the device is locked.
        val locked = keyguard?.isKeyguardLocked == true
        val hidden = locked && n.visibility != Notification.VISIBILITY_PUBLIC

        val extras = n.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        if (!hidden && title.isBlank() && text.isBlank()) return null

        val actions = if (hidden) emptyList() else n.actions.orEmpty().mapIndexedNotNull { i, a ->
            val label = a.title?.toString().orEmpty()
            if (label.isBlank() || a.actionIntent == null) null
            else NotificationAction(i, label, isReply = a.remoteInputs?.any { it.allowFreeFormInput } == true)
        }
        return NotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            title = if (hidden) "" else title,
            text = if (hidden) "" else text,
            time = sbn.postTime,
            clearable = sbn.isClearable,
            contentHidden = hidden,
            actions = actions,
        )
    }

    override fun open(key: String): Boolean {
        val n = store.active.value[key]?.notification ?: return false
        val ok = send(n.contentIntent)
        if (ok && (n.flags and Notification.FLAG_AUTO_CANCEL) != 0) store.service?.cancelNotification(key)
        return ok
    }

    override fun dismiss(key: String) {
        val sbn = store.active.value[key] ?: return
        if (sbn.isClearable) store.service?.cancelNotification(key)
    }

    override fun dismissApp(packageName: String) {
        store.active.value.values
            .filter { it.packageName == packageName && it.isClearable }
            .forEach { store.service?.cancelNotification(it.key) }
    }

    override fun runAction(key: String, actionIndex: Int): Boolean =
        send(store.active.value[key]?.notification?.actions?.getOrNull(actionIndex)?.actionIntent)

    override fun reply(key: String, actionIndex: Int, text: String): Boolean {
        val action = store.active.value[key]?.notification?.actions?.getOrNull(actionIndex) ?: return false
        val inputs = action.remoteInputs ?: return false
        val target = inputs.firstOrNull { it.allowFreeFormInput } ?: return false
        val fill = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        val results = Bundle().apply { putCharSequence(target.resultKey, text) }
        RemoteInput.addResultsToIntent(inputs, fill, results)
        return try {
            action.actionIntent.send(context, 0, fill)
            true
        } catch (e: PendingIntent.CanceledException) {
            false
        }
    }

    private fun send(pi: PendingIntent?): Boolean = try {
        pi?.send()
        pi != null
    } catch (e: PendingIntent.CanceledException) {
        false
    }
}
