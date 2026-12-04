package com.calm.launcher.domain

import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.AppInfo
import com.calm.launcher.domain.model.LaunchStat
import com.calm.launcher.domain.usecase.HomeSectionsBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSectionsBuilderTest {
    private fun entry(p: String) = AppEntry(AppInfo(p, "$p.Main", p, -1, false), setOf("OTHER"), false)
    private val visible = listOf("a", "b", "c", "d", "e").associateWith { entry(it) }

    @Test fun pinnedKeepsOrderAndSkipsMissing() {
        val s = HomeSectionsBuilder.build(visible, listOf("c", "gone", "a"), emptyList(), 4, 4)
        assertEquals(listOf("c", "a"), s.pinned.map { it.packageName })
    }

    @Test fun frequentNeedsMinLaunchesAndExcludesPinned() {
        val stats = listOf(LaunchStat("a", 10, 1), LaunchStat("b", 5, 2), LaunchStat("c", 2, 3))
        val s = HomeSectionsBuilder.build(visible, listOf("a"), stats, 4, 0)
        assertEquals(listOf("b"), s.frequent.map { it.packageName })
    }

    @Test fun recentExcludesPinnedAndFrequentAndSortsByTime() {
        val stats = listOf(LaunchStat("a", 1, 10), LaunchStat("b", 9, 20), LaunchStat("c", 1, 30), LaunchStat("d", 1, 40))
        val s = HomeSectionsBuilder.build(visible, listOf("a"), stats, 1, 4)
        assertEquals(listOf("b"), s.frequent.map { it.packageName })
        assertEquals(listOf("d", "c"), s.recent.map { it.packageName })
    }

    @Test fun zeroLimitsDisableSections() {
        val stats = listOf(LaunchStat("b", 9, 20))
        val s = HomeSectionsBuilder.build(visible, emptyList(), stats, 0, 0)
        assertEquals(emptyList<AppEntry>(), s.frequent + s.recent)
    }
}
