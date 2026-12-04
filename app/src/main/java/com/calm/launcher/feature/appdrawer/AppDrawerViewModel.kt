package com.calm.launcher.feature.appdrawer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.CategoryDef
import com.calm.launcher.domain.model.LauncherSettings
import com.calm.launcher.domain.model.UNCATEGORIZED_ID
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import com.calm.launcher.domain.usecase.AppActions
import com.calm.launcher.domain.usecase.ObserveCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

const val RECENT_ID = "RECENT"

data class DrawerCategory(val def: CategoryDef, val apps: List<AppEntry>)

data class DrawerUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val all: List<AppEntry> = emptyList(),
    val recent: List<AppEntry> = emptyList(),
    val categories: List<DrawerCategory> = emptyList(),
    val pinned: Set<String> = emptySet(),
    val loaded: Boolean = false,
)

private val uncategorized = CategoryDef(UNCATEGORIZED_ID, "Uncategorized", "•", null, Int.MAX_VALUE, builtIn = false)

@HiltViewModel
class AppDrawerViewModel @Inject constructor(
    catalog: ObserveCatalogUseCase,
    userData: UserDataRepository,
    private val settingsRepo: SettingsRepository,
    val actions: AppActions,
) : ViewModel() {

    val uiState: StateFlow<DrawerUiState> = combine(
        catalog.catalog, userData.launchStats, userData.pinned, settingsRepo.settings,
    ) { cat, stats, pinned, s ->
        val byPkg = cat.visible.associateBy { it.packageName }
        val recent = stats.sortedByDescending { it.lastLaunch }.mapNotNull { byPkg[it.packageName] }.take(8)

        // An app appears in every category it belongs to; apps in none go to "Uncategorized".
        val groups = HashMap<String, MutableList<AppEntry>>()
        cat.visible.forEach { e ->
            val ids = e.categoryIds.ifEmpty { setOf(UNCATEGORIZED_ID) }
            ids.forEach { groups.getOrPut(it) { mutableListOf() }.add(e) }
        }
        val categories = (cat.categories + uncategorized).mapNotNull { def ->
            groups[def.id]?.takeIf { it.isNotEmpty() }?.let { DrawerCategory(def, it) }
        }
        DrawerUiState(s, cat.visible, recent, categories, pinned.toSet(), loaded = true)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DrawerUiState())

    fun selectCategory(id: String) {
        viewModelScope.launch { settingsRepo.update { it.copy(lastCategory = id) } }
    }
}
