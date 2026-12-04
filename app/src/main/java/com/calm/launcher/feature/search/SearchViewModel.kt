package com.calm.launcher.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.ContactResult
import com.calm.launcher.domain.repository.ContactsRepository
import com.calm.launcher.domain.model.LauncherSettings
import com.calm.launcher.domain.model.SettingsShortcut
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import com.calm.launcher.domain.usecase.AppActions
import com.calm.launcher.domain.usecase.ObserveCatalogUseCase
import com.calm.launcher.domain.usecase.SearchIndex
import com.calm.launcher.domain.usecase.SettingsShortcuts
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val apps: List<AppEntry> = emptyList(),
    val settingsResults: List<SettingsShortcut> = emptyList(),
    val contacts: List<ContactResult> = emptyList(),
    val showWeb: Boolean = false,
    val history: List<String> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    catalog: ObserveCatalogUseCase,
    private val userData: UserDataRepository,
    settingsRepo: SettingsRepository,
    val actions: AppActions,
    val contactsRepo: ContactsRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")

    private val appIndex = catalog.catalog.map { c ->
        SearchIndex(c.visible, { it.app.label }, { it.packageName })
    }.flowOn(Dispatchers.Default)

    private val settingsIndex = SearchIndex(SettingsShortcuts.all, { it.title }, { it.keywords }, extraIsKeywords = true)

    val uiState: StateFlow<SearchUiState> = combine(
        query, appIndex, userData.launchStats, userData.searchHistory, settingsRepo.settings,
    ) { q, index, stats, history, s ->
        val counts = stats.associate { it.packageName to it.count }
        if (q.isBlank()) {
            SearchUiState(
                query = q,
                history = if (s.saveSearchHistory) history else emptyList(),
                settings = s,
            )
        } else {
            SearchUiState(
                query = q,
                apps = index.search(q, 12, boost = { counts[it.packageName] ?: 0 }),
                settingsResults = if (s.searchSettings) settingsIndex.search(q, 4) else emptyList(),
                contacts = if (s.searchContacts && q.trim().length >= 2) contactsRepo.search(q, 4) else emptyList(),
                showWeb = s.searchWeb,
                history = emptyList(),
                settings = s,
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onQueryChange(value: String) { query.value = value }

    /** Remember the query only when the user actually acted on a result. */
    fun remember(q: String) {
        val s = uiState.value
        if (s.settings.saveSearchHistory && q.trim().length >= 2) viewModelScope.launch { userData.addSearch(q) }
    }

    fun deleteHistory(text: String) { viewModelScope.launch { userData.deleteSearch(text) } }
    fun clearHistory() { viewModelScope.launch { userData.clearSearchHistory() } }
}
