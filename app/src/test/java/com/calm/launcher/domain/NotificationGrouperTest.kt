package com.calm.launcher.domain

import com.calm.launcher.domain.model.NotificationItem
import com.calm.launcher.domain.usecase.NotificationGrouper
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationGrouperTest {
    private fun n(key: String, pkg: String, time: Long) =
        NotificationItem(key, pkg, "t", "x", time, clearable = true, contentHidden = false, actions = emptyList())

    private val items = listOf(n("1", "a", 10), n("2", "b", 50), n("3", "a", 30), n("4", "c", 20))

    @Test fun groupsByAppNewestAppFirst() {
        val g = NotificationGrouper.group(items, emptySet())
        assertEquals(listOf("b", "a", "c"), g.map { it.packageName })
    }

    @Test fun itemsInsideGroupAreNewestFirst() {
        val a = NotificationGrouper.group(items, emptySet()).first { it.packageName == "a" }
        assertEquals(listOf("3", "1"), a.items.map { it.key })
    }

    @Test fun mutedAppsAreDropped() {
        val g = NotificationGrouper.group(items, setOf("b"))
        assertEquals(listOf("a", "c"), g.map { it.packageName })
    }
}
