package com.calm.launcher.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.calm.launcher.Screen
import com.calm.launcher.core.common.isDefaultLauncher
import com.calm.launcher.core.common.isNotificationAccessGranted
import com.calm.launcher.core.common.openNotificationAccessSettings
import com.calm.launcher.core.common.openDefaultLauncherSettings
import com.calm.launcher.core.designsystem.RadioRow
import com.calm.launcher.domain.model.*

private val accentPalette = listOf(
    0xFF4F8BFF, 0xFF2EC4B6, 0xFF4CAF50, 0xFFFFB300, 0xFFFF7043, 0xFFEC407A, 0xFF9575CD, 0xFFE0E0E0,
).map { it.toInt() }

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpen: (Screen) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hidden by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val s = settings ?: return
    val muted by viewModel.mutedApps.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val up = viewModel::update

    var isDefault by remember { mutableStateOf(context.isDefaultLauncher()) }
    var hasNotifAccess by remember { mutableStateOf(context.isNotificationAccessGranted()) }
    var hasContacts by remember { mutableStateOf(hasContactsPermission(context)) }
    LifecycleResumeEffect(Unit) {
        isDefault = context.isDefaultLauncher()
        hasNotifAccess = context.isNotificationAccessGranted()
        hasContacts = hasContactsPermission(context)
        onPauseOrDispose {}
    }
    var showAccessExplainer by remember { mutableStateOf(false) }
    var showContactsExplainer by remember { mutableStateOf(false) }
    val contactsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContacts = granted
        if (granted) viewModel.update { it.copy(searchContacts = true) }
        else Toast.makeText(context, "Contacts permission denied", Toast.LENGTH_SHORT).show()
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportTo)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importFrom)
    }
    var confirmReset by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
            if (!isDefault) {
                item { ActionRow("Set as default launcher", "Choose Calm as your home app") { context.openDefaultLauncherSettings() } }
            }

            item { Header("Home screen") }
            item { ChoiceRow("Alignment", HomeAlignment.entries, s.homeAlignment, { it.label }) { v -> up { it.copy(homeAlignment = v) } } }
            item { ChoiceRow("Vertical position", HomeVertical.entries, s.homeVertical, { it.label }) { v -> up { it.copy(homeVertical = v) } } }
            item { SliderRow("Icon size", s.iconSizeDp.toFloat(), 28f..64f, 8, { "${it.toInt()} dp" }) { v -> up { it.copy(iconSizeDp = v.toInt()) } } }
            item { SliderRow("Item spacing", s.itemSpacingDp.toFloat(), 0f..40f, 9, { "${it.toInt()} dp" }) { v -> up { it.copy(itemSpacingDp = v.toInt()) } } }
            item { SwitchRow("Show app labels", null, s.showLabels) { v -> up { it.copy(showLabels = v) } } }
            item { SwitchRow("Show clock and date", null, s.showClock) { v -> up { it.copy(showClock = v) } } }
            item { SwitchRow("Show search button", null, s.showSearchPill) { v -> up { it.copy(showSearchPill = v) } } }
            item { SwitchRow("Frequently used apps", "Apps you open often, below your pinned apps", s.showFrequent) { v -> up { it.copy(showFrequent = v) } } }
            item { SwitchRow("Recently opened apps", null, s.showRecent) { v -> up { it.copy(showRecent = v) } } }
            item { ActionRow("Pinned apps", "Drag to reorder") { onOpen(Screen.PinnedEditor) } }
            item { ActionRow("Widgets", "Add, resize, reorder or remove") { onOpen(Screen.Widgets) } }

            item { Header("App drawer") }
            item { ChoiceRow("Layout", DrawerLayout.entries, s.drawerLayout, { it.label }) { v -> up { it.copy(drawerLayout = v) } } }
            item { SwitchRow("Grid style", "Applies to the category chips layout", s.drawerGrid) { v -> up { it.copy(drawerGrid = v) } } }
            if (s.drawerGrid) item { SwitchRow("Show app labels in grid", null, s.drawerShowLabels) { v -> up { it.copy(drawerShowLabels = v) } } }
            item { ActionRow("Manage categories", "Create, rename, recolor, reorder") { onOpen(Screen.Categories) } }
            item { ActionRow("Restore default categories", "Clears every manual category change") { confirmReset = true } }
            item { ActionRow("Hidden apps", if (hidden.isEmpty()) "None" else "${hidden.size} hidden") { showHidden = !showHidden } }
            if (showHidden) {
                items(hidden, key = { "hid:" + it.packageName }) { e ->
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(e.app.label, Modifier.weight(1f))
                        TextButton(onClick = { viewModel.actions.unhide(e.packageName) }) { Text("Restore") }
                    }
                }
            }

            item { Header("Notifications") }
            item {
                ActionRow(
                    "Notification access",
                    if (hasNotifAccess) "Granted. Tap to review or revoke in system settings" else "Not granted. Needed for previews and indicators",
                ) { if (hasNotifAccess) context.openNotificationAccessSettings() else showAccessExplainer = true }
            }
            item {
                SwitchRow("Previews on home", "Latest notification under each app; tap to expand, reply or dismiss", s.notifPreviews && hasNotifAccess) { v ->
                    up { it.copy(notifPreviews = v) }
                    if (v && !hasNotifAccess) showAccessExplainer = true
                }
            }
            item {
                SwitchRow("Unread indicators", "A dot on apps that have notifications", s.notifIndicators && hasNotifAccess) { v ->
                    up { it.copy(notifIndicators = v) }
                    if (v && !hasNotifAccess) showAccessExplainer = true
                }
            }
            item { ActionRow("Muted apps", if (muted.isEmpty()) "None. Long-press an app to mute it" else "${muted.size} muted") {} }
            items(muted, key = { "mute:" + it.packageName }) { e ->
                Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e.app.label, Modifier.weight(1f))
                    TextButton(onClick = { viewModel.actions.toggleNotificationsMuted(e.packageName) }) { Text("Unmute") }
                }
            }

            item { Header("Search") }
            item {
                SwitchRow("Search contacts", "Looked up on demand; never stored by the launcher", s.searchContacts && hasContacts) { v ->
                    if (!v) up { it.copy(searchContacts = false) }
                    else if (hasContacts) up { it.copy(searchContacts = true) }
                    else showContactsExplainer = true
                }
            }
            item { SwitchRow("Search system settings", null, s.searchSettings) { v -> up { it.copy(searchSettings = v) } } }
            item { SwitchRow("Web search", "Opens your browser; the launcher itself never goes online", s.searchWeb) { v -> up { it.copy(searchWeb = v) } } }
            if (s.searchWeb) {
                item { ChoiceRow("Search engine", WebEngine.entries, s.webEngine, { it.label }) { v -> up { it.copy(webEngine = v) } } }
            }
            item { SwitchRow("Remember recent searches", null, s.saveSearchHistory) { v -> up { it.copy(saveSearchHistory = v) } } }
            item { ActionRow("Clear search history", null) { viewModel.clearSearchHistory() } }

            item { Header("Appearance") }
            item { ChoiceRow("Theme", ThemeMode.entries, s.themeMode, { it.label }) { v -> up { it.copy(themeMode = v) } } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item { SwitchRow("Material You colors", "Use colors from your wallpaper", s.dynamicColor) { v -> up { it.copy(dynamicColor = v) } } }
            }
            if (!s.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                item {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text("Accent color")
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            accentPalette.forEach { c ->
                                Box(
                                    Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                                        .then(if (c == s.accentColor) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                                        .clickable { up { it.copy(accentColor = c) } }
                                )
                            }
                        }
                    }
                }
            }
            item {
                val packs = listOf(IconPackInfo("", "System icons")) + iconPacks
                val current = packs.firstOrNull { it.packageName == s.iconPack } ?: packs.first()
                ChoiceRow("Icon pack", packs, current, { it.label }) { v -> up { it.copy(iconPack = v.packageName) } }
            }
            item { ChoiceRow("Adaptive icon shape", IconShape.entries, s.iconShape, { it.label }) { v -> up { it.copy(iconShape = v) } } }
            item { ChoiceRow("Font", FontStyle.entries, s.fontStyle, { it.label }) { v -> up { it.copy(fontStyle = v) } } }
            item { SliderRow("Text size", s.fontScale, 0.85f..1.3f, 8, { "${(it * 100).toInt()}%" }) { v -> up { it.copy(fontScale = v) } } }
            item { SwitchRow("Reduce motion", "Turns off screen transitions", s.reduceMotion) { v -> up { it.copy(reduceMotion = v) } } }

            item { Header("Gestures") }
            item { ChoiceRow("Swipe up", GestureAction.entries, s.swipeUp, { it.label }) { v -> up { it.copy(swipeUp = v) } } }
            item { ChoiceRow("Swipe down", GestureAction.entries, s.swipeDown, { it.label }) { v -> up { it.copy(swipeDown = v) } } }
            item { ChoiceRow("Swipe left", GestureAction.entries, s.swipeLeft, { it.label }) { v -> up { it.copy(swipeLeft = v) } } }
            item { ChoiceRow("Swipe right", GestureAction.entries, s.swipeRight, { it.label }) { v -> up { it.copy(swipeRight = v) } } }
            item { ChoiceRow("Double tap", GestureAction.entries, s.doubleTap, { it.label }) { v -> up { it.copy(doubleTap = v) } } }
            item { ChoiceRow("Sensitivity", GestureSensitivity.entries, s.sensitivity, { it.label }) { v -> up { it.copy(sensitivity = v) } } }
            item { SwitchRow("Haptic feedback", null, s.haptics) { v -> up { it.copy(haptics = v) } } }

            item { Header("Backup and restore") }
            item { ActionRow("Export configuration", "Settings, pinned apps, categories and hidden apps") { exportLauncher.launch("calm-launcher-backup.json") } }
            item { ActionRow("Import configuration", null) { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) } }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (showAccessExplainer) {
        AlertDialog(
            onDismissRequest = { showAccessExplainer = false },
            title = { Text("Notification access") },
            text = {
                Text(
                    "Calm reads notifications only to show previews and unread dots on your home screen. " +
                        "They are held in memory, never saved to disk and never sent anywhere (Calm has no internet permission). " +
                        "Notifications Android marks private stay hidden while the phone is locked. " +
                        "You can revoke access any time in system settings; Calm keeps working without it."
                )
            },
            confirmButton = { TextButton(onClick = { showAccessExplainer = false; context.openNotificationAccessSettings() }) { Text("Continue") } },
            dismissButton = { TextButton(onClick = { showAccessExplainer = false }) { Text("Not now") } },
        )
    }
    if (showContactsExplainer) {
        AlertDialog(
            onDismissRequest = { showContactsExplainer = false },
            title = { Text("Search contacts") },
            text = { Text("Calm asks Android's contacts provider for names that match what you type. Nothing is copied, stored or sent anywhere.") },
            confirmButton = { TextButton(onClick = { showContactsExplainer = false; contactsPermission.launch(Manifest.permission.READ_CONTACTS) }) { Text("Continue") } },
            dismissButton = { TextButton(onClick = { showContactsExplainer = false }) { Text("Not now") } },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Restore default categories?") },
            text = { Text("Apps you moved between categories return to automatic categorization. Hidden apps stay hidden.") },
            confirmButton = { TextButton(onClick = { viewModel.actions.resetCategories(); confirmReset = false }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
    )
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp)) {
        Text(title)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
    }
}

@Composable
private fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ActionRow(title, label(selected)) { open = true }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = { Column { options.forEach { o -> RadioRow(label(o), o == selected) { onSelect(o); open = false } } } },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun SliderRow(title: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, display: (Float) -> String, onCommit: (Float) -> Unit) {
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(Modifier.padding(vertical = 8.dp)) {
        Row {
            Text(title, Modifier.weight(1f))
            Text(display(local), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        }
        Slider(value = local, onValueChange = { local = it }, valueRange = range, steps = steps, onValueChangeFinished = { onCommit(local) })
    }
}

private fun hasContactsPermission(context: android.content.Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
