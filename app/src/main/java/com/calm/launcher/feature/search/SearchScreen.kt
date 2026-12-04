package com.calm.launcher.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.calm.launcher.core.common.openSettingsAction
import com.calm.launcher.core.common.openWeb
import com.calm.launcher.core.designsystem.AppItem
import com.calm.launcher.core.designsystem.SectionLabel

@Composable
fun SearchScreen(onClose: () -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    val s = state.settings

    LaunchedEffect(Unit) { focus.requestFocus() }
    DisposableEffect(Unit) { onDispose { viewModel.onQueryChange("") } }

    fun webUrl(q: String) = s.webEngine.urlTemplate.format(java.net.URLEncoder.encode(q, "UTF-8"))

    fun submit() {
        val q = state.query
        val firstApp = state.apps.firstOrNull()
        when {
            firstApp != null -> { if (viewModel.actions.launch(firstApp.app)) { viewModel.remember(q); onClose() } }
            state.settingsResults.isNotEmpty() -> {
                if (context.openSettingsAction(state.settingsResults.first().action)) { viewModel.remember(q); onClose() }
            }
            state.showWeb && q.isNotBlank() -> { if (context.openWeb(webUrl(q))) { viewModel.remember(q); onClose() } }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        val fieldColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
        TextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).focusRequester(focus),
            placeholder = { Text("Search apps, settings…") },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            trailingIcon = {
                if (state.query.isNotEmpty()) TextButton(onClick = { viewModel.onQueryChange("") }) { Text("Clear") }
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = fieldColor, unfocusedContainerColor = fieldColor,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            ),
        )

        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            if (state.query.isBlank()) {
                if (state.history.isNotEmpty()) {
                    item(key = "hh") {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("Recent searches", Modifier.weight(1f))
                            TextButton(onClick = viewModel::clearHistory) { Text("Clear all") }
                        }
                    }
                    items(state.history, key = { "h:$it" }) { h ->
                        Row(
                            Modifier.fillMaxWidth().clickable { viewModel.onQueryChange(h) }.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(h, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            TextButton(onClick = { viewModel.deleteHistory(h) }) { Text("✕") }
                        }
                    }
                }
            } else {
                if (state.apps.isNotEmpty()) {
                    item(key = "ha") { SectionLabel("Apps") }
                    items(state.apps, key = { "a:" + it.packageName }) { e ->
                        AppItem(
                            entry = e, actions = viewModel.actions, isPinned = false,
                            iconSize = 40.dp, showLabel = true, fillWidth = true,
                            onLaunched = { viewModel.remember(state.query); onClose() },
                        )
                    }
                }
                if (state.settingsResults.isNotEmpty()) {
                    item(key = "hs") { SectionLabel("Settings") }
                    items(state.settingsResults, key = { "s:" + it.id }) { r ->
                        Text(
                            r.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { if (context.openSettingsAction(r.action)) { viewModel.remember(state.query); onClose() } }
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                        )
                    }
                }
                if (state.contacts.isNotEmpty()) {
                    item(key = "hc") { SectionLabel("Contacts") }
                    items(state.contacts, key = { "c:" + it.id }) { c ->
                        Text(
                            c.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { if (viewModel.contactsRepo.open(c)) { viewModel.remember(state.query); onClose() } }
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                        )
                    }
                }
                if (state.showWeb) {
                    item(key = "hw") { SectionLabel("Web") }
                    item(key = "w") {
                        Text(
                            "Search ${s.webEngine.label} for “${state.query}”",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { if (context.openWeb(webUrl(state.query))) { viewModel.remember(state.query); onClose() } }
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                        )
                    }
                }
                if (state.apps.isEmpty() && state.settingsResults.isEmpty() && state.contacts.isEmpty() && !state.showWeb) {
                    item(key = "none") {
                        Text("No results", Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}
