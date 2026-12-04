package com.calm.launcher.data.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** Memory-only holder of the system's active notifications. Nothing here is persisted or sent anywhere. */
@Singleton
class NotificationStore @Inject constructor() {
    private val _active = MutableStateFlow<Map<String, StatusBarNotification>>(emptyMap())
    val active: StateFlow<Map<String, StatusBarNotification>> = _active

    @Volatile var service: NotificationListenerService? = null

    fun replaceAll(list: Array<StatusBarNotification>?) { _active.value = list.orEmpty().associateBy { it.key } }
    fun post(sbn: StatusBarNotification) { _active.update { it + (sbn.key to sbn) } }
    fun remove(key: String) { _active.update { it - key } }
    fun clear() { _active.value = emptyMap() }
}
