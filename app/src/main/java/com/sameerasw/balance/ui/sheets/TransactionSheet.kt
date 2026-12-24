package com.sameerasw.balance.ui.sheets

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.RepeatFrequency
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.PayoutMatcher
import com.sameerasw.balance.gumroad.ui.PayoutDetailsContent
import com.sameerasw.balance.ui.components.FloatingSheetDefaults
import com.sameerasw.balance.ui.components.floatingSheetPadding
import com.sameerasw.balance.ui.components.rememberFloatingSheetShape
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

enum class TransactionSheetMode {
    DETAILS,
    EDIT,
    MENU,
    HISTORY,
    SUMMARY,
}

// What the sheet shows; null while it's closed. returnsToDetails is set when editing started from the
// details layout, so saving or back goes back there instead of closing.
data class TransactionSheetTarget(
    val transactionId: Long?,
    val mode: TransactionSheetMode,
    val returnsToDetails: Boolean = false,
    // Which side a new transaction starts on, from the + or − button it was opened with.
    val newType: TransactionType = TransactionType.WITHDRAWAL,
    // Set when showing a suggested repeat instead of a saved transaction.
    val ruleId: Long? = null,
    // For HISTORY: the type whose transactions are listed, and the bubble whose avatar opened it.
    val categoryId: Long? = null,
    val sourceTransactionId: Long? = null,
    val payoutKey: String? = null,
    val fromPayoutsPage: Boolean = false,
)

fun payoutTarget(
    payoutKey: String,
    fromPayoutsPage: Boolean,
): TransactionSheetTarget =
    TransactionSheetTarget(
        transactionId = null,
        mode = TransactionSheetMode.DETAILS,
        payoutKey = payoutKey,
        fromPayoutsPage = fromPayoutsPage,
    )

fun categoryHistoryTarget(transaction: Transaction): TransactionSheetTarget =
    TransactionSheetTarget(
        transactionId = null,
        mode = TransactionSheetMode.HISTORY,
        categoryId = transaction.categoryId,
        sourceTransactionId = transaction.id,
    )

// Whether this sheet state shows [transaction]: its own details or edit, or its type's history, where
// its bubble morphs into a row.
fun TransactionSheetTarget?.shows(transaction: Transaction): Boolean =
    this != null &&
        (
            transactionId == transaction.id ||
                (mode == TransactionSheetMode.HISTORY && categoryId != null && categoryId == transaction.categoryId)
        )

// The menu opened from the middle floating button.
val MenuSheetTarget = TransactionSheetTarget(transactionId = null, mode = TransactionSheetMode.MENU)

// The summary opened from the menu. It takes over the menu's sheet, so it closes back into the same button.
val SummarySheetTarget = TransactionSheetTarget(transactionId = null, mode = TransactionSheetMode.SUMMARY)

// Whether the middle floating button is what this sheet grew out of.
val TransactionSheetTarget?.opensFromMenuButton: Boolean
    get() = this?.mode == TransactionSheetMode.MENU || this?.mode == TransactionSheetMode.SUMMARY

class PayoutSheetState(
    val payouts: List<GumroadPayout>,
    val linkedDeposits: Map<String, Transaction>,
    val onLink: (GumroadPayout, Transaction) -> Unit,
    val onUnlink: (GumroadPayout) -> Unit,
    val onAddDeposit: (GumroadPayout) -> Unit,
    val onShowPayout: (GumroadPayout) -> Unit,
    val onShowDeposit: (Transaction) -> Unit,
)

