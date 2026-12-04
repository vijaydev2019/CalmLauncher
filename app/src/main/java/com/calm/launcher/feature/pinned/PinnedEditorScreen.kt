package com.calm.launcher.feature.pinned

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.calm.launcher.core.designsystem.AppIcon
import com.calm.launcher.core.designsystem.ReorderableList
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.repository.UserDataRepository
import com.calm.launcher.domain.usecase.AppActions
import com.calm.launcher.domain.usecase.ObserveCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class PinnedEditorViewModel @Inject constructor(
    catalog: ObserveCatalogUseCase,
    userData: UserDataRepository,
    val actions: AppActions,
) : ViewModel() {
    val pinned: StateFlow<List<AppEntry>> = combine(catalog.catalog, userData.pinned) { cat, order ->
        val byPkg = cat.visible.associateBy { it.packageName }
        order.mapNotNull { byPkg[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun PinnedEditorScreen(onBack: () -> Unit, viewModel: PinnedEditorViewModel = hiltViewModel()) {
    val pinned by viewModel.pinned.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text("Pinned apps", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Drag ≡ to reorder. Your order is never changed automatically.",
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
        if (pinned.isEmpty()) {
            Text("Nothing pinned yet. Long-press an app in the drawer and choose Pin to home.", Modifier.padding(20.dp))
        }
        ReorderableList(
            items = pinned,
            key = { it.packageName },
            onReorder = { list -> viewModel.actions.reorderPinned(list.map { it.packageName }) },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
        ) { entry, handle ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(entry.packageName, 36.dp)
                Text(entry.app.label, Modifier.weight(1f).padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { viewModel.actions.unpin(entry.packageName) }) { Text("Unpin") }
                Text("≡", modifier = handle.padding(12.dp), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
