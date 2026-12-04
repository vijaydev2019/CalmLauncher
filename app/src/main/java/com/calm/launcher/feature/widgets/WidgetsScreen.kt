package com.calm.launcher.feature.widgets

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.calm.launcher.core.designsystem.ReorderableList
import com.calm.launcher.data.widgets.WidgetHostManager
import com.calm.launcher.domain.model.WidgetPlacement
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WidgetsViewModel @Inject constructor(val host: WidgetHostManager) : ViewModel() {
    val placements: StateFlow<List<WidgetPlacement>> =
        host.placements.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun providers(): List<AppWidgetProviderInfo> = host.providers()
    fun place(id: Int, info: AppWidgetProviderInfo) { viewModelScope.launch { host.place(id, info.provider) } }
    fun remove(id: Int) { viewModelScope.launch { host.remove(id) } }
    fun setHeight(id: Int, h: Int) { viewModelScope.launch { host.setHeight(id, h) } }
    fun reorder(ids: List<Int>) { viewModelScope.launch { host.reorder(ids) } }
}

private val heights = listOf("Small" to 100, "Medium" to 160, "Large" to 240, "Tall" to 340)

@Composable
fun WidgetsScreen(onBack: () -> Unit, viewModel: WidgetsViewModel = hiltViewModel()) {
    val placements by viewModel.placements.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var pendingId by remember { mutableIntStateOf(-1) }
    var pendingInfo by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var resizing by remember { mutableStateOf<WidgetPlacement?>(null) }

    fun reset() { pendingId = -1; pendingInfo = null }
    fun finish() {
        val info = pendingInfo
        if (info != null && pendingId != -1) viewModel.place(pendingId, info)
        reset()
    }
    fun abort() {
        if (pendingId != -1) viewModel.host.release(pendingId)
        reset()
    }

    val configureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) finish() else abort()
    }
    fun configureOrFinish() {
        val info = pendingInfo ?: return
        val intent = viewModel.host.configureIntent(info, pendingId)
        if (intent == null) { finish(); return }
        try { configureLauncher.launch(intent) } catch (e: Exception) {
            Toast.makeText(context, "This widget could not be configured", Toast.LENGTH_SHORT).show(); abort()
        }
    }
    val bindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) configureOrFinish() else abort()
    }
    fun startAdd(info: AppWidgetProviderInfo) {
        picking = false
        val id = viewModel.host.allocateId()
        pendingId = id
        pendingInfo = info
        if (viewModel.host.bindIfAllowed(id, info.provider)) configureOrFinish()
        else try { bindLauncher.launch(viewModel.host.bindIntent(id, info.provider)) } catch (e: Exception) {
            Toast.makeText(context, "Android refused to bind this widget", Toast.LENGTH_SHORT).show(); abort()
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (picking) picking = false else onBack() }) { Text("‹ Back") }
            Text(if (picking) "Choose a widget" else "Widgets", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            if (!picking) TextButton(onClick = { picking = true }) { Text("Add") }
        }
        if (picking) {
            val providers = remember { viewModel.providers() }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp)) {
                if (providers.isEmpty()) item { Text("No widgets available.", Modifier.padding(16.dp)) }
                items(providers, key = { it.provider.flattenToString() }) { info ->
                    val host = viewModel.host
                    Column(Modifier.fillMaxWidth().clickable { startAdd(info) }.padding(vertical = 12.dp)) {
                        Text(host.providerLabel(info), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${host.appLabel(info)} · ${host.cells(info.minWidth)}×${host.cells(info.minHeight)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        } else {
            if (placements.isEmpty()) {
                Text("No widgets. They appear at the top of your home screen.", Modifier.padding(20.dp))
            }
            ReorderableList(
                items = placements,
                key = { it.appWidgetId },
                onReorder = { list -> viewModel.reorder(list.map { it.appWidgetId }) },
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
            ) { w, handle ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(viewModel.host.labelFor(w), style = MaterialTheme.typography.titleMedium)
                        Text("Height ${w.heightDp} dp", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { resizing = w }) { Text("Resize") }
                    TextButton(onClick = { viewModel.remove(w.appWidgetId) }) { Text("Remove") }
                    Text("≡", modifier = handle.padding(12.dp), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }

    resizing?.let { w ->
        AlertDialog(
            onDismissRequest = { resizing = null },
            title = { Text("Widget height") },
            text = { Column { heights.forEach { (label, h) -> com.calm.launcher.core.designsystem.RadioRow("$label ($h dp)", w.heightDp == h) { viewModel.setHeight(w.appWidgetId, h); resizing = null } } } },
            confirmButton = { TextButton(onClick = { resizing = null }) { Text("Close") } },
        )
    }
}
