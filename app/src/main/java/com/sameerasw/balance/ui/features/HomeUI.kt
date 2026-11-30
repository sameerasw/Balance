package com.sameerasw.balance.ui.features

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.MonthSummary
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.LongPressFabBottomMargin
import com.sameerasw.balance.ui.components.LongPressFabHeight
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.RollingText
import com.sameerasw.balance.ui.components.SquiggleDivider
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.ColorUtil
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    nestedScrollConnection: NestedScrollConnection? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .then(if (nestedScrollConnection != null) Modifier.nestedScroll(nestedScrollConnection) else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(
            modifier =
                Modifier.height(
                    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp,
                ),
        )
        content()
        Spacer(
            modifier =
                Modifier.height(
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 150.dp,
                ),
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
fun HomeScreen(
    balanceCents: Long,
    monthSummaries: List<MonthSummary>,
    transactions: List<Transaction>,
    categories: List<Category>,
    showTime: Boolean,
    onTransactionLongClick: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val headerState = rememberPullTitleHeaderState(fromBottom = true)

    // Laid out like a chat: oldest at the top, newest just above the balance header at the bottom.
    ChatColumn(
        modifier = modifier,
        nestedScrollConnection = headerState.nestedScrollConnection,
    ) {
        if (transactions.isEmpty()) {
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_history_24,
                    title = stringResource(R.string.home_empty_title),
                    description = stringResource(R.string.home_empty_desc),
                    showToggle = false,
                )
            }
        }

        val categoriesById = categories.associateBy { it.id }
        val zone = ZoneId.systemDefault()
        // The list comes newest first; a chat reads oldest to newest downwards.
        val transactionsByMonth =
            transactions.asReversed().groupBy { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) }

        monthSummaries.forEachIndexed { index, summary ->
            val monthTransactions = transactionsByMonth[summary.month].orEmpty()
            if (monthTransactions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    var previousDay: LocalDate? = null
                    monthTransactions.forEach { transaction ->
                        // Like a chat app: a centered date chip before the first transaction of each day.
                        val day = Instant.ofEpochMilli(transaction.timestamp).atZone(zone).toLocalDate()
                        if (day != previousDay) {
                            DateChip(transaction.timestamp, topPadding = if (previousDay == null) 0.dp else 10.dp)
                            previousDay = day
                        }
                        TransactionBubble(
                            transaction = transaction,
                            category = transaction.categoryId?.let { categoriesById[it] },
                            showTime = showTime,
                            onLongClick = { onTransactionLongClick(transaction) },
                        )
                    }
                }
            }

            MonthTotals(monthInCents = summary.inCents, monthOutCents = summary.outCents)

            // The last month's closing balance is what the header below already shows.
            if (index < monthSummaries.lastIndex) {
                MonthEndBalance(summary)
            }
        }

        PullTitleHeader(
            title = FormatUtil.formatAmount(balanceCents),
            caption = stringResource(R.string.home_header_caption),
            state = headerState,
        )
    }
}

// A squiggle across the screen, then a month's money in (left, the deposit side) and money out
// (right, the withdrawal side).
@Composable
private fun MonthTotals(
    monthInCents: Long,
    monthOutCents: Long,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SquiggleDivider(bleed = 16.dp)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val style = MaterialTheme.typography.titleMedium.copy(fontFamily = GoogleSansFlexRounded)
            RollingText(
                text = "+" + FormatUtil.formatAmount(monthInCents),
                style = style,
                color = amountColor(isDeposit = true),
            )
            RollingText(
                text = "−" + FormatUtil.formatAmount(monthOutCents),
                style = style,
                color = amountColor(isDeposit = false),
            )
        }
    }
}

// The gap between two months, holding the balance as it stood when the earlier one ended.
@Composable
private fun MonthEndBalance(summary: MonthSummary) {
    val monthName =
        summary.month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.home_month_end_balance, monthName),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = FormatUtil.formatAmount(summary.endBalanceCents),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = GoogleSansFlexRounded),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

