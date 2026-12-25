package com.sameerasw.balance.ui.features

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.CategoryGroup
import com.sameerasw.balance.domain.model.MonthSummary
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.RepeatFrequency
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.PayoutMatcher
import com.sameerasw.balance.gumroad.data.PayoutSource
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.gumroad.ui.GumroadIcon
import com.sameerasw.balance.gumroad.ui.glyphRes
import com.sameerasw.balance.gumroad.ui.statusRes
import com.sameerasw.balance.gumroad.ui.titleRes
import com.sameerasw.balance.ui.components.ActivityCalendarCard
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.DayFlow
import com.sameerasw.balance.ui.components.MorphOverlay
import com.sameerasw.balance.ui.components.MorphSource
import com.sameerasw.balance.ui.components.PagerToolbarBottomMargin
import com.sameerasw.balance.ui.components.PagerToolbarHeight
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.RollingText
import com.sameerasw.balance.ui.components.SquiggleDivider
import com.sameerasw.balance.ui.components.iconRes
import com.sameerasw.balance.ui.components.labelRes
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.components.richColor
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.sheets.LocalSheetAnimatedVisibilityScope
import com.sameerasw.balance.ui.sheets.SharedAmount
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget
import com.sameerasw.balance.ui.sheets.avatarSurfaceKey
import com.sameerasw.balance.ui.sheets.categoryHistoryTarget
import com.sameerasw.balance.ui.sheets.labelRes
import com.sameerasw.balance.ui.sheets.payoutKeyPrefix
import com.sameerasw.balance.ui.sheets.payoutSurfaceKey
import com.sameerasw.balance.ui.sheets.ruleKeyPrefix
import com.sameerasw.balance.ui.sheets.sharedKeyPrefix
import com.sameerasw.balance.ui.sheets.sheetRuleSurfaceKey
import com.sameerasw.balance.ui.sheets.sheetSharedContainer
import com.sameerasw.balance.ui.sheets.sheetSurfaceKey
import com.sameerasw.balance.ui.sheets.shows
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.ui.theme.readablePastel
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop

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
    suggestions: List<RecurringTransaction>,
    payouts: List<GumroadPayout>,
    recurringRules: List<RecurringTransaction>,
    categories: List<Category>,
    showTime: Boolean,
    sheetTransition: Transition<TransactionSheetTarget?>?,
    onTransactionClick: (Transaction) -> Unit,
    onTransactionLongClick: (Transaction) -> Unit,
    onSuggestionClick: (RecurringTransaction) -> Unit,
    onPayoutClick: (GumroadPayout) -> Unit,
    onAvatarClick: (Transaction) -> Unit,
    isSubscriptionsView: Boolean,
    // Null when not searching; otherwise the text typed so far (empty right after opening search).
    searchQuery: String?,
    onSearchQueryChange: (String) -> Unit,
    subscriptionFrequency: RepeatFrequency,
    onSubscriptionFrequencyChange: (RepeatFrequency) -> Unit,
    onDatePickerOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val headerState = rememberPullTitleHeaderState(fromBottom = true)
    val categoriesById = categories.associateBy { it.id }
    val payoutCategories =
        remember(categories, transactions) {
            PayoutSource.entries.associateWith { PayoutMatcher.categoryFor(categories, transactions, it) }
        }
    val scheduledOccurrences = remember(recurringRules) { scheduledOccurrenceKeys(recurringRules) }
    // Picked suggestions become chips at the start of the search box; stacked chips add their results
    // together. Each remembers the text typed before it was picked, so erasing it brings that back.
    var searchTokens by remember { mutableStateOf(emptyList<Pair<SearchSuggestion, String>>()) }
    LaunchedEffect(searchQuery == null) {
        if (searchQuery == null) searchTokens = emptyList()
    }
    val pickedTokens = searchTokens.map { it.first }
    // Months from this one on start expanded, earlier ones collapsed; this holds the exceptions.
    var toggledMonths by rememberSaveable { mutableStateOf(emptySet<YearMonth>()) }
    val isMonthExpanded: (YearMonth) -> Boolean = { month -> (month >= YearMonth.now()) != (month in toggledMonths) }
    var pendingJumpDate by remember { mutableStateOf<LocalDate?>(null) }
    val toggleMonth: (YearMonth) -> Unit = { month ->
        HapticUtil.performUIHaptic(view)
        toggledMonths = if (month in toggledMonths) toggledMonths - month else toggledMonths + month
    }
    val entries =
        remember(transactions, monthSummaries, suggestions, payouts, recurringRules, isSubscriptionsView, subscriptionFrequency, searchQuery, searchTokens, categories, toggledMonths) {
            if (searchQuery != null) {
                buildSearchEntries(transactions, categories, searchQuery, pickedTokens)
            } else if (isSubscriptionsView) {
                buildSubscriptionEntries(transactions, recurringRules, suggestions, subscriptionFrequency)
            } else {
                buildChatEntries(transactions, monthSummaries, suggestions, payouts, isMonthExpanded = isMonthExpanded)
            }
        }
    // Money moved each day, for tinting the jump-to-date calendar.
    val dailyTotals =
        remember(transactions) {
            val zone = ZoneId.systemDefault()
            transactions
                .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
                .mapValues { (_, dayTransactions) ->
                    DayFlow(
                        inCents = dayTransactions.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amountCents },
                        outCents = dayTransactions.filter { it.type == TransactionType.WITHDRAWAL }.sumOf { it.amountCents },
                    )
                }
        }
    val listState = rememberLazyListState()
    // A faint tick each time a row scrolls past.
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .drop(1)
            .collect { if (listState.isScrollInProgress) HapticUtil.performScrollTickHaptic(view) }
    }
    val scope = rememberCoroutineScope()
    val headerMode =
        when {
            searchQuery != null -> HeaderMode.SEARCH
            isSubscriptionsView -> HeaderMode.SUBSCRIPTIONS
            else -> HeaderMode.BALANCE
        }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleResumeEffect(Unit) {
        now = System.currentTimeMillis()
        onPauseOrDispose {}
    }
    // Entries further ahead than the next upcoming one. They start out hidden below the balance, which stays
    // pinned while scrolling through them and only moves with the list once past the next upcoming entry.
    val laterCount =
        remember(entries, now, headerMode) {
            if (headerMode == HeaderMode.BALANCE) entries.lastIndex - lastEntryShownAtRest(entries, now) else 0
        }
    val nowIndex = laterCount + 1
    val density = LocalDensity.current
    val headerHeightPx = { with(density) { (headerState.height + BLOCK_GAP).roundToPx() } }
    val headerShift = {
        val nowItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == nowIndex }
        when {
            nowItem != null -> (headerHeightPx() - nowItem.offset).coerceAtLeast(0)
            listState.firstVisibleItemIndex > nowIndex -> listState.layoutInfo.viewportSize.height
            else -> 0
        }
    }
    val isAtRest by rememberUpdatedState {
        if (laterCount == 0) {
            !listState.canScrollBackward
        } else {
            val nowItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == nowIndex }
            nowItem != null && abs(nowItem.offset - headerHeightPx()) <= with(density) { REST_TOLERANCE.roundToPx() }
        }
    }
    // Until scrolled away, the list stays at now as entries load and change.
    var followsNow by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .drop(1)
            .collect { isScrolling -> if (!isScrolling) followsNow = isAtRest() }
    }
    DisposableEffect(entries, laterCount, headerMode) {
        if (followsNow && !listState.isScrollInProgress) {
            if (laterCount > 0) listState.requestScrollToItem(nowIndex, -headerHeightPx()) else listState.requestScrollToItem(0)
        }
        onDispose {}
    }
    LaunchedEffect(pendingJumpDate, entries) {
        val target = pendingJumpDate ?: return@LaunchedEffect
        pendingJumpDate = null
        val index = indexOfClosestDay(entries, target)
        if (index != null) listState.animateScrollToItem(index, if (index < nowIndex) -headerHeightPx() else 0)
    }
    // The tapped chip's day while the jump-to-date picker is open; the chip morphs into the picker.
    var jumpFrom by remember { mutableStateOf<LocalDate?>(null) }
    val currentOnDatePickerOpenChange by rememberUpdatedState(onDatePickerOpenChange)
    LaunchedEffect(jumpFrom != null) { currentOnDatePickerOpenChange(jumpFrom != null) }
    val jumpTransition = updateTransition(jumpFrom, label = "jump_to_date")
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    // The header's text is centered with empty space below it, so only part of the FAB's height
    // needs reserving for the balance to clear it.
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // While searching, the search bar stays pinned at the bottom: just above the floating buttons, or
    // just above the keyboard once it's open, following it as it slides.
    val keyboardHeight = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val searchBarBottom =
        maxOf(
            keyboardHeight + SEARCH_BAR_GAP,
            navigationBarHeight + PagerToolbarBottomMargin + PagerToolbarHeight + SEARCH_BAR_GAP,
        )
    val bottomInset =
        if (searchQuery != null) {
            searchBarBottom + SEARCH_BAR_HEIGHT + SEARCH_BAR_GAP
        } else {
            navigationBarHeight + PagerToolbarBottomMargin + PagerToolbarHeight - HEADER_BOTTOM_OVERLAP
        }

    val coveredFrom by rememberUpdatedState { height: Int ->
        if (laterCount == 0) height else height - with(density) { bottomInset.roundToPx() } - headerHeightPx() + headerShift()
    }

    // Laid out like a chat: oldest at the top, newest just above the balance header at the bottom.
    // A reverse-layout LazyColumn rather than a reverse-scrolling Column: shared elements read the
    // lookahead position, which reverse verticalScroll reported wrongly, so the sheet closed into the
    // wrong spot before snapping onto the bubble.
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            // Entries hidden behind the balance can't be tapped, but dragging there still scrolls.
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                if (down.position.y > coveredFrom(size.height)) down.consume()
                            }
                        }.nestedScroll(headerState.nestedScrollConnection),
                reverseLayout = true,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topInset, bottom = bottomInset),
            ) {
                // Reverse layout puts the first item at the bottom, so entries go in bottom-up.
                item(key = "header", contentType = "header") {
                    AnimatedContent(
                        targetState = headerMode,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.92f)) },
                        label = "header_mode",
                    ) { mode ->
                    if (mode == HeaderMode.SEARCH) {
                        val resultCount = entries.sumOf { entry -> if (entry is ChatEntry.Bubble) 1 else 0 }
                        // The search bar itself is pinned below the list; the list's end just shows the count.
                        Text(
                            text = pluralStringResource(R.plurals.search_results, resultCount, resultCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = BLOCK_GAP),
                        )
                    } else if (mode == HeaderMode.SUBSCRIPTIONS) {
                        PullTitleHeader(
                            state = headerState,
                            caption = stringResource(R.string.menu_view_subscriptions),
                            modifier = Modifier.padding(top = BLOCK_GAP),
                        ) {
                            FrequencyPicker(selected = subscriptionFrequency, onSelect = onSubscriptionFrequencyChange)
                        }
                    } else {
                        // The balance itself is drawn over the list, so it can stay pinned.
                        Spacer(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(headerState.height + BLOCK_GAP),
                        )
                    }
                    }
                }
                // Content types let the list recycle a bubble for a bubble, a chip for a chip, as it scrolls.
                items(entries.asReversed(), key = { it.key }, contentType = { it::class }) { entry ->
                    // Switching between all transactions and subscriptions fades entries in and out and
                    // slides the ones in both views to their new places.
                    Box(
                        modifier =
                            Modifier
                                .animateItem(
                                    fadeInSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                                    placementSpec =
                                        spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                            visibilityThreshold = IntOffset.VisibilityThreshold,
                                        ),
                                    fadeOutSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                                ).padding(top = entry.topGap),
                    ) {
                        when (entry) {
                            is ChatEntry.Empty ->
                                RoundedCardContainer {
                                    IconToggleItem(
                                        iconRes = entry.iconRes,
                                        title = stringResource(entry.titleRes),
                                        description = stringResource(entry.descRes),
                                        showToggle = false,
                                    )
                                }

                            is ChatEntry.Day ->
                                DateChip(
                                    timestamp = entry.timestamp,
                                    day = entry.date,
                                    jumpTransition = jumpTransition,
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        jumpFrom = entry.date
                                    },
                                )

                            is ChatEntry.MonthStart ->
                                PeriodStartDivider(
                                    label = formatMonth(entry.month),
                                    onClick = if (entry.collapsible) ({ toggleMonth(entry.month) }) else null,
                                )

                            is ChatEntry.PeriodStart -> PeriodStartDivider(periodLabel(entry.start, entry.frequency))

                            is ChatEntry.PeriodTotals -> MonthTotals(monthInCents = entry.inCents, monthOutCents = entry.outCents)

                            is ChatEntry.Suggestion ->
                                SuggestedBubble(
                                    rule = entry.rule,
                                    category = entry.rule.categoryId?.let { categoriesById[it] },
                                    showTime = showTime,
                                    sheetTransition = sheetTransition,
                                    onClick = { onSuggestionClick(entry.rule) },
                                )

                            is ChatEntry.Payout ->
                                PayoutBubble(
                                    payout = entry.payout,
                                    category = payoutCategories[entry.payout.source],
                                    sheetTransition = sheetTransition,
                                    onClick = { onPayoutClick(entry.payout) },
                                )

                            is ChatEntry.Bubble ->
                                TransactionBubble(
                                    transaction = entry.transaction,
                                    category = entry.transaction.categoryId?.let { categoriesById[it] },
                                    showTime = showTime,
                                    isScheduled = entry.transaction.occurrenceKey() in scheduledOccurrences,
                                    sheetTransition = sheetTransition,
                                    onClick = { onTransactionClick(entry.transaction) },
                                    onLongClick = { onTransactionLongClick(entry.transaction) },
                                    onAvatarClick = { onAvatarClick(entry.transaction) },
                                )

                            is ChatEntry.Totals ->
                                MonthTotals(
                                    monthInCents = entry.summary.inCents,
                                    monthOutCents = entry.summary.outCents,
                                    showDivider = entry.showDivider,
                                    onClick = if (entry.collapsible) ({ toggleMonth(entry.summary.month) }) else null,
                                )

                            is ChatEntry.EndBalance ->
                                MonthEndBalance(
                                    summary = entry.summary,
                                    onClick = if (entry.collapsible) ({ toggleMonth(entry.summary.month) }) else null,
                                )
                        }
                    }
                }
            }

            val backgroundColor = MaterialTheme.colorScheme.surfaceContainer
            AnimatedVisibility(
                visible = headerMode == HeaderMode.BALANCE,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer { translationY = headerShift().toFloat() },
            ) {
                PullTitleHeader(
                    title = FormatUtil.formatAmount(balanceCents),
                    caption = stringResource(R.string.home_header_caption),
                    state = headerState,
                    modifier =
                        Modifier
                            .drawBehind {
                                if (laterCount > 0) {
                                    drawRect(
                                        Brush.verticalGradient(
                                            colors = listOf(backgroundColor.copy(alpha = 0f), backgroundColor),
                                            endY = HEADER_FADE.toPx(),
                                        ),
                                    )
                                }
                            }.padding(start = 16.dp, end = 16.dp, top = BLOCK_GAP, bottom = bottomInset),
                )
            }
        }

        EdgeScroller(
            entries = entries,
            listState = listState,
            coveredHeight = { if (laterCount == 0) 0 else (headerHeightPx() - headerShift()).coerceAtLeast(0) },
            onSlideEnd = { followsNow = isAtRest() },
            modifier =
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = topInset, bottom = bottomInset),
        )

        AnimatedVisibility(
            visible = searchQuery != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = searchBarBottom),
        ) {
            SearchField(
                query = searchQuery.orEmpty(),
                onQueryChange = onSearchQueryChange,
                tokens = pickedTokens,
                suggestion = searchSuggestion(searchQuery.orEmpty(), categories, transactions, pickedTokens),
                onSuggestionPick = { picked ->
                    searchTokens = searchTokens + (picked to searchQuery.orEmpty())
                    onSearchQueryChange("")
                },
                onTokenErase = {
                    val last = searchTokens.lastOrNull()
                    if (last != null) {
                        searchTokens = searchTokens.dropLast(1)
                        onSearchQueryChange(last.second)
                    }
                },
                onClear = {
                    searchTokens = emptyList()
                    onSearchQueryChange("")
                },
            )
        }

        MorphOverlay(
            transition = jumpTransition,
            sharedKey = { day -> "jump_$day" },
            shape = MaterialTheme.shapes.extraLarge,
            onDismiss = { jumpFrom = null },
        ) { day, cardModifier ->
            ActivityCalendarCard(
                initialDate = day,
                dailyTotals = dailyTotals,
                onPick = { target ->
                    jumpFrom = null
                    val targetMonth = YearMonth.from(target)
                    if (!isMonthExpanded(targetMonth)) {
                        toggledMonths = if (targetMonth in toggledMonths) toggledMonths - targetMonth else toggledMonths + targetMonth
                    }
                    pendingJumpDate = target
                },
                modifier = cardModifier,
            )
        }
    }
}

