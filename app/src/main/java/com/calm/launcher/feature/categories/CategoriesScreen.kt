package com.calm.launcher.feature.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.calm.launcher.core.designsystem.ReorderableList
import com.calm.launcher.domain.model.CategoryDef
import com.calm.launcher.domain.usecase.AppActions
import com.calm.launcher.domain.usecase.ObserveCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class CategoryRow(val def: CategoryDef, val appCount: Int)

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    catalog: ObserveCatalogUseCase,
    val actions: AppActions,
) : ViewModel() {
    val rows: StateFlow<List<CategoryRow>> = catalog.catalog.map { cat ->
        cat.categories.map { def -> CategoryRow(def, cat.visible.count { def.id in it.categoryIds }) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

private val icons = listOf(
    "💬", "👥", "📝", "🎬", "🎮", "💳", "🛒", "📷", "✈", "🧭", "🔧", "❤", "🎓", "•",
    "⭐", "📚", "🎵", "📰", "🏠", "💼", "🍔", "⚽", "☕", "🔒", "🌐", "📧", "🛠", "🎨",
)
private val palette = listOf(
    0xFF4F8BFF, 0xFF2EC4B6, 0xFF4CAF50, 0xFFFFB300, 0xFFFF7043, 0xFFEC407A, 0xFF9575CD, 0xFF90A4AE,
).map { it.toInt() }

@Composable
fun CategoriesScreen(onBack: () -> Unit, viewModel: CategoriesViewModel = hiltViewModel()) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<CategoryDef?>(null) }
    var creating by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text("Categories", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { creating = true }) { Text("Add") }
        }
        Text(
            "Tap to edit, drag ≡ to reorder. Long-press any app to change which categories it is in.",
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
        ReorderableList(
            items = rows,
            key = { it.def.id },
            onReorder = { list -> viewModel.actions.reorderCategories(list.map { it.def.id }) },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
        ) { row, handle ->
            Row(
                Modifier.fillMaxWidth().clickable { editing = row.def }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(row.def.icon, style = MaterialTheme.typography.titleLarge)
                Text(
                    row.def.name,
                    Modifier.weight(1f).padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = row.def.color?.let { Color(it) } ?: Color.Unspecified,
                )
                Text("${row.appCount}", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                Text("≡", modifier = handle.padding(12.dp), style = MaterialTheme.typography.titleLarge)
            }
        }
        TextButton(onClick = { confirmReset = true }, modifier = Modifier.padding(horizontal = 12.dp)) { Text("Restore default categories") }
    }

    if (creating) {
        EditCategoryDialog(initial = null, onDismiss = { creating = false }, onDelete = null) { name, icon, color ->
            viewModel.actions.createCategory(name, icon, color); creating = false
        }
    }
    editing?.let { def ->
        EditCategoryDialog(
            initial = def,
            onDismiss = { editing = null },
            onDelete = { viewModel.actions.deleteCategory(def.id); editing = null },
        ) { name, icon, color -> viewModel.actions.updateCategory(def.id, name, icon, color); editing = null }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Restore default categories?") },
            text = { Text("Custom categories are removed, built-in ones return with their original names, and every manual category choice for apps is cleared. Hidden apps stay hidden.") },
            confirmButton = { TextButton(onClick = { viewModel.actions.resetCategories(); confirmReset = false }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EditCategoryDialog(
    initial: CategoryDef?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (name: String, icon: String, color: Int?) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var icon by remember { mutableStateOf(initial?.icon ?: icons.first()) }
    var color by remember { mutableStateOf(initial?.color) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New category" else "Edit category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(30) }, label = { Text("Name") }, singleLine = true)
                Text("Icon", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(icons) { e ->
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .then(if (e == icon) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                                .clickable { icon = e },
                            contentAlignment = Alignment.Center,
                        ) { Text(e, style = MaterialTheme.typography.titleMedium) }
                    }
                }
                Text("Color", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    item { TextButton(onClick = { color = null }) { Text(if (color == null) "None ✓" else "None") } }
                    items(palette) { c ->
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                                .then(if (c == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { color = c }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, icon, color) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text(if (initial?.builtIn == true) "Remove" else "Delete") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
