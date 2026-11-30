package com.sameerasw.balance.ui.features

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.utils.HapticUtil

@Composable
fun CategoryList(
    categories: List<Category>,
    onCategoryClick: (Category) -> Unit,
    onAddClick: () -> Unit,
    onReorderClick: () -> Unit,
) {
    RoundedCardContainer {
        categories.forEach { category ->
            CategoryRow(
                title = if (category.isCustom) stringResource(R.string.category_custom) else category.name,
                onClick = { onCategoryClick(category) },
                leading = { CategoryIcon(category = category) },
            )
        }
        CategoryRow(
            title = stringResource(R.string.category_add),
            onClick = onAddClick,
            leading = {
                RowIcon(R.drawable.rounded_add_24)
            },
        )
        if (categories.size > 1) {
            CategoryRow(
                title = stringResource(R.string.category_reorder),
                onClick = onReorderClick,
                leading = { RowIcon(R.drawable.rounded_drag_handle_24) },
            )
        }
    }
}

@Composable
private fun RowIcon(iconRes: Int) {
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun CategoryRow(
    title: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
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
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
    )
}