// A fast scroller along the right edge, like a launcher's app list: long-press the edge and slide up or
// down to move through the whole history, with a chip beside the finger showing the date there.
@Composable
private fun EdgeScroller(
    entries: List<ChatEntry>,
    listState: LazyListState,
    // How much of the list's end is hidden behind the pinned balance
    coveredHeight: () -> Int,
    onSlideEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val currentCoveredHeight by rememberUpdatedState(coveredHeight)
    val currentOnSlideEnd by rememberUpdatedState(onSlideEnd)
    // The timestamp of the day each entry falls in: the nearest date chip at or above it.
    val dayAt =
        remember(entries) {
            val zone = ZoneId.systemDefault()
            var last: Long? = null
            entries.map { entry ->
                when (entry) {
                    is ChatEntry.Day -> last = entry.timestamp
                    is ChatEntry.MonthStart -> last = entry.month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    else -> Unit
                }
                last
            }
        }
    var trackHeight by remember { mutableIntStateOf(0) }
    var dragY by remember { mutableStateOf<Float?>(null) }
    var shownDay by remember { mutableStateOf<Long?>(null) }

    // Sliding moves the chat by pixels in step with the finger: the whole track spans the whole
    // history (estimated from the rows on screen), so one slide end to end covers everything. Moving by
    // raw deltas is as cheap as a normal scroll, with no re-layout jumps.
    fun estimatedContentHeight(): Float {
        val visible = listState.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return 0f
        return visible.map { it.size }.average().toFloat() * listState.layoutInfo.totalItemsCount
    }

    // The day at the bottom of the screen, where the chat moves to as you slide. Entry i sits at lazy
    // index size - i, below the header at index 0.
    fun updateShownDay() {
        val covered = currentCoveredHeight()
        val bottomIndex =
            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.offset + it.size > covered }?.index
                ?: listState.firstVisibleItemIndex
        val entryIndex = (entries.size - bottomIndex).coerceIn(0, entries.lastIndex)
        val day = dayAt.getOrNull(entryIndex)
        if (day != null && day != shownDay) {
            shownDay = day
            HapticUtil.performScrollTickHaptic(view)
        }
    }

    val slide: (Float) -> Unit = { dy ->
        if (trackHeight > 0) {
            // Reverse layout: sliding down heads to newer entries, which is scrolling backwards.
            listState.dispatchRawDelta(-dy / trackHeight * estimatedContentHeight())
            updateShownDay()
        }
    }

    Box(
        modifier =
            modifier
                .width(EDGE_SCROLLER_WIDTH)
                .onSizeChanged { trackHeight = it.height }
                .pointerInput(entries) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            HapticUtil.performUIHaptic(view)
                            dragY = offset.y
                            shownDay = null
                            updateShownDay()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragY = change.position.y
                            slide(dragAmount.y)
                        },
                        onDragEnd = {
                            dragY = null
                            shownDay = null
                            currentOnSlideEnd()
                        },
                        onDragCancel = {
                            dragY = null
                            shownDay = null
                            currentOnSlideEnd()
                        },
                    )
                },
    ) {
        val y = dragY
        AnimatedVisibility(
            visible = y != null,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier =
                Modifier
                    .wrapContentSize(unbounded = true, align = Alignment.TopEnd)
                    .offset { IntOffset(0, ((y ?: 0f) - EDGE_CHIP_HEIGHT.toPx() / 2).roundToInt()) },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shownDay?.let { day ->
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shadowElevation = 4.dp,
                        modifier = Modifier.height(EDGE_CHIP_HEIGHT),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(text = FormatUtil.formatDate(day), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                // The thumb under the finger.
                Box(
                    modifier =
                        Modifier
                            .size(width = 6.dp, height = 40.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
    }
}

private val EDGE_SCROLLER_WIDTH = 16.dp
private val EDGE_CHIP_HEIGHT = 40.dp

// Lazy-list index of the date chip for [target], or the nearest day that has transactions. The list
// is reverse-laid-out with the header first, so entry i sits at entries.size - i.
private fun indexOfClosestDay(
    entries: List<ChatEntry>,
    target: LocalDate,
): Int? {
    val closest =
        entries
            .withIndex()
            .filter { it.value is ChatEntry.Day }
            .minByOrNull { abs(ChronoUnit.DAYS.between(target, (it.value as ChatEntry.Day).date)) }
            ?: return null
    return entries.size - closest.index
}

// The last entry above the balance when the list is at now: the next upcoming one, with its month's totals
// if they follow right after it.
private fun lastEntryShownAtRest(
    entries: List<ChatEntry>,
    now: Long,
): Int {
    val upcoming =
        entries.indices.filter { index ->
            when (val entry = entries[index]) {
                is ChatEntry.Bubble -> entry.transaction.timestamp > now
                is ChatEntry.Suggestion -> entry.rule.nextDueAt > now
                is ChatEntry.Payout -> entry.payout.createdAt > now
                else -> false
            }
        }
    if (upcoming.size < 2) return entries.lastIndex
    val next = upcoming.first()
    return if (entries.getOrNull(next + 1) is ChatEntry.Totals) next + 1 else next
}

// One row of the chat list. topGap is the space above it, reproducing the old column spacing:
// tight between bubbles of a day, wider between blocks.
private sealed interface ChatEntry {
    val key: String
    val topGap: Dp

    data class Empty(
        @param:DrawableRes val iconRes: Int,
        @param:StringRes val titleRes: Int,
        @param:StringRes val descRes: Int,
    ) : ChatEntry {
        override val key = "empty"
        override val topGap = 0.dp
    }

    data class PeriodStart(val start: LocalDate, val frequency: RepeatFrequency, override val topGap: Dp) : ChatEntry {
        override val key = "period_start_$start"
    }

    data class PeriodTotals(val start: LocalDate, val inCents: Long, val outCents: Long) : ChatEntry {
        override val key = "period_totals_$start"
        override val topGap = BLOCK_GAP
    }

    data class MonthStart(
        val month: YearMonth,
        override val topGap: Dp,
        val collapsible: Boolean = false,
    ) : ChatEntry {
        override val key = "start_$month"
    }

    data class Day(val timestamp: Long, val date: LocalDate, override val topGap: Dp) : ChatEntry {
        override val key = "day_$date"
    }

    data class Bubble(val transaction: Transaction) : ChatEntry {
        override val key = "tx_${transaction.id}"
        override val topGap = BUBBLE_GAP
    }

    data class Suggestion(val rule: RecurringTransaction) : ChatEntry {
        override val key = "rule_${rule.id}"
        override val topGap = BUBBLE_GAP
    }

    data class Payout(val payout: GumroadPayout) : ChatEntry {
        override val key = "payout_${payout.key}"
        override val topGap = BUBBLE_GAP
    }

    data class Totals(
        val summary: MonthSummary,
        val showDivider: Boolean = true,
        val collapsible: Boolean = false,
    ) : ChatEntry {
        override val key = "totals_${summary.month}"
        override val topGap = BLOCK_GAP
    }

    data class EndBalance(
        val summary: MonthSummary,
        val collapsible: Boolean = false,
    ) : ChatEntry {
        override val key = "end_${summary.month}"
        override val topGap = BLOCK_GAP
    }
}

// Top-to-bottom order: each month's days and transactions (oldest first), its totals, then the
// balance at its end; the last month skips that, since the header right below already shows it.
private fun buildChatEntries(
    transactions: List<Transaction>,
    monthSummaries: List<MonthSummary>,
    suggestions: List<RecurringTransaction>,
    payouts: List<GumroadPayout> = emptyList(),
    // Off for search results, where a running balance between months would mean nothing.
    showEndBalances: Boolean = true,
    // Null keeps every month expanded (used for search results).
    isMonthExpanded: ((YearMonth) -> Boolean)? = null,
): List<ChatEntry> {
    val zone = ZoneId.systemDefault()
    val entries = mutableListOf<ChatEntry>()
    if (transactions.isEmpty() && suggestions.isEmpty() && payouts.isEmpty()) {
        entries += ChatEntry.Empty(R.drawable.rounded_history_24, R.string.home_empty_title, R.string.home_empty_desc)
    }

    fun monthOf(timestamp: Long) = YearMonth.from(Instant.ofEpochMilli(timestamp).atZone(zone))

    // Real transactions, suggested repeats and payouts share the timeline, oldest first like a chat.
    val items =
        (transactions.map { ChatItem.Saved(it) } + suggestions.map { ChatItem.Suggested(it) } + payouts.map { ChatItem.Payout(it) })
            .sortedWith(compareBy<ChatItem> { it.timestamp }.thenBy { it.isSuggestion })
    val itemsByMonth = items.groupBy { monthOf(it.timestamp) }

    // A suggestion can fall in a month with nothing saved yet; it still gets a block, with zero totals
    // since suggestions don't count.
    val summariesByMonth = monthSummaries.associateBy { it.month }
    val months = (summariesByMonth.keys + itemsByMonth.keys).sorted()
    var lastEndBalance = 0L

    months.forEachIndexed { index, month ->
        val summary = summariesByMonth[month] ?: MonthSummary(month, 0, 0, lastEndBalance)
        lastEndBalance = summary.endBalanceCents
        var previousDay: LocalDate? = null
        val monthItems = itemsByMonth[month].orEmpty()
        val hasItems = monthItems.isNotEmpty()
        val isExpanded = isMonthExpanded == null || isMonthExpanded(month)
        val collapsible = isMonthExpanded != null && hasItems
        if (hasItems) {
            entries += ChatEntry.MonthStart(month, topGap = if (entries.isEmpty()) 0.dp else BLOCK_GAP, collapsible = collapsible)
        }
        if (isExpanded) {
            monthItems.forEach { item ->
                // Like a chat app: a centered date chip before the first entry of each day.
                val day = Instant.ofEpochMilli(item.timestamp).atZone(zone).toLocalDate()
                if (day != previousDay) {
                    // The first day of a month sits right under the month divider.
                    val gap = if (previousDay == null) BUBBLE_GAP else BLOCK_GAP
                    entries += ChatEntry.Day(item.timestamp, day, topGap = gap)
                    previousDay = day
                }
                entries +=
                    when (item) {
                        is ChatItem.Saved -> ChatEntry.Bubble(item.transaction)
                        is ChatItem.Suggested -> ChatEntry.Suggestion(item.rule)
                        is ChatItem.Payout -> ChatEntry.Payout(item.payout)
                    }
            }
        }
        entries += ChatEntry.Totals(summary, showDivider = isExpanded || !hasItems, collapsible = collapsible)
        if (showEndBalances && index < months.lastIndex) entries += ChatEntry.EndBalance(summary, collapsible = collapsible)
    }
    return entries
}

private enum class HeaderMode { BALANCE, SUBSCRIPTIONS, SEARCH }

private val SEARCH_BAR_GAP = 8.dp
private val SEARCH_BAR_HEIGHT = 56.dp
private val SEARCH_CHIP_SIZE = 36.dp

// Transactions whose note, type name, group or amount contains [query], laid out like the chat with
// each month's totals counting only the matches. A blank query shows everything.
private fun buildSearchEntries(
    transactions: List<Transaction>,
    categories: List<Category>,
    query: String,
    tokens: List<SearchSuggestion>,
): List<ChatEntry> {
    val needle = query.trim()
    if (needle.isEmpty() && tokens.isEmpty()) {
        return buildChatEntries(transactions, monthSummariesOf(transactions), emptyList(), showEndBalances = false)
    }
    val categoriesById = categories.associateBy { it.id }
    val matches =
        transactions.filter { transaction ->
            val category = transaction.categoryId?.let { categoriesById[it] }
            // Chips add up: a transaction matching any one of them is in. Text typed after them then
            // narrows those results down.
            val matchesToken =
                tokens.isEmpty() || tokens.any { token ->
                    when (token) {
                        is SearchSuggestion.Type -> category?.id == token.category.id
                        is SearchSuggestion.Group -> category?.group == token.group
                        is SearchSuggestion.Note -> transaction.note.trim().equals(token.text, ignoreCase = true)
                    }
                }
            matchesToken && (
                needle.isEmpty() ||
            transaction.note.contains(needle, ignoreCase = true) ||
                category?.name?.contains(needle, ignoreCase = true) == true ||
                category?.group?.name?.contains(needle, ignoreCase = true) == true ||
                FormatUtil.formatAmount(transaction.amountCents).contains(needle) ||
                FormatUtil.amountToInput(transaction.amountCents).contains(needle)
            )
        }
    if (matches.isEmpty()) {
        return listOf(ChatEntry.Empty(R.drawable.rounded_search_24, R.string.search_empty_title, R.string.search_empty_desc))
    }
    return buildChatEntries(matches, monthSummariesOf(matches), emptyList(), showEndBalances = false)
}

private fun monthSummariesOf(transactions: List<Transaction>): List<MonthSummary> {
    val zone = ZoneId.systemDefault()
    return transactions
        .groupBy { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) }
        .map { (month, monthTransactions) ->
            MonthSummary(
                month = month,
                inCents = monthTransactions.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amountCents },
                outCents = monthTransactions.filter { it.type == TransactionType.WITHDRAWAL }.sumOf { it.amountCents },
                endBalanceCents = 0,
            )
        }
}

// What the search box offers to complete the typed text to, with the icon to show beside it.
private sealed interface SearchSuggestion {
    val text: String

    data class Type(val category: Category) : SearchSuggestion {
        override val text = category.name
    }

    data class Group(val group: CategoryGroup, override val text: String) : SearchSuggestion

    data class Note(override val text: String) : SearchSuggestion
}

// The best completion for [query] from what's already logged: types first, then groups, then notes.
// Something starting with the query beats something merely containing it; an exact match offers nothing.
@Composable
private fun searchSuggestion(
    query: String,
    categories: List<Category>,
    transactions: List<Transaction>,
    picked: List<SearchSuggestion>,
): SearchSuggestion? {
    val needle = query.trim()
    val groupLabels = CategoryGroup.entries.associateWith { stringResource(it.labelRes) }
    return remember(needle, categories, transactions, groupLabels, picked) {
        if (needle.isEmpty()) return@remember null
        val candidates =
            categories.filter { !it.isCustom }.map { SearchSuggestion.Type(it) } +
                categories
                    .mapNotNull { it.group }
                    .distinct()
                    .map { SearchSuggestion.Group(it, groupLabels.getValue(it)) } +
                transactions
                    .map { it.note.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .map { SearchSuggestion.Note(it) }
        val unmatched = candidates.filterNot { it.text.equals(needle, ignoreCase = true) || it in picked }
        unmatched.firstOrNull { it.text.startsWith(needle, ignoreCase = true) }
            ?: unmatched.firstOrNull { it.text.contains(needle, ignoreCase = true) }
    }
}

// The search box pinned at the bottom while searching; it focuses itself when it appears. A suggested
// completion sits at its end; picking it turns it into a chip at the start of the box, with the cursor
// after it. Erasing with nothing typed after the chip removes it and brings back the earlier text.
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    tokens: List<SearchSuggestion>,
    suggestion: SearchSuggestion?,
    onSuggestionPick: (SearchSuggestion) -> Unit,
    onTokenErase: () -> Unit,
    onClear: () -> Unit,
) {
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    // Text set from outside (picking or erasing a chip) puts the cursor at its end.
    var fieldValue by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    if (fieldValue.text != query) fieldValue = TextFieldValue(query, TextRange(query.length))
    val hasContent = query.isNotEmpty() || tokens.isNotEmpty()

    OutlinedTextField(
        value = fieldValue,
        onValueChange = {
            fieldValue = it
            onQueryChange(it.text)
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .height(SEARCH_BAR_HEIGHT)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    val erasesChip =
                        tokens.isNotEmpty() && query.isEmpty() && event.key == Key.Backspace && event.type == KeyEventType.KeyDown
                    if (erasesChip) {
                        HapticUtil.performUIHaptic(view)
                        onTokenErase()
                    }
                    erasesChip
                },
        placeholder = if (tokens.isEmpty()) {
            { Text(stringResource(R.string.search_hint)) }
        } else {
            null
        },
        // The picked chip lives in the leading slot: the prefix slot hides itself while the text is
        // empty, which is exactly when a freshly picked chip needs to show.
        leadingIcon = {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = if (tokens.isNotEmpty()) 4.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(painter = painterResource(id = R.drawable.rounded_search_24), contentDescription = null)
                // Stacked chips scroll sideways once they outgrow their share of the box, newest in view.
                val chipScroll = rememberScrollState()
                LaunchedEffect(tokens.size) { chipScroll.animateScrollTo(chipScroll.maxValue) }
                Row(
                    modifier =
                        Modifier
                            .widthIn(max = 200.dp)
                            .horizontalScroll(chipScroll),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                tokens.forEach { token ->
                    // A note has no icon of its own to tell it apart, so it keeps its text.
                    if (token is SearchSuggestion.Note) {
                        Row(
                            modifier =
                                Modifier
                                    .height(SEARCH_CHIP_SIZE)
                                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                                    .padding(start = 8.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SuggestionIcon(token, size = 20.dp)
                            Text(
                                text = token.text,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 120.dp),
                            )
                        }
                        return@forEach
                    }
                    // Types and groups show only their icon, large enough to tell apart at a glance.
                    Box(
                        modifier =
                            Modifier
                                .size(SEARCH_CHIP_SIZE)
                                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                                .semantics { contentDescription = token.text },
                        contentAlignment = Alignment.Center,
                    ) {
                        SuggestionIcon(token, size = SEARCH_CHIP_SIZE - 8.dp)
                    }
                }
                }
            }
        },
        trailingIcon =
            if (hasContent) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedContent(
                            targetState = suggestion,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "search_suggestion",
                        ) { shown ->
                            if (shown != null) {
                                SuggestionChip(
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        onSuggestionPick(shown)
                                    },
                                    label = {
                                        Text(
                                            text = shown.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 140.dp),
                                        )
                                    },
                                    icon = { SuggestionIcon(shown) },
                                    shape = MaterialTheme.shapes.extraLarge,
                                )
                            }
                        }
                        IconButton(
                            onClick = onClear,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.rounded_close_24),
                                contentDescription = stringResource(R.string.search_clear),
                            )
                        }
                    }
                }
            } else {
                null
            },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        // Solid, since the chat scrolls underneath it.
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