// The transaction sheet, drawn in the main window rather than as a dialog so it can share elements
// with Home: driven by the same transition as the bubbles, the tapped bubble (or the FAB, for a new
// transaction) morphs into the sheet, its amount digits travel into place, and closing reverses it.
// Switching between details and edit morphs the shared pieces inside the open sheet too.
@Composable
fun TransactionSheetHost(
    transition: Transition<TransactionSheetTarget?>,
    transactions: List<Transaction>,
    recurringRules: List<RecurringTransaction>,
    categories: List<Category>,
    payoutState: PayoutSheetState,
    balanceCents: Long,
    balanceAfter: (Transaction) -> Long,
    onTargetChange: (TransactionSheetTarget?) -> Unit,
    onStartEditing: (Transaction) -> Unit,
    onStopEditing: () -> Unit,
    onConfirmRule: (RecurringTransaction) -> Unit,
    onStopRule: (Long) -> Unit,
    onSkipRule: (RecurringTransaction) -> Unit,
    onRenewRule: (
        rule: RecurringTransaction,
        type: TransactionType,
        amountCents: Long,
        note: String,
        categoryId: Long?,
        timestamp: Long?,
        repeat: RepeatFrequency?,
    ) -> Unit,
    onDelete: (Transaction) -> Unit,
    onDuplicate: (Transaction, Long) -> Unit,
    isSubscriptionsView: Boolean,
    onSubscriptionsViewChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onDraftChange: (TransactionDraft?) -> Unit,
    onSave: (
        original: Transaction?,
        type: TransactionType,
        amountCents: Long,
        note: String,
        categoryId: Long?,
        timestamp: Long?,
        repeat: RepeatFrequency?,
    ) -> Unit,
    modifier: Modifier = Modifier,
    // Reports how far the open sheet reaches up from the bottom of the screen, gap included.
    onSheetHeightChange: (Dp) -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val target = transition.targetState

    val hideKeyboard = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    val close = {
        hideKeyboard()
        onStopEditing()
        onTargetChange(null)
    }
    val backToDetails: (TransactionSheetTarget) -> Unit = { current ->
        hideKeyboard()
        onTargetChange(current.copy(mode = TransactionSheetMode.DETAILS))
    }

    val goBack = {
        if (target != null && target.mode == TransactionSheetMode.EDIT && target.returnsToDetails) {
            onStopEditing()
            backToDetails(target)
        } else {
            close()
        }
    }

    // Predictive back: the sheet narrows and leans away from the swiped edge while the gesture is held.
    // This changes its real bounds rather than just how it's drawn, so when the finger lifts the closing
    // morph starts from exactly where the sheet is. Cancelling springs it back.
    val backProgress = remember { Animatable(0f) }
    var backFromLeftEdge by remember { mutableStateOf(true) }
    val backScope = rememberCoroutineScope()
    val isFullyClosed = transition.currentState == null && transition.targetState == null
    LaunchedEffect(isFullyClosed) {
        if (isFullyClosed) backProgress.snapTo(0f)
    }
    PredictiveBackHandler(enabled = target != null) { events ->
        try {
            events.collect { event ->
                backFromLeftEdge = event.swipeEdge == BackEventCompat.EDGE_LEFT
                backProgress.snapTo(event.progress)
            }
            val staysOpen = target?.mode == TransactionSheetMode.EDIT && target.returnsToDetails
            goBack()
            // A closing sheet keeps its shape for the morph and is reset once gone; one that stays open
            // (edit back to details) eases back out.
            if (staysOpen) backScope.launch { backProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
        } catch (e: CancellationException) {
            backScope.launch { backProgress.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
            throw e
        }
    }

    val screenOverlay = remember { mutableStateOf<(@Composable BoxScope.() -> Unit)?>(null) }

    CompositionLocalProvider(LocalScreenOverlaySlot provides screenOverlay) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxSheetHeight =
            maxHeight -
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding() - 16.dp - FloatingSheetDefaults.Gap

        transition.AnimatedVisibility(visible = { it != null }, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(BottomSheetDefaults.ScrimColor)
                        .clickable(interactionSource = null, indication = null, onClick = close),
            )
        }

        transition.AnimatedVisibility(
            visible = { it != null },
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            // While closing the target is already null; keep drawing what was open.
            val shown = transition.targetState ?: transition.currentState ?: return@AnimatedVisibility
            CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides this) {
                SheetSurface(
                    surfaceKey =
                        when {
                            shown.opensFromMenuButton -> SHEET_MENU_SURFACE_KEY
                            shown.mode == TransactionSheetMode.HISTORY -> avatarSurfaceKey(shown.sourceTransactionId)
                            shown.ruleId != null -> sheetRuleSurfaceKey(shown.ruleId)
                            shown.payoutKey != null -> payoutSurfaceKey(shown.payoutKey, shown.fromPayoutsPage)
                            else -> sheetSurfaceKey(shown.transactionId)
                        },
                    maxHeight = maxSheetHeight,
                    isMorphing = transition.currentState != transition.targetState,
                    onDismiss = close,
                    onHeightChange = onSheetHeightChange,
                    backProgress = { backProgress.value },
                    backFromLeftEdge = { backFromLeftEdge },
                ) {
                    transition.AnimatedContent(
                        transitionSpec = {
                            (fadeIn(tween(durationMillis = 220, delayMillis = 90)) togetherWith fadeOut(tween(durationMillis = 90)))
                                .using(
                                    SizeTransform(clip = false) { _, _ ->
                                        spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                            visibilityThreshold = IntSize.VisibilityThreshold,
                                        )
                                    },
                                )
                        },
                        contentKey = { it?.let { state -> "${state.transactionId}_${state.ruleId}_${state.categoryId}_${state.payoutKey}_${state.mode}" } },
                    ) { state ->
                        if (state == null) return@AnimatedContent
                        val transaction = state.transactionId?.let { id -> transactions.firstOrNull { it.id == id } }
                        val rule = state.ruleId?.let { id -> recurringRules.firstOrNull { it.id == id } }
                        CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides this) {
                            if (state.mode == TransactionSheetMode.HISTORY) {
                                val category = state.categoryId?.let { id -> categories.firstOrNull { it.id == id } }
                                if (category != null) {
                                    CategoryHistoryContent(
                                        category = category,
                                        transactions = transactions.filter { it.categoryId == category.id },
                                    )
                                }
                            } else if (state.mode == TransactionSheetMode.MENU) {
                                MenuSheetContent(
                                    isSubscriptionsView = isSubscriptionsView,
                                    onSubscriptionsViewChange = { subscriptions ->
                                        onSubscriptionsViewChange(subscriptions)
                                        onTargetChange(null)
                                    },
                                    onOpenSettings = {
                                        onTargetChange(null)
                                        onOpenSettings()
                                    },
                                    onOpenSearch = {
                                        onTargetChange(null)
                                        onOpenSearch()
                                    },
                                    onOpenSummary = { onTargetChange(SummarySheetTarget) },
                                )
                            } else if (state.mode == TransactionSheetMode.SUMMARY) {
                                SummaryContent(
                                    transactions = transactions,
                                    categories = categories,
                                    recurringRules = recurringRules,
                                )
                            } else if (state.payoutKey != null) {
                                val payout = payoutState.payouts.firstOrNull { it.key == state.payoutKey }
                                if (payout != null) {
                                    PayoutDetailsContent(
                                        payout = payout,
                                        category = remember(categories, transactions) { PayoutMatcher.categoryFor(categories, transactions) },
                                        fromPayoutsPage = state.fromPayoutsPage,
                                        linkedDeposit = payoutState.linkedDeposits[payout.key],
                                        candidates = remember(payout, transactions) { PayoutMatcher.candidates(payout, transactions) },
                                        onShowDeposit = payoutState.onShowDeposit,
                                        onLink = {
                                            onTargetChange(null)
                                            payoutState.onLink(payout, it)
                                        },
                                        onUnlink = {
                                            onTargetChange(null)
                                            payoutState.onUnlink(payout)
                                        },
                                        onAddDeposit = {
                                            onTargetChange(null)
                                            payoutState.onAddDeposit(payout)
                                        },
                                    )
                                }
                            } else if (state.ruleId != null) {
                                // Gone once stopped; the sheet is closing by then.
                                if (rule != null && state.mode == TransactionSheetMode.EDIT) {
                                    // Edited like a transaction placed at its next occurrence.
                                    TransactionEditContent(
                                        transaction =
                                            Transaction(
                                                id = 0,
                                                type = rule.type,
                                                amountCents = rule.amountCents,
                                                note = rule.note,
                                                timestamp = rule.nextDueAt,
                                                categoryId = rule.categoryId,
                                            ),
                                        categories = categories,
                                        keyPrefix = ruleKeyPrefix(rule.id),
                                        initialRepeat = rule.frequency,
                                        onSave = { type, amountCents, note, categoryId, timestamp, repeat ->
                                            onRenewRule(rule, type, amountCents, note, categoryId, timestamp, repeat)
                                            onTargetChange(null)
                                        },
                                    )
                                } else if (rule != null) {
                                    SuggestionDetailsContent(
                                        rule = rule,
                                        category = rule.categoryId?.let { id -> categories.firstOrNull { it.id == id } },
                                        onConfirm = {
                                            onConfirmRule(rule)
                                            onTargetChange(null)
                                        },
                                        onStop = {
                                            onStopRule(rule.id)
                                            onTargetChange(null)
                                        },
                                        onEdit = {
                                            onTargetChange(state.copy(mode = TransactionSheetMode.EDIT, returnsToDetails = true))
                                        },
                                        onSkip = {
                                            onSkipRule(rule)
                                            onTargetChange(null)
                                        },
                                    )
                                }
                            } else if (state.mode == TransactionSheetMode.DETAILS && transaction != null) {
                                TransactionDetailsContent(
                                    transaction = transaction,
                                    category = transaction.categoryId?.let { id -> categories.firstOrNull { it.id == id } },
                                    balanceAfterCents = balanceAfter(transaction),
                                    payout = transaction.payoutKey?.let { key -> payoutState.payouts.firstOrNull { it.key == key } },
                                    onShowPayout = payoutState.onShowPayout,
                                    onEdit = {
                                        onStartEditing(transaction)
                                        onTargetChange(state.copy(mode = TransactionSheetMode.EDIT, returnsToDetails = true))
                                    },
                                    onDelete = {
                                        onTargetChange(null)
                                        onDelete(transaction)
                                    },
                                    onDuplicate = { timestamp ->
                                        onTargetChange(null)
                                        onDuplicate(transaction, timestamp)
                                    },
                                )
                            } else {
                                TransactionEditContent(
                                    transaction = transaction,
                                    newTransactionType = state.newType,
                                    categories = categories,
                                    balanceCents = balanceCents,
                                    onDraftChange = onDraftChange,
                                    onSave = { type, amountCents, note, categoryId, timestamp, repeat ->
                                        onSave(transaction, type, amountCents, note, categoryId, timestamp, repeat)
                                        if (state.returnsToDetails) {
                                            backToDetails(state)
                                        } else {
                                            hideKeyboard()
                                            onTargetChange(null)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Drawn last so it sits above the sheet and covers the whole screen.
        screenOverlay.value?.invoke(this)
    }
    }
}

// Floating sheet surface, inset from the screen edges. Dragging down (on the handle, or on the content once it is scrolled to
// the top) moves it with the finger; letting go far or fast enough closes it, otherwise it springs back.
@Composable
private fun SheetSurface(
    surfaceKey: String,
    maxHeight: Dp,
    // While opening, closing or switching layouts the shared pieces are drawn on their own layer
    // heading for fixed targets; dragging the sheet then would leave them behind, so drags wait.
    isMorphing: Boolean,
    onDismiss: () -> Unit,
    onHeightChange: (Dp) -> Unit,
    backProgress: () -> Float,
    backFromLeftEdge: () -> Boolean,
    content: @Composable () -> Unit,
) {
    val canDrag by rememberUpdatedState(!isMorphing)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { DISMISS_DISTANCE.toPx() }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    val settle: (Float) -> Unit = { velocity ->
        if (dragOffset > dismissThresholdPx || velocity > DISMISS_VELOCITY) {
            onDismiss()
        } else {
            scope.launch {
                animate(dragOffset, 0f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { value, _ ->
                    dragOffset = value
                }
            }
        }
    }

    val nestedScroll =
        remember {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    // Pulling back up while dragged: undo the drag before scrolling the content.
                    if (available.y < 0 && dragOffset > 0f) {
                        val consumed = maxOf(available.y, -dragOffset)
                        dragOffset += consumed
                        return Offset(0f, consumed)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    // Content already at the top: further downward drags move the sheet.
                    if (canDrag && available.y > 0 && source == NestedScrollSource.UserInput) {
                        dragOffset += available.y
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (dragOffset > 0f) {
                        settle(available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

    val shape = rememberFloatingSheetShape()
    Surface(
        modifier =
            Modifier
                .floatingSheetPadding()
                .layout { measurable, constraints ->
                    val progress = backProgress()
                    val narrowPx = (constraints.maxWidth * BACK_WIDTH_DROP * progress).roundToInt()
                    val placeable =
                        measurable.measure(
                            constraints.copy(
                                minWidth = (constraints.minWidth - narrowPx).coerceAtLeast(0),
                                maxWidth = constraints.maxWidth - narrowPx,
                            ),
                        )
                    val leanPx = (if (backFromLeftEdge()) 1f else -1f) * BACK_LEAN.toPx() * progress
                    layout(placeable.width + narrowPx, placeable.height) {
                        placeable.place(x = narrowPx / 2 + leanPx.roundToInt(), y = 0)
                    }
                }.onSizeChanged { size -> onHeightChange(with(density) { size.height.toDp() } + FloatingSheetDefaults.Gap) }
                .fillMaxWidth()
                .offset { IntOffset(0, dragOffset.roundToInt()) }
                .sheetSharedContainer(surfaceKey, shape)
                .heightIn(max = maxHeight),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier =
                Modifier
                    .nestedScroll(nestedScroll)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .draggable(
                            enabled = !isMorphing,
                            state = rememberDraggableState { delta -> dragOffset = (dragOffset + delta).coerceAtLeast(0f) },
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity -> settle(velocity) },
                        ).padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(width = 32.dp, height = 4.dp)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(2.dp)),
                )
            }
            content()
        }
    }
}

private val DISMISS_DISTANCE = 120.dp

// How much a predictive back gesture narrows and shifts the sheet at full progress.
private const val BACK_WIDTH_DROP = 0.1f
private val BACK_LEAN = 16.dp
private const val DISMISS_VELOCITY = 1800f
