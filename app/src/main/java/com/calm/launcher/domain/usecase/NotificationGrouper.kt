package com.calm.launcher.domain.usecase

import com.calm.launcher.domain.model.AppNotifications
import com.calm.launcher.domain.model.NotificationItem

object NotificationGrouper {
    /** Groups by app, newest first, dropping muted apps. */
    fun group(items: List<NotificationItem>, muted: Set<String>): List<AppNotifications> =
        items.filter { it.packageName !in muted }
            .groupBy { it.packageName }
            .map { (pkg, list) -> AppNotifications(pkg, list.sortedByDescending { it.time }) }
            .sortedByDescending { it.items.first().time }
}
