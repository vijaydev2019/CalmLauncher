package com.calm.launcher

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.calm.launcher.core.common.expandNotificationShade
import com.calm.launcher.core.designsystem.LauncherTheme
import com.calm.launcher.core.designsystem.LocalCategories
import com.calm.launcher.core.designsystem.LocalNotificationBadges
import com.calm.launcher.data.apps.IconLoader
import com.calm.launcher.domain.model.CategoryDef
import com.calm.launcher.domain.repository.NotificationsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import com.calm.launcher.domain.usecase.NotificationGrouper
import com.calm.launcher.feature.categories.CategoriesScreen
import com.calm.launcher.feature.pinned.PinnedEditorScreen
import com.calm.launcher.feature.widgets.WidgetsScreen
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.calm.launcher.domain.model.GestureAction
import com.calm.launcher.domain.model.LauncherSettings
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.feature.appdrawer.AppDrawerScreen
import com.calm.launcher.feature.home.HomeScreen
import com.calm.launcher.feature.search.SearchScreen
import com.calm.launcher.feature.settings.SettingsScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class Screen { Home, Drawer, Search, Settings, PinnedEditor, Categories, Widgets }

@HiltViewModel
class RootViewModel @Inject constructor(
    repo: SettingsRepository,
    userData: UserDataRepository,
    notifications: NotificationsRepository,
    iconLoader: IconLoader,
) : ViewModel() {
    /** null until DataStore has loaded, so we never flash the wrong theme. */
    val settings: StateFlow<LauncherSettings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val categories: StateFlow<List<CategoryDef>> =
        userData.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** package -> count, only when unread indicators are enabled; muted apps excluded. */
    val badges: StateFlow<Map<String, Int>> = combine(notifications.items, repo.settings) { items, s ->
        if (!s.notifIndicators) emptyMap()
        else NotificationGrouper.group(items, s.notifMuted).associate { it.packageName to it.items.size }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        // Apply icon pack / shape whenever they change.
        viewModelScope.launch {
            repo.settings.map { it.iconPack to it.iconShape }.distinctUntilChanged()
                .collect { (pack, shape) -> iconLoader.setStyle(pack, shape) }
        }
    }
}

@Composable
fun LauncherRoot(homeSignal: Int, viewModel: RootViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    val badges by viewModel.badges.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    LauncherTheme(s) {
        CompositionLocalProvider(LocalNotificationBadges provides badges, LocalCategories provides categories) {
            RootContent(homeSignal, s)
        }
    }
}

@Composable
private fun RootContent(homeSignal: Int, s: LauncherSettings) {
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    LaunchedEffect(homeSignal) { screen = Screen.Home }

    // The launcher never exits on Back; it returns to the home screen.
    BackHandler {
        screen = when (screen) {
            Screen.PinnedEditor, Screen.Categories, Screen.Widgets -> Screen.Settings
            else -> Screen.Home
        }
    }

    fun perform(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.DRAWER -> screen = Screen.Drawer
            GestureAction.SEARCH -> screen = Screen.Search
            GestureAction.SETTINGS -> screen = Screen.Settings
            GestureAction.NOTIFICATIONS -> context.expandNotificationShade()
        }
    }

    val enter = if (s.reduceMotion) EnterTransition.None else slideInVertically(tween(220)) { it / 8 } + fadeIn(tween(180))
    val exit = if (s.reduceMotion) ExitTransition.None else slideOutVertically(tween(180)) { it / 8 } + fadeOut(tween(150))
    val bg = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)

    Box(bg) {
        HomeScreen(onAction = ::perform, onOpenSearch = { screen = Screen.Search })
        AnimatedVisibility(screen == Screen.Drawer, enter = enter, exit = exit) {
            Box(bg) { AppDrawerScreen(onClose = { screen = Screen.Home }, onOpenSearch = { screen = Screen.Search }) }
        }
        AnimatedVisibility(screen == Screen.Search, enter = enter, exit = exit) {
            Box(bg) { SearchScreen(onClose = { screen = Screen.Home }) }
        }
        AnimatedVisibility(screen == Screen.Settings, enter = enter, exit = exit) {
            Box(bg) { SettingsScreen(onBack = { screen = Screen.Home }, onOpen = { screen = it }) }
        }
        AnimatedVisibility(screen == Screen.PinnedEditor, enter = enter, exit = exit) {
            Box(bg) { PinnedEditorScreen(onBack = { screen = Screen.Settings }) }
        }
        AnimatedVisibility(screen == Screen.Categories, enter = enter, exit = exit) {
            Box(bg) { CategoriesScreen(onBack = { screen = Screen.Settings }) }
        }
        AnimatedVisibility(screen == Screen.Widgets, enter = enter, exit = exit) {
            Box(bg) { WidgetsScreen(onBack = { screen = Screen.Settings }) }
        }
    }
}
