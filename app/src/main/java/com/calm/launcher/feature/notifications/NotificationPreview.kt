package com.calm.launcher.feature.notifications

import androidx.compose.runtime.saveable.rememberSaveable
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.calm.launcher.domain.model.AppNotifications
import com.calm.launcher.domain.model.NotificationItem
import com.calm.launcher.domain.repository.NotificationsRepository

private const val MAX_EXPANDED = 5

/**
 * Preview under an app on the home screen. Collapsed: newest notification on one line (+count).
 * Tap to expand: open, action buttons, inline reply (where the app offers RemoteInput) and dismiss.
 */
@Composable
fun NotificationPreview(
    group: AppNotifications,
    repo: NotificationsRepository,
    endAligned: Boolean,
    indent: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(group.packageName) { mutableStateOf(false) }
    val newest = group.items.first()
    val pad = if (endAligned) Modifier.padding(end = indent) else Modifier.padding(start = indent)
    val dim = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)

    Column(modifier.then(pad), horizontalAlignment = if (endAligned) Alignment.End else Alignment.Start) {
        if (!expanded) {
            val line = previewLine(newest)
            Text(
                text = if (group.items.size > 1) "$line  +${group.items.size - 1}" else line,
                style = MaterialTheme.typography.bodyMedium,
                color = dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { expanded = true }.padding(vertical = 2.dp),
            )
        } else {
            group.items.take(MAX_EXPANDED).forEach { NotificationRow(it, repo, endAligned) }
            Row {
                TextButton(onClick = { expanded = false }) { Text("Collapse") }
                if (group.items.size > 1 && group.items.any { it.clearable }) {
                    TextButton(onClick = { repo.dismissApp(group.packageName); expanded = false }) { Text("Clear all") }
                }
            }
        }
    }
}

private fun previewLine(n: NotificationItem): String = when {
    n.contentHidden -> "Sensitive content hidden"
    n.title.isNotBlank() && n.text.isNotBlank() -> "${n.title}: ${n.text}"
    else -> n.title.ifBlank { n.text }
}

@Composable
private fun NotificationRow(n: NotificationItem, repo: NotificationsRepository, endAligned: Boolean) {
    var replying by remember(n.key) { mutableStateOf(false) }
    var replyText by remember(n.key) { mutableStateOf("") }
    val replyAction = n.actions.firstOrNull { it.isReply }
    val dim = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)

    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalAlignment = if (endAligned) Alignment.End else Alignment.Start,
    ) {
        Column(Modifier.clickable { repo.open(n.key) }, horizontalAlignment = if (endAligned) Alignment.End else Alignment.Start) {
            if (n.contentHidden) {
                Text("Sensitive content hidden", style = MaterialTheme.typography.bodyMedium, color = dim)
            } else {
                if (n.title.isNotBlank()) Text(n.title, style = MaterialTheme.typography.titleSmall)
                if (n.text.isNotBlank()) Text(n.text, style = MaterialTheme.typography.bodyMedium, color = dim, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            Text(
                DateUtils.getRelativeTimeSpanString(n.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
                style = MaterialTheme.typography.labelSmall, color = dim,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            n.actions.filter { !it.isReply }.take(3).forEach { a ->
                TextButton(onClick = { repo.runAction(n.key, a.index) }) { Text(a.title, maxLines = 1) }
            }
            if (replyAction != null) TextButton(onClick = { replying = !replying }) { Text("Reply") }
            if (n.clearable) TextButton(onClick = { repo.dismiss(n.key) }) { Text("Dismiss") }
        }
        if (replying && replyAction != null) {
            fun send() {
                if (replyText.isNotBlank() && repo.reply(n.key, replyAction.index, replyText.trim())) {
                    replyText = ""
                    replying = false
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Reply") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                )
                TextButton(onClick = { send() }, enabled = replyText.isNotBlank()) { Text("Send") }
            }
        }
    }
}