@Composable
private fun SuggestionIcon(
    suggestion: SearchSuggestion,
    size: Dp = 18.dp,
) {
    when (suggestion) {
        is SearchSuggestion.Type -> CategoryIcon(category = suggestion.category, size = size)
        is SearchSuggestion.Group ->
            Icon(
                painter = painterResource(id = suggestion.group.iconRes),
                contentDescription = null,
                modifier = Modifier.size(size),
            )
        is SearchSuggestion.Note ->
            Icon(
                painter = painterResource(id = R.drawable.rounded_description_24),
                contentDescription = null,
                modifier = Modifier.size(size),
            )
    }
}

// Only repeating transactions of [frequency]: saved occurrences and upcoming suggestions, in blocks
// of one period each (a day, week, month or year), each closed by what it cost and brought in.
private fun buildSubscriptionEntries(
    transactions: List<Transaction>,
    rules: List<RecurringTransaction>,
    suggestions: List<RecurringTransaction>,
    frequency: RepeatFrequency,
): List<ChatEntry> {
    val zone = ZoneId.systemDefault()
    val matchingRules = rules.filter { it.frequency == frequency }
    val keys = scheduledOccurrenceKeys(matchingRules)
    val items =
        (
            transactions.filter { it.occurrenceKey() in keys }.map { ChatItem.Saved(it) } +
                suggestions.filter { it.frequency == frequency }.map { ChatItem.Suggested(it) }
        ).sortedWith(compareBy<ChatItem> { it.timestamp }.thenBy { it.isSuggestion })

    if (items.isEmpty()) {
        return listOf(
            ChatEntry.Empty(R.drawable.rounded_repeat_24, R.string.subscriptions_empty_title, R.string.subscriptions_empty_desc),
        )
    }

    val entries = mutableListOf<ChatEntry>()
    items
        .groupBy { periodStart(Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate(), frequency) }
        .toSortedMap()
        .forEach { (start, periodItems) ->
            entries += ChatEntry.PeriodStart(start, frequency, topGap = if (entries.isEmpty()) 0.dp else BLOCK_GAP)
            var previousDay: LocalDate? = null
            periodItems.forEach { item ->
                val day = Instant.ofEpochMilli(item.timestamp).atZone(zone).toLocalDate()
                // A daily period is a single day, already named by its divider.
                if (frequency != RepeatFrequency.DAILY && day != previousDay) {
                    entries += ChatEntry.Day(item.timestamp, day, topGap = if (previousDay == null) BUBBLE_GAP else BLOCK_GAP)
                    previousDay = day
                }
                entries +=
                    when (item) {
                        is ChatItem.Saved -> ChatEntry.Bubble(item.transaction)
                        is ChatItem.Suggested -> ChatEntry.Suggestion(item.rule)
                        is ChatItem.Payout -> ChatEntry.Payout(item.payout)
                    }
            }
            // Suggestions aren't confirmed yet, so only saved ones are counted.
            val saved = periodItems.filterIsInstance<ChatItem.Saved>().map { it.transaction }
            entries +=
                ChatEntry.PeriodTotals(
                    start = start,
                    inCents = saved.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amountCents },
                    outCents = saved.filter { it.type == TransactionType.WITHDRAWAL }.sumOf { it.amountCents },
                )
        }
    return entries
}

