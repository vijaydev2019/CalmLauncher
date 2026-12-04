package com.calm.launcher.domain.usecase

import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.LaunchStat

data class HomeSections(
    val pinned: List<AppEntry> = emptyList(),
    val frequent: List<AppEntry> = emptyList(),
    val recent: List<AppEntry> = emptyList(),
)

/** Pure function so the home screen rules are unit-testable. Never reorders pinned apps. */
object HomeSectionsBuilder {
    fun build(
        visible: Map<String, AppEntry>,
        pinnedOrder: List<String>,
        stats: List<LaunchStat>,
        frequentLimit: Int,
        recentLimit: Int,
        minLaunchesForFrequent: Int = 3,
    ): HomeSections {
        val pinned = pinnedOrder.distinct().mapNotNull { visible[it] }
        val pinnedSet = pinned.map { it.packageName }.toSet()

        val frequent = if (frequentLimit <= 0) emptyList() else stats
            .filter { it.count >= minLaunchesForFrequent && it.packageName !in pinnedSet }
            .sortedWith(compareByDescending<LaunchStat> { it.count }.thenByDescending { it.lastLaunch })
            .mapNotNull { visible[it.packageName] }
            .take(frequentLimit)
        val frequentSet = frequent.map { it.packageName }.toSet()

        val recent = if (recentLimit <= 0) emptyList() else stats
            .filter { it.packageName !in pinnedSet && it.packageName !in frequentSet }
            .sortedByDescending { it.lastLaunch }
            .mapNotNull { visible[it.packageName] }
            .take(recentLimit)

        return HomeSections(pinned, frequent, recent)
    }
}
