package com.calm.launcher.domain.usecase

import com.calm.launcher.core.common.ApplicationScope
import com.calm.launcher.domain.model.AppInfo
import com.calm.launcher.domain.model.AppShortcut
import com.calm.launcher.domain.repository.AppsRepository
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Everything a user can do to an app or category. Fire-and-forget on the app scope. */
@Singleton
class AppActions @Inject constructor(
    private val apps: AppsRepository,
    private val userData: UserDataRepository,
    private val settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    fun launch(app: AppInfo): Boolean {
        val ok = apps.launch(app)
        if (ok) scope.launch { userData.recordLaunch(app.packageName) }
        return ok
    }

    fun pin(packageName: String) { scope.launch { userData.pin(packageName) } }
    fun unpin(packageName: String) { scope.launch { userData.unpin(packageName) } }
    fun movePinned(packageName: String, delta: Int) { scope.launch { userData.movePinned(packageName, delta) } }
    fun reorderPinned(packageNames: List<String>) { scope.launch { userData.replacePinned(packageNames) } }
    fun hide(packageName: String) { scope.launch { userData.setHidden(packageName, true) } }
    fun unhide(packageName: String) { scope.launch { userData.setHidden(packageName, false) } }

    fun setCategories(packageName: String, categoryIds: Set<String>?) { scope.launch { userData.setCategories(packageName, categoryIds) } }
    fun createCategory(name: String, icon: String, color: Int?) { scope.launch { userData.createCategory(name, icon, color) } }
    fun updateCategory(id: String, name: String, icon: String, color: Int?) { scope.launch { userData.updateCategory(id, name, icon, color) } }
    fun deleteCategory(id: String) { scope.launch { userData.deleteCategory(id) } }
    fun reorderCategories(ids: List<String>) { scope.launch { userData.reorderCategories(ids) } }
    fun resetCategories() { scope.launch { userData.resetCategories() } }

    fun toggleNotificationsMuted(packageName: String) {
        scope.launch {
            settings.update { s ->
                s.copy(notifMuted = if (packageName in s.notifMuted) s.notifMuted - packageName else s.notifMuted + packageName)
            }
        }
    }

    suspend fun shortcuts(packageName: String): List<AppShortcut> = apps.shortcuts(packageName)
    fun startShortcut(shortcut: AppShortcut): Boolean = apps.startShortcut(shortcut)
    fun openAppInfo(app: AppInfo): Boolean = apps.openAppInfo(app)
    fun uninstall(packageName: String): Boolean = apps.uninstall(packageName)
}
