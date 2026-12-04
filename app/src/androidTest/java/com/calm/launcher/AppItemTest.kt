package com.calm.launcher

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.calm.launcher.core.designsystem.AppItem
import com.calm.launcher.core.designsystem.LauncherTheme
import com.calm.launcher.core.designsystem.LocalIconLoader
import com.calm.launcher.data.apps.IconLoader
import com.calm.launcher.data.apps.IconPacks
import com.calm.launcher.domain.model.*
import com.calm.launcher.domain.repository.AppsRepository
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import com.calm.launcher.domain.usecase.AppActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppItemTest {
    @get:Rule val rule = createComposeRule()

    private val launched = mutableListOf<String>()

    private val fakeApps = object : AppsRepository {
        override val apps: Flow<List<AppInfo>> = emptyFlow()
        override fun launch(app: AppInfo): Boolean { launched += app.packageName; return true }
        override suspend fun shortcuts(packageName: String) = emptyList<AppShortcut>()
        override fun startShortcut(shortcut: AppShortcut) = true
        override fun openAppInfo(app: AppInfo) = true
        override fun uninstall(packageName: String) = true
        override fun defaultAppPackages() = emptyList<String>()
    }

    private val fakeUserData = object : UserDataRepository {
        override val pinned = flowOf(emptyList<String>())
        override val overrides = flowOf(emptyMap<String, AppOverride>())
        override val categories = flowOf(emptyList<CategoryDef>())
        override val launchStats = flowOf(emptyList<LaunchStat>())
        override val searchHistory = flowOf(emptyList<String>())
        override suspend fun pin(packageName: String) {}
        override suspend fun unpin(packageName: String) {}
        override suspend fun movePinned(packageName: String, delta: Int) {}
        override suspend fun replacePinned(packageNames: List<String>) {}
        override suspend fun setHidden(packageName: String, hidden: Boolean) {}
        override suspend fun setCategories(packageName: String, categoryIds: Set<String>?) {}
        override suspend fun replaceOverrides(overrides: List<AppOverride>) {}
        override suspend fun createCategory(name: String, icon: String, color: Int?) {}
        override suspend fun updateCategory(id: String, name: String, icon: String, color: Int?) {}
        override suspend fun deleteCategory(id: String) {}
        override suspend fun reorderCategories(ids: List<String>) {}
        override suspend fun resetCategories() {}
        override suspend fun replaceCategories(categories: List<CategoryDef>) {}
        override suspend fun recordLaunch(packageName: String) {}
        override suspend fun addSearch(text: String) {}
        override suspend fun deleteSearch(text: String) {}
        override suspend fun clearSearchHistory() {}
    }

    private val fakeSettings = object : SettingsRepository {
        override val settings = flowOf(LauncherSettings())
        override suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {}
        override suspend fun exportRaw() = emptyMap<String, Any>()
        override suspend fun importRaw(values: Map<String, Any>) {}
    }

    private val entry = AppEntry(AppInfo("com.example.maps", "Main", "Maps", -1, false), setOf("NAVIGATION"), false)

    private fun setContent() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val actions = AppActions(fakeApps, fakeUserData, fakeSettings, CoroutineScope(SupervisorJob() + Dispatchers.Default))
        rule.setContent {
            CompositionLocalProvider(LocalIconLoader provides IconLoader(ctx, IconPacks(ctx))) {
                LauncherTheme(LauncherSettings()) {
                    AppItem(entry = entry, actions = actions, isPinned = false, iconSize = 40.dp, showLabel = true)
                }
            }
        }
    }

    @Test fun tapLaunchesTheApp() {
        setContent()
        rule.onNodeWithText("Maps").performClick()
        assertEquals(listOf("com.example.maps"), launched)
    }

    @Test fun longPressShowsMenu() {
        setContent()
        rule.onNodeWithText("Maps").performTouchInput { longClick() }
        rule.onNodeWithText("Pin to home").assertExists()
        rule.onNodeWithText("Categories").assertExists()
    }
}
