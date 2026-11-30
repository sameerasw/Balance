package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.utils.HapticUtil
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

// Drag-to-reorder list for one side's types, based on Essentials' favorites reorder sheet.
// Moves are kept locally and saved when each drag ends, rather than writing on every step.
@Composable
fun ReorderCategoriesSheet(
    title: String,
    categories: List<Category>,
    onReorder: (List<Long>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val view = LocalView.current
    val items = remember { mutableStateListOf<Category>().apply { addAll(categories) } }
    val listState = rememberLazyListState()
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            items.add(to.index, items.removeAt(from.index))
            HapticUtil.performLightHaptic(view)
        }
    val customLabel = stringResource(R.string.category_custom)
    val dragLabel = stringResource(R.string.category_drag_to_reorder)

    BalanceBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 16.dp),
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(items, key = { it.id }) { category ->
                    ReorderableItem(reorderState, key = category.id) { isDragging ->
                        ListItem(
                            colors =
                                ListItemDefaults.colors(
                                    containerColor =
                                        if (isDragging) {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        } else {
                                            MaterialTheme.colorScheme.surfaceBright
                                        },
                                ),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp)),
                            leadingContent = { CategoryIcon(category = category) },
                            content = {
                                Text(
                                    text = if (category.isCustom) customLabel else category.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            trailingContent = {
                                IconButton(
                                    onClick = {},
                                    modifier =
                                        Modifier.draggableHandle(
                                            onDragStarted = { HapticUtil.performVirtualKeyHaptic(view) },
                                            onDragStopped = {
                                                HapticUtil.performVirtualKeyHaptic(view)
                                                onReorder(items.map { it.id })
                                            },
                                        ),
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.rounded_drag_handle_24),
                                        contentDescription = dragLabel,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
