package com.sameerasw.balance.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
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
    val customLabel = stringResource(R.string.category_custom)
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
        val image = category.imageModel
        // Letter tiles swap to the rich shade when picked; image tiles only get a border when picked.
        val container = if (isSelected && image == null) category.richColor else category.pastelColor
        val content = if (isSelected) category.pastelColor else category.richColor
        val shape = MaterialTheme.shapes.medium

        // The item must fill the slot the carousel lays out; maskClip then morphs it between
        // the large and small widths as it scrolls.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .maskClip(shape)
                    .background(container)
                    .then(
                        if (isSelected && image != null) {
                            Modifier.maskBorder(BorderStroke(3.dp, category.pastelColor), shape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable {
                        HapticUtil.performUIHaptic(view)
                        onCategorySelected(if (isSelected) null else category.id)
                    }.semantics {
                        contentDescription = if (category.isCustom) customLabel else category.name
                        selected = isSelected
                        role = Role.RadioButton
                    },
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                CategoryImage(model = image)
            } else {
                CategoryInitial(category = category, color = content)
            }
        }
    }
}