// Bottom-anchored scrolling column: it opens scrolled to the end, and content shorter than the
// screen sits at the bottom instead of the top.
@Composable
private fun ChatColumn(
    nestedScrollConnection: NestedScrollConnection,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Measured outside the scroll: inside it the height is unbounded.
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollConnection)
                    .verticalScroll(rememberScrollState(), reverseScrolling = true)
                    .heightIn(min = viewportHeight)
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Bottom),
        ) {
            Spacer(
                modifier =
                    Modifier.height(
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp,
                    ),
            )
            content()
            // The header's text is centered with empty space below it, so only part of the FAB's
            // height needs reserving for the balance to clear it.
            Spacer(
                modifier =
                    Modifier.height(
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                            LongPressFabBottomMargin + LongPressFabHeight - HEADER_BOTTOM_OVERLAP,
                    ),
            )
        }
    }
}

// Deposits sit on the left and withdrawals on the right, like the two sides of a conversation.
@Composable
fun TransactionBubble(
    transaction: Transaction,
    category: Category?,
    showTime: Boolean,
    onLongClick: () -> Unit,
) {
    val view = LocalView.current
    val editLabel = stringResource(R.string.action_edit)
    val isDeposit = transaction.type == TransactionType.DEPOSIT
    val amountColor = amountColor(isDeposit)
    val shape =
        if (isDeposit) {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
        } else {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
        }
    val textAlign = if (isDeposit) TextAlign.Start else TextAlign.End

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isDeposit) 0.dp else BUBBLE_OPPOSITE_INSET,
                    end = if (isDeposit) BUBBLE_OPPOSITE_INSET else 0.dp,
                ),
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (isDeposit) Alignment.Start else Alignment.End),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (isDeposit) TransactionAvatar(category)
        if (!isDeposit && showTime) TransactionTime(transaction.timestamp)

        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceBright,
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .clip(shape)
                    .combinedClickable(
                        onClickLabel = null,
                        onLongClickLabel = editLabel,
                        onLongClick = {
                            HapticUtil.performHeavyHaptic(view)
                            onLongClick()
                        },
                        hapticFeedbackEnabled = false,
                        onClick = {},
                    ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = if (isDeposit) Alignment.Start else Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Custom (nameless) types use the transaction's note as the title instead.
                val usesNoteAsTitle = category?.isCustom == true
                val title = if (usesNoteAsTitle) transaction.note else category?.name
                if (category != null && !title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = readablePastel(category.pastelColor),
                        maxLines = 1,
                    )
                }
                Text(
                    text = (if (isDeposit) "+" else "−") + FormatUtil.formatAmount(transaction.amountCents),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansFlexRounded),
                    color = amountColor,
                    maxLines = 1,
                )
                if (transaction.note.isNotBlank() && !usesNoteAsTitle) {
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = textAlign,
                    )
                }
            }
        }

        if (isDeposit && showTime) TransactionTime(transaction.timestamp)
        if (!isDeposit) TransactionAvatar(category)
    }
}

// Sits beside the bubble on the side away from the avatar, bottom-aligned like a chat timestamp.
@Composable
private fun TransactionTime(timestamp: Long) {
    Text(
        text = FormatUtil.formatTime(LocalContext.current, timestamp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.padding(bottom = 2.dp),
    )
}

@Composable
private fun DateChip(
    timestamp: Long,
    topPadding: Dp,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = topPadding, bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Text(
                text = FormatUtil.formatDate(timestamp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

// Like a group chat profile picture; rows without a type keep the space so bubbles stay aligned.
@Composable
private fun TransactionAvatar(category: Category?) {
    if (category != null) {
        CategoryIcon(category = category, size = AVATAR_SIZE)
    } else {
        Spacer(modifier = Modifier.size(AVATAR_SIZE))
    }
}

@Composable
private fun amountColor(isDeposit: Boolean): Color = readablePastel(if (isDeposit) PASTEL_GREEN else PASTEL_RED)

// Pastels read well on dark bubbles but are too faint on light ones, so a richer shade is used there.
@Composable
private fun readablePastel(pastel: Color): Color {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDarkSurface) pastel else ColorUtil.toRichColor(pastel)
}

private val PASTEL_GREEN = Color(0xFFA5D6A7)
private val PASTEL_RED = Color(0xFFEF9A9A)
private val AVATAR_SIZE = 36.dp

// How far the collapsed header may sit over the FAB: its text leaves about this much empty space below.
private val HEADER_BOTTOM_OVERLAP = 40.dp
private val BUBBLE_OPPOSITE_INSET = 16.dp