private fun periodStart(
    date: LocalDate,
    frequency: RepeatFrequency,
): LocalDate =
    when (frequency) {
        RepeatFrequency.DAILY -> date
        RepeatFrequency.WEEKLY -> date.with(TemporalAdjusters.previousOrSame(WeekFields.of(Locale.getDefault()).firstDayOfWeek))
        RepeatFrequency.MONTHLY -> date.withDayOfMonth(1)
        RepeatFrequency.YEARLY -> date.withDayOfYear(1)
    }

private fun formatMonth(month: YearMonth): String = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))

@Composable
private fun periodLabel(
    start: LocalDate,
    frequency: RepeatFrequency,
): String =
    when (frequency) {
        RepeatFrequency.DAILY -> start.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        RepeatFrequency.WEEKLY ->
            stringResource(R.string.subscriptions_week_of, start.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)))
        RepeatFrequency.MONTHLY -> formatMonth(YearMonth.from(start))
        RepeatFrequency.YEARLY -> start.year.toString()
    }

// Connected toggle buttons choosing which repeat frequency the subscriptions view shows.
@Composable
private fun FrequencyPicker(
    selected: RepeatFrequency,
    onSelect: (RepeatFrequency) -> Unit,
) {
    val view = LocalView.current
    val options = RepeatFrequency.entries
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = {
                    HapticUtil.performUIHaptic(view)
                    onSelect(option)
                },
                shapes =
                    when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
            ) {
                Text(stringResource(option.labelRes()))
            }
        }
    }
}

