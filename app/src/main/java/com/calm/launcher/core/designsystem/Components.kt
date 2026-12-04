package com.calm.launcher.core.designsystem

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calm.launcher.core.common.rememberNow
import com.calm.launcher.data.apps.IconLoader
import com.calm.launcher.domain.model.CategoryDef
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.AppShortcut
import com.calm.launcher.domain.usecase.AppActions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LocalIconLoader = staticCompositionLocalOf<IconLoader> { error("IconLoader not provided") }
/** package -> number of active notifications, when unread indicators are enabled. */
val LocalNotificationBadges = compositionLocalOf<Map<String, Int>> { emptyMap() }
val LocalCategories = compositionLocalOf<List<CategoryDef>> { emptyList() }

@Composable
fun AppIcon(packageName: String, size: Dp, modifier: Modifier = Modifier) {
    val loader = LocalIconLoader.current
    val generation by loader.generation.collectAsState()
    val bitmap by produceState(loader.peek(packageName), packageName, generation) {
        value = loader.peek(packageName) ?: loader.load(packageName)
    }
    Box(modifier.size(size)) {
        bitmap?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

/** One app with tap-to-launch and a long-press menu. [vertical] gives a grid-cell layout. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppItem(
    entry: AppEntry,
    actions: AppActions,
    isPinned: Boolean,
    iconSize: Dp,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    endAligned: Boolean = false,
    vertical: Boolean = false,
    allowReorder: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Light),
    onLaunched: () -> Unit = {},
) {
    val settings = LocalLauncherSettings.current
    val haptic = LocalHapticFeedback.current
    val badge = LocalNotificationBadges.current[entry.packageName] ?: 0
    var menuOpen by remember { mutableStateOf(false) }
    var categoryDialog by remember { mutableStateOf(false) }

    val click = Modifier
        .clip(RoundedCornerShape(16.dp))
        .combinedClickable(
            onClick = { if (actions.launch(entry.app)) onLaunched() },
            onLongClick = {
                if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            },
        )
        .padding(horizontal = 8.dp, vertical = 6.dp)

    val icon = @Composable {
        Box {
            AppIcon(entry.packageName, iconSize)
            if (badge > 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(10.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }

    Box(modifier) {
        if (vertical) {
            Column(
                modifier = Modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier).then(click),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                icon()
                if (showLabel) Text(entry.app.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Row(
                modifier = Modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier).then(click),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (endAligned) Arrangement.spacedBy(16.dp, Alignment.End) else Arrangement.spacedBy(16.dp),
            ) {
                val label = @Composable {
                    if (showLabel) Text(entry.app.label, style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (endAligned) { label(); icon() } else { icon(); label() }
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            val shortcuts by produceState(emptyList<AppShortcut>(), entry.packageName) {
                value = actions.shortcuts(entry.packageName)
            }
            shortcuts.forEach { sc ->
                DropdownMenuItem(text = { Text(sc.label) }, onClick = { menuOpen = false; actions.startShortcut(sc) })
            }
            if (shortcuts.isNotEmpty()) HorizontalDivider()
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin from home" else "Pin to home") },
                onClick = { menuOpen = false; if (isPinned) actions.unpin(entry.packageName) else actions.pin(entry.packageName) },
            )
            if (isPinned && allowReorder) {
                DropdownMenuItem(text = { Text("Move up") }, onClick = { menuOpen = false; actions.movePinned(entry.packageName, -1) })
                DropdownMenuItem(text = { Text("Move down") }, onClick = { menuOpen = false; actions.movePinned(entry.packageName, 1) })
            }
            DropdownMenuItem(text = { Text("Categories") }, onClick = { menuOpen = false; categoryDialog = true })
            if (settings.notifPreviews || settings.notifIndicators) {
                val muted = entry.packageName in settings.notifMuted
                DropdownMenuItem(
                    text = { Text(if (muted) "Show notifications" else "Mute notifications") },
                    onClick = { menuOpen = false; actions.toggleNotificationsMuted(entry.packageName) },
                )
            }
            DropdownMenuItem(text = { Text("Hide") }, onClick = { menuOpen = false; actions.hide(entry.packageName) })
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; actions.openAppInfo(entry.app) })
            DropdownMenuItem(text = { Text("Uninstall") }, onClick = { menuOpen = false; actions.uninstall(entry.packageName) })
        }
    }

    if (categoryDialog) CategoryDialog(entry, LocalCategories.current, actions) { categoryDialog = false }
}

@Composable
private fun CategoryDialog(entry: AppEntry, categories: List<CategoryDef>, actions: AppActions, onDismiss: () -> Unit) {
    var auto by remember { mutableStateOf(!entry.categoryOverridden) }
    var selected by remember { mutableStateOf(entry.categoryIds) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Categories for ${entry.app.label}") },
        text = {
            LazyColumn {
                item { CheckRow("Automatic", auto) { auto = it } }
                if (!auto) {
                    items(categories, key = { it.id }) { c ->
                        CheckRow("${c.icon}  ${c.name}", c.id in selected) { on -> selected = if (on) selected + c.id else selected - c.id }
                    }
                    item {
                        Text(
                            "Pick several, or none to keep this app out of every category.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { actions.setCategories(entry.packageName, if (auto) null else selected); onDismiss() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(text, Modifier.padding(start = 8.dp))
    }
}

@Composable
fun RadioRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text, Modifier.padding(start = 8.dp))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
        letterSpacing = 1.5.sp,
    )
}

@Composable
fun SearchPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
    }
}

@Composable
fun ClockHeader(alignment: Alignment.Horizontal, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now by rememberNow()
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()
    val timePattern = android.text.format.DateFormat.getBestDateTimePattern(locale, if (is24) "Hm" else "hm")
    val datePattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEMMMd")
    Column(modifier, horizontalAlignment = alignment) {
        Text(
            SimpleDateFormat(timePattern, locale).format(Date(now)),
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraLight),
        )
        Text(
            SimpleDateFormat(datePattern, locale).format(Date(now)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
    }
}
