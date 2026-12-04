package com.calm.launcher.domain.repository

import com.calm.launcher.domain.model.*
import kotlinx.coroutines.flow.Flow

interface AppsRepository {
    /** Emits the launchable apps now and again whenever packages are installed, updated or removed. */
    val apps: Flow<List<AppInfo>>
    fun launch(app: AppInfo): Boolean
    suspend fun shortcuts(packageName: String): List<AppShortcut>
    fun startShortcut(shortcut: AppShortcut): Boolean
    fun openAppInfo(app: AppInfo): Boolean
    fun uninstall(packageName: String): Boolean
    /** Packages of the user's default dialer, messaging, camera and browser apps (for first-run pins). */
    fun defaultAppPackages(): List<String>
}

interface UserDataRepository {
    val pinned: Flow<List<String>>
    val overrides: Flow<Map<String, AppOverride>>
    /** Non-deleted categories in user order. */
    val categories: Flow<List<CategoryDef>>
    val launchStats: Flow<List<LaunchStat>>
    val searchHistory: Flow<List<String>>

    suspend fun pin(packageName: String)
    suspend fun unpin(packageName: String)
    suspend fun movePinned(packageName: String, delta: Int)
    suspend fun replacePinned(packageNames: List<String>)

    suspend fun setHidden(packageName: String, hidden: Boolean)
    suspend fun setCategories(packageName: String, categoryIds: Set<String>?)
    suspend fun replaceOverrides(overrides: List<AppOverride>)

    suspend fun createCategory(name: String, icon: String, color: Int?)
    suspend fun updateCategory(id: String, name: String, icon: String, color: Int?)
    suspend fun deleteCategory(id: String)
    suspend fun reorderCategories(ids: List<String>)
    /** Resets categories to the built-in set and clears every manual app->category assignment. */
    suspend fun resetCategories()
    suspend fun replaceCategories(categories: List<CategoryDef>)

    suspend fun recordLaunch(packageName: String)

    suspend fun addSearch(text: String)
    suspend fun deleteSearch(text: String)
    suspend fun clearSearchHistory()
}

interface SettingsRepository {
    val settings: Flow<LauncherSettings>
    suspend fun update(transform: (LauncherSettings) -> LauncherSettings)
    /** Raw key/value dump used by backup. */
    suspend fun exportRaw(): Map<String, Any>
    suspend fun importRaw(values: Map<String, Any>)
}

interface NotificationsRepository {
    /** Current notifications from the system listener; empty when access is not granted. */
    val items: Flow<List<NotificationItem>>
    fun open(key: String): Boolean
    fun dismiss(key: String)
    fun dismissApp(packageName: String)
    fun runAction(key: String, actionIndex: Int): Boolean
    fun reply(key: String, actionIndex: Int, text: String): Boolean
}

interface ContactsRepository {
    fun hasPermission(): Boolean
    suspend fun search(query: String, limit: Int): List<ContactResult>
    fun open(contact: ContactResult): Boolean
}