private sealed interface ChatItem {
    val timestamp: Long
    val isSuggestion: Boolean

    data class Saved(val transaction: Transaction) : ChatItem {
        override val timestamp = transaction.timestamp
        override val isSuggestion = false
    }

    data class Suggested(val rule: RecurringTransaction) : ChatItem {
        override val timestamp = rule.nextDueAt
        override val isSuggestion = true
    }

    data class Payout(val payout: GumroadPayout) : ChatItem {
        override val timestamp = payout.createdAt
        override val isSuggestion = true
    }
}

// A squiggle across the screen, then a month's money in (left, the deposit side) and money out
// (right, the withdrawal side).
@Composable
private fun MonthTotals(
    monthInCents: Long,
    monthOutCents: Long,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val clickModifier =
        if (onClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
        } else {
            Modifier
        }
    Column(modifier = clickModifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = showDivider,
            enter =
                expandVertically(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                    expandFrom = Alignment.Bottom,
                    clip = false,
                ) + fadeIn(),
            exit =
                shrinkVertically(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    shrinkTowards = Alignment.Bottom,
                    clip = false,
                ) + fadeOut(),
        ) {
            Column {
                SquiggleDivider(bleed = 16.dp)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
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

// Opens a month or period: a squiggle split around its name, each half reaching its screen edge.
@Composable
private fun PeriodStartDivider(
    label: String,
    onClick: (() -> Unit)? = null,
) {
    val clickModifier =
        if (onClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
        } else {
            Modifier
        }
    Row(
        modifier = clickModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SquiggleDivider(modifier = Modifier.weight(1f), bleedStart = 16.dp, bleedEnd = 0.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        SquiggleDivider(modifier = Modifier.weight(1f), bleedStart = 0.dp, bleedEnd = 16.dp)
    }
}

// The gap between two months, holding the balance as it stood when the earlier one ended.
@Composable
private fun MonthEndBalance(
    summary: MonthSummary,
    onClick: (() -> Unit)? = null,
) {
    val monthName =
        summary.month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
    val clickModifier =
        if (onClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
        } else {
            Modifier
        }
    Column(
        modifier =
            clickModifier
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

// Deposits sit on the left and withdrawals on the right, like the two sides of a conversation.
@Composable
fun TransactionBubble(
    transaction: Transaction,
    category: Category?,
    showTime: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    sheetTransition: Transition<TransactionSheetTarget?>? = null,
    isScheduled: Boolean = false,
    onAvatarClick: () -> Unit = {},
) {
    val view = LocalView.current
    val editLabel = stringResource(R.string.action_edit)
    val detailsLabel = stringResource(R.string.action_details)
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
        if (isDeposit) BubbleAvatar(transaction, category, sheetTransition, onAvatarClick)
        if (!isDeposit && showTime) TransactionTime(transaction.timestamp)

        val isInSheet =
            sheetTransition != null &&
                (sheetTransition.currentState.shows(transaction) || sheetTransition.targetState.shows(transaction))
        // Only the bubble morphing into or out of the sheet shares its digits; every other bubble skips
        // the shared-element bookkeeping, which keeps scrolling cheap.
        val touch = rememberTouchDown()
        // A type's history rows don't share digits, so only this transaction's own sheet needs them.
        val isOwnSheet =
            sheetTransition != null &&
                (
                    sheetTransition.currentState?.transactionId == transaction.id ||
                        sheetTransition.targetState?.transactionId == transaction.id
                )
        val usesSharedAmount = isOwnSheet || touch.isDown
        val amountStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansFlexRounded)
        val bubbleSurface: @Composable (Modifier) -> Unit = { surfaceModifier ->
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceBright,
                modifier =
                    surfaceModifier
                        .clip(shape)
                        .then(touch.modifier)
                        .combinedClickable(
                            onClickLabel = detailsLabel,
                            onLongClickLabel = editLabel,
                            onLongClick = {
                                HapticUtil.performHeavyHaptic(view)
                                onLongClick()
                            },
                            hapticFeedbackEnabled = false,
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                onClick()
                            },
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
                    val hasTitle = category != null && !title.isNullOrBlank()
                    val isSms = transaction.isFromSms
                    val payoutSource = transaction.payoutKey?.let { PayoutSource.of(it) }
                    if (hasTitle || isScheduled || isSms || payoutSource != null) {
                        // The repeat icon sits on the title's free side, away from the aligned edge.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isScheduled && !isDeposit) ScheduledIcon()
                            if (isSms && !isDeposit) SmsIcon()
                            if (hasTitle) {
                                Text(
                                    text = title.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = readablePastel(category!!.pastelColor),
                                    maxLines = 1,
                                )
                            }
                            if (payoutSource != null) PayoutIcon(payoutSource)
                            if (isSms && isDeposit) SmsIcon()
                            if (isScheduled && isDeposit) ScheduledIcon()
                        }
                    }
                    // Always the per-digit layout, so the amount never shifts when sharing switches on or off
                    // around a morph; only the shared modifiers come and go.
                    SharedAmount(
                        keyPrefix = sharedKeyPrefix(transaction.id),
                        sign = if (isDeposit) "+" else "−",
                        digits = FormatUtil.formatAmount(transaction.amountCents),
                        signColor = amountColor,
                        digitsColor = amountColor,
                        style = amountStyle,
                        isShared = usesSharedAmount,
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
        }

        if (sheetTransition == null) {
            bubbleSurface(Modifier.weight(1f, fill = false))
        } else {
            Box(modifier = Modifier.weight(1f, fill = false)) {
                // While this bubble is open in the sheet it is hidden here, so its surface can morph
                // into the sheet; an invisible copy keeps its place so the list doesn't shift.
                if (isInSheet) {
                    CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides null) {
                        bubbleSurface(Modifier.alpha(0f))
                    }
                }
                sheetTransition.AnimatedVisibility(
                    visible = { !it.shows(transaction) },
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides this) {
                        bubbleSurface(Modifier.sheetSharedContainer(sheetSurfaceKey(transaction.id), shape))
                    }
                }
            }
        }

        if (isDeposit && showTime) TransactionTime(transaction.timestamp)
        if (!isDeposit) BubbleAvatar(transaction, category, sheetTransition, onAvatarClick)
    }
}

// A repeat that's coming up (or due) but not confirmed. Tapping it opens Confirm / Stop.
@Composable
fun SuggestedBubble(
    rule: RecurringTransaction,
    category: Category?,
    showTime: Boolean,
    onClick: () -> Unit,
    sheetTransition: Transition<TransactionSheetTarget?>? = null,
) {
    DashedBubble(
        isDeposit = rule.type == TransactionType.DEPOSIT,
        title =
            when {
                category != null && !category.isCustom -> category.name
                rule.note.isNotBlank() -> rule.note
                else -> null
            },
        digits = FormatUtil.formatAmount(rule.amountCents),
        caption = stringResource(R.string.repeat_suggestion, stringResource(rule.frequency.labelRes())),
        keyPrefix = ruleKeyPrefix(rule.id),
        surfaceKey = sheetRuleSurfaceKey(rule.id),
        isShownIn = { it?.ruleId == rule.id },
        time = rule.nextDueAt.takeIf { showTime },
        avatar = { TransactionAvatar(category) },
        onClick = onClick,
        sheetTransition = sheetTransition,
    )
}

@Composable
private fun PayoutBubble(
    payout: GumroadPayout,
    category: Category?,
    onClick: () -> Unit,
    sheetTransition: Transition<TransactionSheetTarget?>?,
) {
    DashedBubble(
        isDeposit = true,
        title = category?.takeUnless { it.isCustom }?.name ?: stringResource(payout.source.titleRes),
        digits = GumroadFormat.timelineAmount(payout),
        caption = stringResource(if (payout.isCompleted) R.string.gumroad_not_linked else payout.statusRes()),
        keyPrefix = payoutKeyPrefix(payout.key),
        surfaceKey = payoutSurfaceKey(payout.key, fromPayoutsPage = false),
        isShownIn = { it?.payoutKey == payout.key && !it.fromPayoutsPage },
        time = null,
        avatar = { if (category?.imageUri != null) TransactionAvatar(category) else GumroadIcon(category = null, size = AVATAR_SIZE, source = payout.source) },
        onClick = onClick,
        sheetTransition = sheetTransition,
    )
}

@Composable
private fun DashedBubble(
    isDeposit: Boolean,
    title: String?,
    digits: String,
    caption: String,
    keyPrefix: String,
    surfaceKey: String,
    isShownIn: (TransactionSheetTarget?) -> Boolean,
    time: Long?,
    avatar: @Composable () -> Unit,
    onClick: () -> Unit,
    sheetTransition: Transition<TransactionSheetTarget?>?,
) {
    val view = LocalView.current
    val shape =
        if (isDeposit) {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
        } else {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
        }
    val outlineColor = MaterialTheme.colorScheme.outline
    val mutedAmount = amountColor(isDeposit).copy(alpha = 0.7f)
    val sheetColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val touch = rememberTouchDown()
    val isInSheet = sheetTransition != null && (isShownIn(sheetTransition.currentState) || isShownIn(sheetTransition.targetState))
    val usesSharedAmount = isInSheet || touch.isDown

    val bubble: @Composable (Modifier) -> Unit = { surfaceModifier ->
        Column(
            modifier =
                surfaceModifier
                    .clip(shape)
                    // The sheet it morphs into is solid; an empty bubble would leave the morph see-through,
                    // so it takes the sheet's colour while opening or closing.
                    .background(if (isInSheet) sheetColor else Color.Transparent)
                    .dashedOutline(shape, outlineColor)
                    .then(touch.modifier)
                    .clickable {
                        HapticUtil.performUIHaptic(view)
                        onClick()
                    }.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = if (isDeposit) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            val amountStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansFlexRounded)
            // Always the per-digit layout, so the amount never shifts when sharing switches on or off
            // around a morph; only the shared modifiers come and go.
            SharedAmount(
                keyPrefix = keyPrefix,
                sign = if (isDeposit) "+" else "−",
                digits = digits,
                signColor = mutedAmount,
                digitsColor = mutedAmount,
                style = amountStyle,
                isShared = usesSharedAmount,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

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
        if (isDeposit) Box(modifier = Modifier.alpha(0.6f)) { avatar() }
        if (!isDeposit && time != null) TransactionTime(time)

        if (sheetTransition == null) {
            bubble(Modifier.weight(1f, fill = false))
        } else {
            Box(modifier = Modifier.weight(1f, fill = false)) {
                // Same hide-and-morph as a real bubble.
                if (isInSheet) {
                    CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides null) {
                        bubble(Modifier.alpha(0f))
                    }
                }
                sheetTransition.AnimatedVisibility(
                    visible = { !isShownIn(it) },
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides this) {
                        bubble(Modifier.sheetSharedContainer(surfaceKey, shape))
                    }
                }
            }
        }

        if (isDeposit && time != null) TransactionTime(time)
        if (!isDeposit) Box(modifier = Modifier.alpha(0.6f)) { avatar() }
    }
}

// Dashed border following [shape], for things that aren't real yet.
private fun Modifier.dashedOutline(
    shape: Shape,
    color: Color,
): Modifier =
    drawWithCache {
        val stroke =
            Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
            )
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawWithContent {
            drawContent()
            drawOutline(outline = outline, color = color, style = stroke)
        }
    }

