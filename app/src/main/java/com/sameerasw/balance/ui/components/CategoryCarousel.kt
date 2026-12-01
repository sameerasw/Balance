package com.sameerasw.balance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.CategoryGroup
import com.sameerasw.balance.utils.HapticUtil

private sealed interface CarouselTile {
    data class Type(val category: Category) : CarouselTile

    data class Group(val group: CategoryGroup, val members: List<Category>) : CarouselTile

    data object Back : CarouselTile
}

// Icon-only Material carousel for picking a transaction type; tapping the selected one clears it.
// Ungrouped types come first, then one tile per group; tapping a group swaps the carousel to that
// group's types, with a back tile in front to return.
@Composable
fun CategoryCarousel(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onCategorySelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val customLabel = stringResource(R.string.category_custom)
    val backLabel = stringResource(R.string.category_group_back)
    // Opens on the group holding the current pick, so it's visible straight away.
    var openGroup by remember {
        val pickedGroup = categories.firstOrNull { it.id == selectedCategoryId }?.group
        mutableStateOf(pickedGroup?.takeIf { group -> categories.count { it.group == group } > 1 })
    }
    fun tilesFor(group: CategoryGroup?): List<CarouselTile> =
            if (group != null) {
                listOf(CarouselTile.Back) + categories.filter { it.group == group }.map { CarouselTile.Type(it) }
            } else {
                categories.filter { it.group == null }.map { CarouselTile.Type(it) } +
                    categories
                        .mapNotNull { category -> category.group?.let { it to category } }
                        .groupBy({ it.first }, { it.second })
                        // A group holding a single type would just be an extra tap; show the type itself.
                        .map { (group, members) ->
                            if (members.size == 1) CarouselTile.Type(members.single()) else CarouselTile.Group(group, members)
                        }
            }
    val shape = MaterialTheme.shapes.medium

    // A fresh carousel per level, so each starts scrolled to its beginning. Opening a group slides
    // its types in from the end; going back slides the top level in from the start.
    AnimatedContent(
        targetState = openGroup,
        transitionSpec = {
            val forward = targetState != null
            (slideInHorizontally { width -> if (forward) width / 3 else -width / 3 } + fadeIn()) togetherWith
                (slideOutHorizontally { width -> if (forward) -width / 3 else width / 3 } + fadeOut())
        },
        label = "category_carousel_level",
    ) { level ->
        val tiles = remember(categories, level) { tilesFor(level) }
        val tileCount by rememberUpdatedState(tiles.size)
        val state = rememberCarouselState { tileCount }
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
            // The item must fill the slot the carousel lays out; maskClip then morphs it between
            // the large and small widths as it scrolls.
            val tileModifier =
                Modifier
                    .fillMaxSize()
                    .maskClip(shape)
            when (val tile = tiles.getOrNull(index)) {
                null -> Unit

                is CarouselTile.Back ->
                    Box(
                        modifier =
                            tileModifier
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable {
                                    HapticUtil.performUIHaptic(view)
                                    openGroup = null
                                }.semantics {
                                    contentDescription = backLabel
                                    role = Role.Button
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_arrow_back_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                is CarouselTile.Group -> {
                    val group = tile.group
                    val groupLabel = stringResource(group.labelRes)
                    val holdsPick = tile.members.any { it.id == selectedCategoryId }
                    // The group's icon on a tonal tile, filled with primary when it holds the pick.
                    Box(
                        modifier =
                            tileModifier
                                .background(
                                    if (holdsPick) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                )
                                .clickable {
                                    HapticUtil.performUIHaptic(view)
                                    openGroup = group
                                }.semantics {
                                    contentDescription = groupLabel
                                    role = Role.Button
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = group.iconRes),
                            contentDescription = null,
                            tint =
                                if (holdsPick) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                is CarouselTile.Type -> {
                    val category = tile.category
                    val isSelected = category.id == selectedCategoryId
                    val image = category.imageModel
                    // Letter tiles swap to the rich shade when picked; image tiles only get a border when picked.
                    val container = if (isSelected && image == null) category.richColor else category.pastelColor
                    val content = if (isSelected) category.pastelColor else category.richColor
                    Box(
                        modifier =
                            tileModifier
                                .background(container)
                                .then(
                                    if (isSelected && image != null) {
                                        Modifier.maskBorder(BorderStroke(3.dp, category.pastelColor), shape)
                                    } else {
                                        Modifier
                                    },
                                ).clickable {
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
        }
    }
}
