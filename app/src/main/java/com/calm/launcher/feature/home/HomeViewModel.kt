package com.calm.launcher.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calm.launcher.data.widgets.WidgetHostManager
import com.calm.launcher.domain.model.AppNotifications
import com.calm.launcher.domain.model.LauncherSettings
import com.calm.launcher.domain.model.WidgetPlacement
import com.calm.launcher.domain.repository.AppsRepository
import com.calm.launcher.domain.repository.NotificationsRepository
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import com.calm.launcher.domain.usecase.AppActions
import com.calm.launcher.domain.usecase.HomeSections
import com.calm.launcher.domain.usecase.HomeSectionsBuilder
import com.calm.launcher.domain.usecase.NotificationGrouper
import com.calm.launcher.domain.usecase.ObserveCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val sections: HomeSections = HomeSections(),
    val settings: LauncherSettings = LauncherSettings(),
    /** package -> notifications; only populated when previews are enabled. */
    val notifications: Map<String, AppNotifications> = emptyMap(),
    val widgets: List<WidgetPlacement> = emptyList(),
    val loaded: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    catalog: ObserveCatalogUseCase,
    userData: UserDataRepository,
    private val settingsRepo: SettingsRepository,
    private val apps: AppsRepository,
    val notificationsRepo: NotificationsRepository,
    val widgetHost: WidgetHostManager,
    val actions: AppActions,
) : ViewModel() {

    private val base = combine(catalog.catalog, userData.pinned, userData.launchStats, settingsRepo.settings) { cat, pinned, stats, s ->
        val sections = HomeSectionsBuilder.build(
            visible = cat.visible.associateBy { it.packageName },
            pinnedOrder = pinned,
            stats = stats,
            frequentLimit = if (s.showFrequent) 4 else 0,
            recentLimit = if (s.showRecent) 4 else 0,
        )
        HomeUiState(sections, s, loaded = true)
    }

    val uiState: StateFlow<HomeUiState> = combine(base, notificationsRepo.items, widgetHost.placements) { b, items, widgets ->
        val groups = if (b.settings.notifPreviews) {
            NotificationGrouper.group(items, b.settings.notifMuted).associateBy { it.packageName }
        } else emptyMap()
        b.copy(notifications = groups, widgets = widgets)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch {
            widgetHost.pruneInvalid()
            // First run only: pin the user's real default dialer / messages / camera / browser.
            if (!settingsRepo.settings.first().homeSeeded) {
                apps.defaultAppPackages().forEach { userData.pin(it) }
                settingsRepo.update { it.copy(homeSeeded = true) }
            }
        }
    }
}
