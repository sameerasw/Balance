package com.sameerasw.balance.ui.sheets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.CategoryGroup
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.iconRes
import com.sameerasw.balance.ui.components.labelRes
import com.sameerasw.balance.ui.features.occurrenceKey
import com.sameerasw.balance.ui.features.scheduledOccurrenceKeys
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// One slice of the month's spending: a group, an ungrouped type, or transactions with no type.
private sealed interface SliceKey {
    data class Group(val group: CategoryGroup) : SliceKey

    data class Type(val category: Category) : SliceKey

    data object Other : SliceKey
}

private data class Slice(
    val key: SliceKey,
    val cents: Long,
)

// Where a month's money went, as a donut by group, with a list of the same slices under it. A picker
// at the bottom switches between all spending and subscriptions only.
@Composable
fun SummaryContent(
    transactions: List<Transaction>,
    categories: List<Category>,
    recurringRules: List<RecurringTransaction>,
) {
    val view = LocalView.current
    var month by remember { mutableStateOf(YearMonth.now()) }
    var subscriptionsOnly by rememberSaveable { mutableStateOf(false) }
    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val scheduledKeys = remember(recurringRules) { scheduledOccurrenceKeys(recurringRules) }

    val slices =
        remember(transactions, categoriesById, scheduledKeys, month, subscriptionsOnly) {
            val zone = ZoneId.systemDefault()
            transactions
                .asSequence()
                .filter { it.type == TransactionType.WITHDRAWAL }
                .filter { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) == month }
                .filter { !subscriptionsOnly || it.occurrenceKey() in scheduledKeys }
                .groupBy { transaction ->
                    val category = transaction.categoryId?.let { categoriesById[it] }
                    val group = category?.group
                    when {
                        group != null -> SliceKey.Group(group)
                        category != null -> SliceKey.Type(category)
                        else -> SliceKey.Other
                    }
                }.map { (key, items) -> Slice(key, items.sumOf { it.amountCents }) }
                .sortedByDescending { it.cents }
        }
    val total = slices.sumOf { it.cents }
    val palette = slicePalette()

    Column(
        modifier =
            Modifier
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    month = month.minusMonths(1)
                },
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_chevron_backward_24),
                    contentDescription = stringResource(R.string.summary_previous_month),
                )
            }
            Text(
                text = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            IconButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    month = month.plusMonths(1)
                },
                enabled = month < YearMonth.now(),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_chevron_forward_24),
                    contentDescription = stringResource(R.string.summary_next_month),
                )
            }
        }

        Box(contentAlignment = Alignment.Center) {
            SpendingDonut(
                slices = slices,
                colors = palette,
                modifier = Modifier.size(DONUT_SIZE),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = FormatUtil.formatAmount(total),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansFlexRounded),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.summary_spent),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (slices.isEmpty()) {
            Text(
                text = stringResource(R.string.summary_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slices.forEachIndexed { index, slice ->
                    SliceRow(slice = slice, color = palette[index % palette.size], total = total)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            ToggleButton(
                checked = !subscriptionsOnly,
                onCheckedChange = {
                    HapticUtil.performUIHaptic(view)
                    subscriptionsOnly = false
                },
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            ) {
                Text(stringResource(R.string.summary_all))
            }
            ToggleButton(
                checked = subscriptionsOnly,
                onCheckedChange = {
                    HapticUtil.performUIHaptic(view)
                    subscriptionsOnly = true
                },
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            ) {
                Text(stringResource(R.string.summary_subscriptions))
            }
        }
    }
}

// Theme colours only, ordered so neighbouring slices contrast.
@Composable
private fun slicePalette(): List<Color> {
    val scheme = MaterialTheme.colorScheme
    return listOf(
        scheme.primary,
        scheme.tertiary,
        scheme.secondary,
        scheme.error,
        scheme.primaryContainer,
        scheme.tertiaryContainer,
        scheme.secondaryContainer,
        scheme.inversePrimary,
        scheme.outline,
    )
}

// A donut with a small gap between slices. It sweeps in whenever the data changes.
@Composable
private fun SpendingDonut(
    slices: List<Slice>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessVeryLow))
    }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val total = slices.sumOf { it.cents }.toFloat()

    Canvas(modifier = modifier) {
        val stroke = DONUT_STROKE.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(track, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        if (total <= 0f) return@Canvas
        // Round caps reach past each end, so the gap leaves room for them.
        val gapDegrees = if (slices.size > 1) (stroke / (arcSize.width / 2)) * (180f / Math.PI.toFloat()) else 0f
        var start = -90f
        slices.forEachIndexed { index, slice ->
            val sweep = slice.cents / total * 360f * progress.value
            val drawn = (sweep - gapDegrees).coerceAtLeast(0.1f)
            drawArc(
                color = colors[index % colors.size],
                startAngle = start + gapDegrees / 2,
                sweepAngle = drawn,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            start += sweep
        }
    }
}

@Composable
private fun SliceRow(
    slice: Slice,
    color: Color,
    total: Long,
) {
    val label =
        when (val key = slice.key) {
            is SliceKey.Group -> stringResource(key.group.labelRes)
            is SliceKey.Type -> if (key.category.isCustom) stringResource(R.string.category_custom) else key.category.name
            SliceKey.Other -> stringResource(R.string.summary_ungrouped)
        }
    val percent = if (total > 0) (slice.cents * 100f / total) else 0f

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(10.dp)
                    .background(color, CircleShape),
        )
        when (val key = slice.key) {
            is SliceKey.Group ->
                Icon(
                    painter = painterResource(id = key.group.iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            is SliceKey.Type -> CategoryIcon(category = key.category, size = 24.dp)
            SliceKey.Other -> Box(modifier = Modifier.size(24.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "%.0f%%".format(percent),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = FormatUtil.formatAmount(slice.cents),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = GoogleSansFlexRounded),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private val DONUT_SIZE = 200.dp
private val DONUT_STROKE = 28.dp
