package com.calm.launcher.feature.appdrawer

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.calm.launcher.core.common.swipeGestures
import com.calm.launcher.core.designsystem.AppItem
import com.calm.launcher.core.designsystem.SearchPill
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.DrawerLayout
import kotlinx.coroutines.launch

@Composable
fun AppDrawerScreen(
    onClose: () -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: AppDrawerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val useGrid = s.drawerGrid && s.drawerLayout == DrawerLayout.CHIPS
    val thresholdPx = with(LocalDensity.current) { s.sensitivity.thresholdDp.dp.toPx() }
    val iconSize = minOf(s.iconSizeDp, 40).dp

    @Composable
    fun DrawerRow(entry: AppEntry, modifier: Modifier = Modifier) = AppItem(
        entry = entry, actions = viewModel.actions, isPinned = entry.packageName in state.pinned,
        iconSize = iconSize, showLabel = true, fillWidth = true, modifier = modifier, onLaunched = onClose,
    )

    Column(
        Modifier
            .fillMaxSize()
            .swipeGestures(
                thresholdPx = thresholdPx,
                canSwipeUp = { false },
                canSwipeDown = { if (useGrid) !gridState.canScrollBackward else !listState.canScrollBackward },
                onSwipeUp = {},
                onSwipeDown = onClose,
            )
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 20.dp),
    ) {
        SearchPill("Search apps, settings…", onClick = onOpenSearch, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))

        if (state.loaded && state.all.isEmpty()) {
            Text("No apps to show.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        }

        when (s.drawerLayout) {
            DrawerLayout.CHIPS -> {
                val tabs = buildList {
                    if (state.recent.isNotEmpty()) add(RECENT_ID)
                    state.categories.forEach { add(it.def.id) }
                }
                val selected = s.lastCategory?.takeIf { it in tabs } ?: tabs.firstOrNull()
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(tabs, key = { it }) { id ->
                        val def = state.categories.firstOrNull { it.def.id == id }
                        val label = if (def == null) "Recent  ${state.recent.size}" else "${def.def.icon} ${def.def.name}  ${def.apps.size}"
                        val tint = def?.def?.color?.let { Color(it) }
                        FilterChip(
                            selected = id == selected,
                            onClick = { viewModel.selectCategory(id) },
                            label = { Text(label, color = tint ?: Color.Unspecified) },
                        )
                    }
                }
                val apps = if (selected == RECENT_ID) state.recent
                else state.categories.firstOrNull { it.def.id == selected }?.apps.orEmpty()
                if (useGrid) {
                    LazyVerticalGrid(columns = GridCells.Adaptive(80.dp), state = gridState, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        gridItems(apps, key = { "$selected:${it.packageName}" }) { e ->
                            AppItem(
                                entry = e, actions = viewModel.actions, isPinned = e.packageName in state.pinned,
                                iconSize = minOf(s.iconSizeDp, 48).dp, showLabel = s.drawerShowLabels,
                                vertical = true, fillWidth = true, onLaunched = onClose,
                            )
                        }
                    }
                } else {
                    LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        items(apps, key = { "$selected:${it.packageName}" }) { DrawerRow(it) }
                    }
                }
            }

            DrawerLayout.SECTIONS -> {
                var expanded by rememberSaveable { mutableStateOf(setOf<String>()) }
                val groups = buildList {
                    if (state.recent.isNotEmpty()) add(Triple(RECENT_ID, "Recent", state.recent))
                    state.categories.forEach { add(Triple(it.def.id, "${it.def.icon}  ${it.def.name}", it.apps)) }
                }
                LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    groups.forEach { (id, label, apps) ->
                        val open = id in expanded
                        item(key = "h:$id") {
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable { expanded = if (open) expanded - id else expanded + id }
                                    .padding(horizontal = 8.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text("${apps.size}  ${if (open) "▾" else "▸"}", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                            }
                        }
                        if (open) items(apps, key = { "$id:${it.packageName}" }) { DrawerRow(it) }
                    }
                }
            }

            DrawerLayout.ALPHABETICAL -> {
                val groups = remember(state.all) {
                    state.all.groupBy { letterOf(it.app.label) }
                        .toSortedMap(compareBy<Char> { if (it == '#') '\uFFFF' else it })
                        .toList()
                }
                val indexOfLetter = remember(groups) {
                    var i = 0
                    buildMap { groups.forEach { (c, apps) -> put(c, i); i += 1 + apps.size } }
                }
                val scope = rememberCoroutineScope()
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        groups.forEach { (letter, apps) ->
                            item(key = "l:$letter") {
                                Text(
                                    letter.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
                                )
                            }
                            items(apps, key = { "a:${it.packageName}" }) { DrawerRow(it) }
                        }
                    }
                    AlphabetRail(
                        letters = groups.map { it.first },
                        onLetter = { c -> indexOfLetter[c]?.let { scope.launch { listState.scrollToItem(it) } } },
                    )
                }
            }
        }
    }
}

private fun letterOf(label: String): Char {
    val c = label.firstOrNull()?.uppercaseChar() ?: return '#'
    return if (c in 'A'..'Z') c else '#'
}

/** Fast-scroll rail: tap or drag along the letters to jump. */
@Composable
private fun AlphabetRail(letters: List<Char>, onLetter: (Char) -> Unit) {
    if (letters.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    var height by remember { mutableIntStateOf(1) }
    var last by remember { mutableStateOf<Char?>(null) }
    fun pick(y: Float) {
        val idx = (y / height * letters.size).toInt().coerceIn(0, letters.size - 1)
        val c = letters[idx]
        if (c != last) {
            last = c
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onLetter(c)
        }
    }
    Column(
        Modifier
            .fillMaxHeight()
            .width(28.dp)
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(letters) { detectTapGestures { pick(it.y) } }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { pick(it.y) },
                    onDragEnd = { last = null },
                    onDragCancel = { last = null },
                    onVerticalDrag = { change, _ -> pick(change.position.y) },
                )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach {
            Text(it.toString(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        }
    }
}
