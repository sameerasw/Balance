package com.sameerasw.balance.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.CategoryGroup
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.iconRes
import com.sameerasw.balance.ui.components.labelRes
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.components.richColor
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.utils.HapticUtil
import sh.calvin.reorderable.ReorderableColumn

// One side's types, reorderable in place by the grip on each row; the order is saved on drop.
@Composable
fun CategoryList(
    categories: List<Category>,
    onCategoryClick: (Category) -> Unit,
    onAddClick: () -> Unit,
    onReorder: (List<Long>) -> Unit,
) {
    val view = LocalView.current
    // Local copy so rows move while dragging without writing to Room on every step; reset whenever
    // the saved list changes.
    var ordered by remember(categories) { mutableStateOf(categories) }
    val customLabel = stringResource(R.string.category_custom)
    val dragLabel = stringResource(R.string.category_drag_to_reorder)

    RoundedCardContainer {
        ReorderableColumn(
            list = ordered,
            onSettle = { from, to ->
                ordered = ordered.toMutableList().apply { add(to, removeAt(from)) }
                onReorder(ordered.map { it.id })
            },
            onMove = { HapticUtil.performLightHaptic(view) },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) { _, category, isDragging ->
            key(category.id) {
                ReorderableItem {
                    CategoryRow(
                        title = if (category.isCustom) customLabel else category.name,
                        onClick = { onCategoryClick(category) },
                        leading = { CategoryIcon(category = category) },
                        isDragging = isDragging,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            category.group?.let { group -> GroupBadge(group) }
                            IconButton(
                                onClick = {},
                                modifier =
                                    Modifier.draggableHandle(
                                        onDragStarted = { HapticUtil.performVirtualKeyHaptic(view) },
                                        onDragStopped = { HapticUtil.performVirtualKeyHaptic(view) },
                                    ),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_drag_handle_24),
                                    contentDescription = dragLabel,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            }
                        },
                    )
                }
            }
        }
        CategoryRow(
            title = stringResource(R.string.category_add),
            onClick = onAddClick,
            leading = {
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_add_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )
    }
}

@Composable
private fun CategoryRow(
    title: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    isDragging: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val view = LocalView.current
    ListItem(
        onClick = {
            HapticUtil.performVirtualKeyHaptic(view)
            onClick()
        },
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = leading,
        trailingContent = trailing,
        colors =
            ListItemDefaults.colors(
                containerColor =
                    if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceBright,
            ),
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
    )
}

// The type's group as a small icon in the group's colours.
@Composable
private fun GroupBadge(group: CategoryGroup) {
    Box(
        modifier =
            Modifier
                .size(28.dp)
                .background(group.richColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = group.iconRes),
            contentDescription = stringResource(group.labelRes),
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
    }
}
