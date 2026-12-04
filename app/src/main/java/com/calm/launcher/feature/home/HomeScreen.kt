package com.calm.launcher.feature.home

import android.appwidget.AppWidgetHostView
import android.os.Bundle
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.calm.launcher.core.common.swipeGestures
import com.calm.launcher.core.designsystem.AppItem
import com.calm.launcher.core.designsystem.ClockHeader
import com.calm.launcher.core.designsystem.SearchPill
import com.calm.launcher.core.designsystem.SectionLabel
import com.calm.launcher.data.widgets.WidgetHostManager
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.GestureAction
import com.calm.launcher.domain.model.HomeAlignment
import com.calm.launcher.domain.model.HomeVertical
import com.calm.launcher.domain.model.WidgetPlacement
import com.calm.launcher.feature.notifications.NotificationPreview

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onAction: (GestureAction) -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    val sections = state.sections
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { s.sensitivity.thresholdDp.dp.toPx() }
    val edgeGuardPx = with(density) { 32.dp.toPx() }

    val endAligned = s.homeAlignment == HomeAlignment.END
    val hAlign = when (s.homeAlignment) {
        HomeAlignment.START -> Alignment.Start
        HomeAlignment.CENTER -> Alignment.CenterHorizontally
        HomeAlignment.END -> Alignment.End
    }
    val vAlign = when (s.homeVertical) {
        HomeVertical.TOP -> Alignment.Top
        HomeVertical.CENTER -> Alignment.CenterVertically
        HomeVertical.BOTTOM -> Alignment.Bottom
    }

    @Composable
    fun AppWithPreview(e: AppEntry, pinned: Boolean) {
        Column(horizontalAlignment = hAlign) {
            AppItem(
                entry = e, actions = viewModel.actions, isPinned = pinned, allowReorder = pinned,
                iconSize = s.iconSizeDp.dp, showLabel = s.showLabels, endAligned = endAligned,
            )
            state.notifications[e.packageName]?.let { group ->
                NotificationPreview(group, viewModel.notificationsRepo, endAligned, indent = s.iconSizeDp.dp + 24.dp)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .swipeGestures(
                thresholdPx = thresholdPx,
                canSwipeUp = { !listState.canScrollForward },
                canSwipeDown = { !listState.canScrollBackward },
                onSwipeUp = { onAction(s.swipeUp) },
                onSwipeDown = { onAction(s.swipeDown) },
                onSwipeLeft = { onAction(s.swipeLeft) },
                onSwipeRight = { onAction(s.swipeRight) },
                edgeGuardPx = edgeGuardPx,
            )
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = {
                    if (s.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAction(GestureAction.SETTINGS)
                },
                onDoubleClick = { onAction(s.doubleTap) },
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 28.dp, vertical = 12.dp),
        ) {
            if (s.showClock) {
                ClockHeader(alignment = hAlign, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(s.itemSpacingDp.dp, vAlign),
                horizontalAlignment = hAlign,
            ) {
                items(state.widgets, key = { "w:" + it.appWidgetId }) { w ->
                    HostedWidget(viewModel.widgetHost, w)
                }
                items(sections.pinned, key = { "p:" + it.packageName }) { AppWithPreview(it, pinned = true) }
                if (sections.frequent.isNotEmpty()) {
                    item(key = "h:frequent") { SectionLabel("Frequent") }
                    items(sections.frequent, key = { "f:" + it.packageName }) { AppWithPreview(it, pinned = false) }
                }
                if (sections.recent.isNotEmpty()) {
                    item(key = "h:recent") { SectionLabel("Recent") }
                    items(sections.recent, key = { "r:" + it.packageName }) { AppWithPreview(it, pinned = false) }
                }
                if (state.loaded && state.widgets.isEmpty() && sections.pinned.isEmpty() && sections.frequent.isEmpty() && sections.recent.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            "Swipe up for all apps. Long-press an app to pin it here.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        )
                    }
                }
            }
            if (s.showSearchPill) {
                SearchPill("Search", onClick = onOpenSearch, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
            }
        }
    }
}

@Composable
fun HostedWidget(manager: WidgetHostManager, placement: WidgetPlacement, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().height(placement.heightDp.dp)) {
        val widthDp = maxWidth.value.toInt()
        val heightDp = placement.heightDp
        AndroidView(
            factory = { ctx -> manager.createView(ctx, placement.appWidgetId) ?: View(ctx) },
            update = { v -> (v as? AppWidgetHostView)?.updateAppWidgetSize(Bundle.EMPTY, widthDp, heightDp, widthDp, heightDp) },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
