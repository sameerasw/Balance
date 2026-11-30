package com.sameerasw.balance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.utils.HapticUtil

// Icon-only Material carousel for picking a transaction type; tapping the selected one clears it.
@Composable
fun CategoryCarousel(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onCategorySelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val state = rememberCarouselState { categories.size }

    HorizontalMultiBrowseCarousel(
        state = state,
        preferredItemWidth = 72.dp,
        minSmallItemWidth = 24.dp,
        maxSmallItemWidth = 36.dp,
        itemSpacing = 6.dp,
        contentPadding = PaddingValues(horizontal = 0.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .height(72.dp),
    ) { index ->
        val category = categories[index]
        val isSelected = category.id == selectedCategoryId
        // Selected tiles swap to the rich shade so the pick stands out among the pastels.
        val container = if (isSelected) category.richColor else category.pastelColor
        val content = if (isSelected) category.pastelColor else category.richColor

        // The item must fill the slot the carousel lays out; maskClip then morphs it between
        // the large and small widths as it scrolls.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .maskClip(MaterialTheme.shapes.medium)
                    .background(container)
                    .clickable {
                        HapticUtil.performUIHaptic(view)
                        onCategorySelected(if (isSelected) null else category.id)
                    }.semantics {
                        contentDescription = category.name
                        selected = isSelected
                        role = Role.RadioButton
                    },
            contentAlignment = Alignment.Center,
        ) {
            CategoryInitial(category = category, color = content)
        }
    }
}