// Shared digits have to be laid out in the bubble at least one frame before the sheet opens, or they
// have no starting position and jump straight into the sheet. Clickable's pressed state is delayed
// inside a scrolling list (a quick tap reports press and click together), so this watches the raw
// finger-down instead and stays set briefly afterwards; once the sheet is open, isInSheet takes over.
private class TouchDown(
    val isDown: Boolean,
    val modifier: Modifier,
)

@Composable
private fun rememberTouchDown(): TouchDown {
    var isDown by remember { mutableStateOf(false) }
    LaunchedEffect(isDown) {
        if (isDown) {
            delay(TOUCH_HOLD_MS)
            isDown = false
        }
    }
    val modifier =
        remember {
            Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    isDown = true
                }
            }
        }
    return TouchDown(isDown, modifier)
}

private const val TOUCH_HOLD_MS = 1500L

internal data class OccurrenceKey(
    val timestamp: Long,
    val type: TransactionType,
    val amountCents: Long,
)

internal fun Transaction.occurrenceKey() = OccurrenceKey(timestamp, type, amountCents)

// Transactions carry no link to their schedule, so one counts as scheduled when it sits exactly on a
// confirmed occurrence of a rule with the same type and amount.
internal fun scheduledOccurrenceKeys(rules: List<RecurringTransaction>): Set<OccurrenceKey> =
    rules.flatMapTo(HashSet()) { rule ->
        (0 until rule.occurrencesCreated).map { OccurrenceKey(rule.occurrenceAt(it), rule.type, rule.amountCents) }
    }

