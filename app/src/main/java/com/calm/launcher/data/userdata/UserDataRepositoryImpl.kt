package com.calm.launcher.data.userdata

import com.calm.launcher.data.db.*
import com.calm.launcher.domain.model.AppCategory
import com.calm.launcher.domain.model.AppOverride
import com.calm.launcher.domain.model.CategoryDef
import com.calm.launcher.domain.model.LaunchStat
import com.calm.launcher.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.util.Collections
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserDataRepositoryImpl @Inject constructor(
    private val pinnedDao: PinnedDao,
    private val overrideDao: OverrideDao,
    private val categoryDao: CategoryDao,
    private val appCategoryDao: AppCategoryDao,
    private val statDao: LaunchStatDao,
    private val historyDao: SearchHistoryDao,
) : UserDataRepository {

    override val pinned: Flow<List<String>> = pinnedDao.observe().map { l -> l.map { it.packageName } }

    override val overrides: Flow<Map<String, AppOverride>> =
        combine(overrideDao.observe(), appCategoryDao.observe()) { hiddenRows, catRows ->
            val hidden = hiddenRows.filter { it.hidden }.map { it.packageName }.toSet()
            val cats = catRows.groupBy { it.packageName }
                .mapValues { (_, rows) -> rows.map { it.categoryId }.filter { it.isNotEmpty() }.toSet() }
            (hidden + cats.keys).associateWith { AppOverride(it, cats[it], it in hidden) }
        }

    override val categories: Flow<List<CategoryDef>> = categoryDao.observe()
        .onStart { if (categoryDao.count() == 0) categoryDao.upsertAll(defaultCategories()) }
        .map { rows -> rows.filter { !it.deleted }.map { it.toDef() } }

    override val launchStats: Flow<List<LaunchStat>> = statDao.observe().map { list ->
        list.map { LaunchStat(it.packageName, it.launchCount, it.lastLaunch) }
    }

    override val searchHistory: Flow<List<String>> = historyDao.observeRecent(HISTORY_LIMIT).map { l -> l.map { it.text } }

    override suspend fun pin(packageName: String) = pinnedDao.pin(packageName)

    override suspend fun unpin(packageName: String) = pinnedDao.delete(packageName)

    override suspend fun movePinned(packageName: String, delta: Int) {
        val list = pinnedDao.getAll().map { it.packageName }.toMutableList()
        val from = list.indexOf(packageName)
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        Collections.swap(list, from, to)
        pinnedDao.replaceAll(list.mapIndexed { index, pkg -> PinnedEntity(pkg, index) })
    }

    override suspend fun replacePinned(packageNames: List<String>) {
        pinnedDao.replaceAll(packageNames.distinct().mapIndexed { index, pkg -> PinnedEntity(pkg, index) })
    }

    override suspend fun setHidden(packageName: String, hidden: Boolean) {
        if (hidden) overrideDao.upsert(OverrideEntity(packageName, true)) else overrideDao.delete(packageName)
    }

    override suspend fun setCategories(packageName: String, categoryIds: Set<String>?) =
        appCategoryDao.setForApp(packageName, categoryIds)

    override suspend fun replaceOverrides(overrides: List<AppOverride>) {
        overrideDao.replaceAll(overrides.filter { it.hidden }.map { OverrideEntity(it.packageName, true) })
        appCategoryDao.replaceAll(
            overrides.mapNotNull { o -> o.categoryIds?.let { ids -> o.packageName to ids } }.flatMap { (pkg, ids) ->
                if (ids.isEmpty()) listOf(AppCategoryEntity(pkg, "")) else ids.map { AppCategoryEntity(pkg, it) }
            }
        )
    }

    override suspend fun createCategory(name: String, icon: String, color: Int?) {
        val id = "custom_" + UUID.randomUUID().toString().take(8)
        categoryDao.upsert(CategoryEntity(id, name.trim(), icon, color, categoryDao.maxPosition() + 1, builtIn = false, deleted = false))
    }

    override suspend fun updateCategory(id: String, name: String, icon: String, color: Int?) {
        val current = categoryDao.get(id) ?: return
        categoryDao.upsert(current.copy(name = name.trim(), icon = icon, color = color))
    }

    override suspend fun deleteCategory(id: String) {
        val current = categoryDao.get(id) ?: return
        if (current.builtIn) categoryDao.upsert(current.copy(deleted = true)) else categoryDao.delete(id)
        appCategoryDao.deleteForCategory(id)
    }

    override suspend fun reorderCategories(ids: List<String>) = categoryDao.reorder(ids)

    override suspend fun resetCategories() {
        categoryDao.resetTo(defaultCategories())
        appCategoryDao.deleteAll()
    }

    override suspend fun replaceCategories(categories: List<CategoryDef>) {
        val byId = categories.associateBy { it.id }
        val rows = defaultCategories().map { d ->
            byId[d.id]?.let { d.copy(name = it.name, icon = it.icon, color = it.color, position = it.position) } ?: d.copy(deleted = true)
        } + categories.filter { !it.builtIn }.map { CategoryEntity(it.id, it.name, it.icon, it.color, it.position, false, false) }
        categoryDao.deleteCustom()
        categoryDao.upsertAll(rows)
    }

    override suspend fun recordLaunch(packageName: String) = statDao.record(packageName, System.currentTimeMillis())

    override suspend fun addSearch(text: String) = historyDao.add(text.trim(), System.currentTimeMillis(), HISTORY_LIMIT)

    override suspend fun deleteSearch(text: String) = historyDao.delete(text)

    override suspend fun clearSearchHistory() = historyDao.clear()

    private fun CategoryEntity.toDef() = CategoryDef(id, name, icon, color, position, builtIn)

    private fun defaultCategories(): List<CategoryEntity> = AppCategory.entries.mapIndexed { i, c ->
        CategoryEntity(c.name, c.label, c.icon, null, i, builtIn = true, deleted = false)
    }

    private companion object {
        const val HISTORY_LIMIT = 20
    }
}
