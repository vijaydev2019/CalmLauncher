package com.calm.launcher.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calm.launcher.data.apps.IconPacks
import com.calm.launcher.data.backup.BackupManager
import com.calm.launcher.domain.model.IconPackInfo
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.LauncherSettings
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import com.calm.launcher.domain.usecase.AppActions
import com.calm.launcher.domain.usecase.ObserveCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepo: SettingsRepository,
    private val userData: UserDataRepository,
    private val backup: BackupManager,
    private val iconPacksSource: IconPacks,
    catalog: ObserveCatalogUseCase,
    val actions: AppActions,
) : ViewModel() {

    val settings: StateFlow<LauncherSettings?> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val hiddenApps: StateFlow<List<AppEntry>> =
        catalog.catalog.map { it.hidden }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Apps whose notifications the user muted, resolved to names for display. */
    val mutedApps: StateFlow<List<AppEntry>> = combine(catalogFlow(catalog), settingsRepo.settings) { all, s ->
        all.filter { it.packageName in s.notifMuted }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks

    init {
        viewModelScope.launch { _iconPacks.value = withContext(Dispatchers.IO) { iconPacksSource.installed() } }
    }

    private fun catalogFlow(catalog: ObserveCatalogUseCase) = catalog.catalog.map { it.visible + it.hidden }

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    fun update(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { settingsRepo.update(transform) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { userData.clearSearchHistory(); _messages.emit("Search history cleared") }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = backup.export()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray()) }
                        ?: throw IllegalStateException("Cannot write to that location")
                }
                _messages.emit("Backup saved")
            } catch (e: Exception) {
                _messages.emit("Backup failed: ${e.message}")
            }
        }
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().takeIf { b -> b.size <= MAX_BACKUP_BYTES }?.toString(Charsets.UTF_8) }
                } ?: throw IllegalArgumentException("File is missing or too large")
                backup.import(text)
                _messages.emit("Backup restored")
            } catch (e: Exception) {
                _messages.emit("Restore failed: ${e.message}")
            }
        }
    }

    private companion object {
        const val MAX_BACKUP_BYTES = 1_000_000
    }
}