@Composable
private fun ScheduledIcon() {
    Icon(
        painter = painterResource(id = R.drawable.rounded_repeat_24),
        contentDescription = stringResource(R.string.repeat_scheduled),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
private fun SmsIcon() {
    Icon(
        painter = painterResource(id = R.drawable.rounded_sms_24),
        contentDescription = stringResource(R.string.sms_logged),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
private fun PayoutIcon(source: PayoutSource) {
    Icon(
        painter = painterResource(id = source.glyphRes),
        contentDescription = stringResource(source.titleRes),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
    )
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
    day: LocalDate,
    jumpTransition: Transition<LocalDate?>,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Grows into the jump-to-date picker and shrinks back when it closes.
        MorphSource(
            transition = jumpTransition,
            id = day,
            sharedKey = "jump_$day",
            shape = MaterialTheme.shapes.extraLarge,
        ) { chipModifier ->
            Surface(
                onClick = onClick,
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = chipModifier,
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
}

// Like a group chat profile picture; rows without a type keep the space so bubbles stay aligned.
@Composable
private fun TransactionAvatar(
    category: Category?,
    isSms: Boolean = false,
) {
    if (category != null) {
        WithGroupChip(category) { CategoryIcon(category = category, size = AVATAR_SIZE) }
    } else if (isSms) {
        UnknownAvatar()
    } else {
        Spacer(modifier = Modifier.size(AVATAR_SIZE))
    }
}

// SMS logs arrive without a type, so they get a "?" until one is picked.
@Composable
private fun UnknownAvatar() {
    Box(
        modifier =
            Modifier
                .size(AVATAR_SIZE)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// A saved bubble's avatar opens its type's history, which grows out of it.
@Composable
private fun BubbleAvatar(
    transaction: Transaction,
    category: Category?,
    sheetTransition: Transition<TransactionSheetTarget?>?,
    onClick: () -> Unit,
) {
    if (category == null || sheetTransition == null) {
        TransactionAvatar(category, isSms = transaction.isFromSms)
        return
    }
    val view = LocalView.current
    MorphSource(
        transition = sheetTransition,
        id = categoryHistoryTarget(transaction),
        sharedKey = avatarSurfaceKey(transaction.id),
        shape = CircleShape,
    ) { morphModifier ->
        WithGroupChip(category) {
            CategoryIcon(
                category = category,
                size = AVATAR_SIZE,
                modifier =
                    morphModifier
                        .clip(CircleShape)
                        .clickable {
                            HapticUtil.performUIHaptic(view)
                            onClick()
                        },
            )
        }
    }
}

// The type's group, if any, as a small chip on the avatar's bottom right corner.
@Composable
private fun WithGroupChip(
    category: Category,
    avatar: @Composable () -> Unit,
) {
    val group = category.group
    if (group == null) {
        avatar()
        return
    }
    Box {
        avatar()
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 4.dp)
                    .size(GROUP_CHIP_SIZE)
                    // The type's own colour as the background, with the icon in its strong shade.
                    .background(category.pastelColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = group.iconRes),
                contentDescription = stringResource(group.labelRes),
                tint = category.richColor,
                modifier = Modifier.size(GROUP_CHIP_SIZE - 8.dp),
            )
        }
    }
}

private val GROUP_CHIP_SIZE = 22.dp

private val AVATAR_SIZE = 44.dp
private val BUBBLE_GAP = 6.dp
private val BLOCK_GAP = 16.dp

// How far the collapsed header may sit over the FAB: its text leaves about this much empty space below.
private val HEADER_BOTTOM_OVERLAP = 40.dp

// How quickly entries fade out as they pass behind the pinned balance.
private val HEADER_FADE = 40.dp

private val REST_TOLERANCE = 4.dp
private val BUBBLE_OPPOSITE_INSET = 16.dp
