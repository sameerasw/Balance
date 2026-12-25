package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.ui.segmentShape
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.balance.widget.SummaryPage
import com.sameerasw.balance.widget.WidgetPages
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun WidgetPagesSheet(
    pages: WidgetPages,
    onChange: (WidgetPages) -> Unit,
    onDismissRequest: () -> Unit,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
) {
    val view = LocalView.current
    val listState = rememberLazyListState()
    // The pages in order, with a null where the hidden ones start
    val entries = remember { mutableStateListOf<SummaryPage?>().apply { addAll(pages.visible + null + pages.hidden) } }
    val divider = entries.indexOf(null)
    val visible = entries.subList(0, divider).filterNotNull()
    val hidden = entries.subList(divider + 1, entries.size).filterNotNull()

    val commit = {
        // The widget needs at least one page
        if (entries.first() == null) entries.add(1, entries.removeAt(0))
        val index = entries.indexOf(null)
        onChange(
            WidgetPages(
                visible = entries.subList(0, index).filterNotNull(),
                hidden = entries.subList(index + 1, entries.size).filterNotNull(),
            ),
        )
    }
    val toggle: (SummaryPage) -> Unit = { page ->
        HapticUtil.performVirtualKeyHaptic(view)
        val wasVisible = entries.indexOf(page) < entries.indexOf(null)
        entries.remove(page)
        entries.add(entries.indexOf(null) + if (wasVisible) 1 else 0, page)
        commit()
    }
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            entries.add(to.index, entries.removeAt(from.index))
            HapticUtil.performScrollTickHaptic(view)
        }

    BalanceBottomSheet(onDismissRequest = onDismissRequest, scrimColor = scrimColor) {
        Text(
            text = stringResource(R.string.widget_pages_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 24.dp, bottom = 16.dp),
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(entries, key = { it?.name ?: DIVIDER_KEY }) { page ->
                ReorderableItem(reorderState, key = page?.name ?: DIVIDER_KEY) { isDragging ->
                    if (page == null) {
                        HiddenHeader(isEmpty = hidden.isEmpty())
                    } else {
                        val isVisible = page in visible
                        PageRow(
                            page = page,
                            isVisible = isVisible,
                            isDragging = isDragging,
                            canToggle = !isVisible || visible.size > 1,
                            shape =
                                when {
                                    isDragging -> RoundedCornerShape(24.dp)
                                    isVisible -> segmentShape(visible.indexOf(page), visible.size)
                                    else -> segmentShape(hidden.indexOf(page), hidden.size)
                                },
                            onToggle = { toggle(page) },
                            onDragStopped = commit,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HiddenHeader(isEmpty: Boolean) {
    Column {
        Text(
            text = stringResource(R.string.widget_pages_hidden),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, top = 22.dp, bottom = 8.dp),
        )
        if (isEmpty) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                        .padding(horizontal = 24.dp, vertical = 28.dp),
            ) {
                Text(
                    text = stringResource(R.string.widget_pages_hidden_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ReorderableCollectionItemScope.PageRow(
    page: SummaryPage,
    isVisible: Boolean,
    isDragging: Boolean,
    canToggle: Boolean,
    shape: Shape,
    onToggle: () -> Unit,
    onDragStopped: () -> Unit,
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    ListItem(
        colors = ListItemDefaults.colors(containerColor = if (isDragging) colors.surfaceContainerHighest else colors.surfaceBright),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape),
        leadingContent = {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(40.dp)
                        .background(if (isVisible) colors.primaryContainer else colors.surfaceContainerHighest, CircleShape),
            ) {
                Icon(
                    painter = painterResource(id = page.iconRes),
                    contentDescription = null,
                    tint = if (isVisible) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        headlineContent = {
            Text(
                text = stringResource(page.titleRes),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isVisible) colors.onSurface else colors.onSurfaceVariant,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggle, enabled = canToggle) {
                    Icon(
                        painter = painterResource(id = if (isVisible) R.drawable.rounded_visibility_24 else R.drawable.rounded_visibility_off_24),
                        contentDescription = stringResource(if (isVisible) R.string.widget_pages_hide else R.string.widget_pages_show),
                    )
                }
                IconButton(
                    onClick = {},
                    modifier =
                        Modifier.draggableHandle(
                            onDragStarted = { HapticUtil.performVirtualKeyHaptic(view) },
                            onDragStopped = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onDragStopped()
                            },
                        ),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_drag_handle_24),
                        contentDescription = stringResource(R.string.category_drag_to_reorder),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

private const val DIVIDER_KEY = "hidden_divider"
