package com.sameerasw.balance.ui.features

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.sponsors.ui.SponsorsSettings
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.sheets.CategorySheet
import com.sameerasw.balance.viewmodels.MainViewModel

enum class SettingsDetail(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    DEPOSIT_TYPES(R.string.settings_section_deposit_types, R.drawable.rounded_add_24),
    WITHDRAWAL_TYPES(R.string.settings_section_withdrawal_types, R.drawable.rounded_remove_24),
    REPEATING(R.string.settings_section_repeating, R.drawable.rounded_repeat_24),
    GITHUB_SPONSORS(R.string.sponsors_title, R.drawable.brand_github),
}

@Composable
fun SettingsDetailScreen(
    detail: SettingsDetail,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    // Wait for the lists so the page doesn't lay out empty first.
    val areCategoriesLoaded by viewModel.areCategoriesLoaded
    AnimatedVisibility(visible = areCategoriesLoaded, enter = fadeIn()) {
        SettingsPage(title = stringResource(detail.titleRes), modifier = modifier) {
            when (detail) {
                SettingsDetail.DEPOSIT_TYPES -> CategoryTypes(TransactionType.DEPOSIT, viewModel)
                SettingsDetail.WITHDRAWAL_TYPES -> CategoryTypes(TransactionType.WITHDRAWAL, viewModel)
                SettingsDetail.REPEATING -> RepeatingRules(viewModel)
                SettingsDetail.GITHUB_SPONSORS -> SponsorsSettings(viewModel.isDeveloperModeEnabled.value)
            }
        }
    }
}

@Composable
private fun CategoryTypes(
    type: TransactionType,
    viewModel: MainViewModel,
) {
    val categories by viewModel.categories
    var sheetTarget by remember { mutableStateOf<CategorySheetTarget?>(null) }

    CategoryList(
        categories = categories.filter { it.type == type },
        onCategoryClick = { sheetTarget = CategorySheetTarget(it) },
        onAddClick = { sheetTarget = CategorySheetTarget(null) },
        onReorder = viewModel::reorderCategories,
    )

    sheetTarget?.let { target ->
        key(target) {
            CategorySheet(
                category = target.category,
                defaultType = type,
                onDismissRequest = { sheetTarget = null },
                onSave = viewModel::saveCategory,
                onDelete = viewModel::deleteCategory,
            )
        }
    }
}

@Composable
private fun RepeatingRules(viewModel: MainViewModel) {
    val categories by viewModel.categories
    val rules by viewModel.recurringRules
    val activeRules = rules.filterNot { it.isStopped }
    if (activeRules.isEmpty()) {
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_repeat_24,
                title = stringResource(R.string.settings_repeating_empty),
                showToggle = false,
            )
        }
    } else {
        RecurringList(rules = activeRules, categories = categories, onStop = viewModel::stopRecurringRule)
    }
}

// category is null when adding a new one
private data class CategorySheetTarget(
    val category: Category?,
)
