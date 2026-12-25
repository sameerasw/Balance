package com.sameerasw.balance

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.GumroadViewModel
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.gumroad.ui.ConnectPage
import com.sameerasw.balance.gumroad.ui.GumroadTab
import com.sameerasw.balance.gumroad.ui.PayoutsPage
import com.sameerasw.balance.gumroad.ui.SalesPage
import com.sameerasw.balance.gumroad.widget.GumroadWidget
import com.sameerasw.balance.island.BalanceIslandService
import com.sameerasw.balance.reminders.DailyReminder
import com.sameerasw.balance.ui.activities.SettingsActivity
import com.sameerasw.balance.ui.components.BlurredScreen
import com.sameerasw.balance.ui.components.LockScreen
import com.sameerasw.balance.ui.components.NewTransactionButtons
import com.sameerasw.balance.ui.components.NewTransactionButtonsBottomMargin
import com.sameerasw.balance.ui.components.NewTransactionButtonsHeight
import com.sameerasw.balance.ui.components.PagerToolbar
import com.sameerasw.balance.ui.components.PagerToolbarBottomInset
import com.sameerasw.balance.ui.components.UndoChip
import com.sameerasw.balance.ui.features.HomeScreen
import com.sameerasw.balance.ui.features.SettingsTab
import com.sameerasw.balance.ui.sheets.LocalSheetAnimatedVisibilityScope
import com.sameerasw.balance.ui.sheets.LocalSheetSharedTransitionScope
import com.sameerasw.balance.ui.sheets.MenuSheetTarget
import com.sameerasw.balance.ui.sheets.PayoutSheetState
import com.sameerasw.balance.ui.sheets.TransactionSheetHost
import com.sameerasw.balance.ui.sheets.TransactionSheetMode
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget
import com.sameerasw.balance.ui.sheets.categoryHistoryTarget
import com.sameerasw.balance.ui.sheets.payoutTarget
import com.sameerasw.balance.ui.sheets.sheetSharedContainer
import com.sameerasw.balance.ui.sheets.sheetSurfaceKey
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.AppLock
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.balance.utils.setupEdgeToEdge
import com.sameerasw.balance.viewmodels.MainViewModel
import com.sameerasw.balance.widget.BalanceWidget
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    // Set when the widget's + or − opened the app; the new-transaction sheet opens on that side.
    private val widgetNewType = mutableStateOf<TransactionType?>(null)
    private val widgetOpenPayouts = mutableStateOf(false)
    private val notificationOpenSales = mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readWidgetIntent(intent)
    }

    private fun readWidgetIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(GumroadWidget.EXTRA_OPEN_PAYOUTS, false) == true) {
            intent.removeExtra(GumroadWidget.EXTRA_OPEN_PAYOUTS)
            widgetOpenPayouts.value = true
        }
        if (intent?.getBooleanExtra(SaleNotifications.EXTRA_OPEN_SALES, false) == true) {
            intent.removeExtra(SaleNotifications.EXTRA_OPEN_SALES)
            notificationOpenSales.value = true
        }
        val type = intent?.getStringExtra(BalanceWidget.EXTRA_NEW_TRANSACTION_TYPE) ?: return
        intent.removeExtra(BalanceWidget.EXTRA_NEW_TRANSACTION_TYPE)
        widgetNewType.value = TransactionType.entries.firstOrNull { it.name == type }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) readWidgetIntent(intent)
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Re-arms the reminder in case its alarm was dropped (force stop, cleared data).
        DailyReminder.schedule(this)
        setupEdgeToEdge()

        splashScreen.setOnExitAnimationListener { provider ->
            try {
                ObjectAnimator.ofFloat(provider.view, "alpha", 1f, 0f).apply {
                    interpolator = FastOutSlowInInterpolator()
                    duration = 400
                    addListener(
                        object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) {
                                provider.remove()
                            }
                        },
                    )
                    start()
                }
            } catch (_: Exception) {
                provider.remove()
            }
        }

        setContent {
            val context = LocalContext.current
            val density = LocalDensity.current
            val viewModel: MainViewModel = viewModel()
            val gumroadViewModel: GumroadViewModel = viewModel()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer =
                    LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.check(context)
                            gumroadViewModel.sync()
                        }
                    }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val isPitchBlackThemeEnabled by viewModel.isPitchBlackThemeEnabled
            val isBlurEnabled by viewModel.isBlurEnabled
            val balanceCents by viewModel.projectedBalanceCents
            val monthSummaries by viewModel.monthSummaries
            val transactions by viewModel.transactions
            val categories by viewModel.categories
            val recurringRules by viewModel.recurringRules
            val suggestedOccurrences by viewModel.suggestedOccurrences
            val isShowTimeEnabled by viewModel.isShowTimeEnabled
            // What the transaction sheet is showing; null while it's closed.
            var sheetTarget by remember { mutableStateOf<TransactionSheetTarget?>(null) }
            var sheetHeight by remember { mutableStateOf(0.dp) }
            // One transition for the sheet drives the bubbles, the FAB and the sheet itself, which is what
            // lets the tapped bubble (or the FAB) morph into the sheet and back.
            val sheetTransition = updateTransition(sheetTarget, label = "transaction_sheet")
            // Mid-morph, opening another transaction would re-aim the running morph at a different bubble
            // halfway through; such a tap waits here and opens once the sheet has fully closed.
            var pendingOpen by remember { mutableStateOf<TransactionSheetTarget?>(null) }
            val isSheetMorphing = sheetTransition.currentState != sheetTransition.targetState
            val openTarget: (TransactionSheetTarget) -> Unit = { target ->
                when {
                    isSheetMorphing -> pendingOpen = target
                    sheetTarget == null -> {
                        pendingOpen = null
                        if (target.transactionId != null && target.mode == TransactionSheetMode.EDIT) {
                            transactions.firstOrNull { it.id == target.transactionId }?.let(viewModel::startEditing)
                        }
                        sheetTarget = target
                    }
                }
            }
            // newType only matters for a new transaction: which of the + / − buttons opened it.
            val openSheet: (Transaction?, TransactionSheetMode, TransactionType) -> Unit = { transaction, mode, newType ->
                openTarget(TransactionSheetTarget(transaction?.id, mode, newType = newType))
            }

            val isGumroadConnected = gumroadViewModel.isConnected
            val pagerState = rememberPagerState { 1 + if (isGumroadConnected) GumroadTab.entries.size else 1 }
            val scope = rememberCoroutineScope()
            var isDatePickerOpen by remember { mutableStateOf(false) }
            val jumpTo: (Int, TransactionSheetTarget) -> Unit = { page, target ->
                sheetTarget = null
                pendingOpen = target
                scope.launch { pagerState.animateScrollToPage(page) }
            }
            val pendingWidgetType = widgetNewType.value
            LaunchedEffect(pendingWidgetType) {
                if (pendingWidgetType != null) {
                    // Before clearing the value: that restarts this effect, which would cancel the scroll.
                    pagerState.scrollToPage(HOME_PAGE)
                    widgetNewType.value = null
                    sheetTarget = null
                    openSheet(null, TransactionSheetMode.EDIT, pendingWidgetType)
                }
            }
            val pendingIslandType = BalanceIslandService.pendingNewTransactionType.value
            LaunchedEffect(pendingIslandType) {
                if (pendingIslandType != null) {
                    pagerState.scrollToPage(HOME_PAGE)
                    BalanceIslandService.pendingNewTransactionType.value = null
                    sheetTarget = null
                    openSheet(null, TransactionSheetMode.EDIT, pendingIslandType)
                }
            }
            val isPayoutsPending = widgetOpenPayouts.value || BalanceIslandService.pendingOpenPayouts.value
            LaunchedEffect(isPayoutsPending) {
                if (isPayoutsPending) {
                    pagerState.scrollToPage(PAYOUTS_PAGE)
                    widgetOpenPayouts.value = false
                    BalanceIslandService.pendingOpenPayouts.value = false
                    sheetTarget = null
                }
            }
            val isSalesPending = notificationOpenSales.value
            LaunchedEffect(isSalesPending) {
                if (isSalesPending) {
                    pagerState.scrollToPage(SALES_PAGE)
                    notificationOpenSales.value = false
                    sheetTarget = null
                    gumroadViewModel.loadSales(refresh = true)
                }
            }
            LaunchedEffect(isSheetMorphing, sheetTarget) {
                val pending = pendingOpen
                if (!isSheetMorphing && sheetTarget == null && pending != null) {
                    snapshotFlow { pagerState.isScrollInProgress }.first { !it }
                    pendingOpen = null
                    openTarget(pending)
                }
            }

            val entranceProgress = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                delay(250)
                entranceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec =
                        tween(
                            durationMillis = 1200,
                            easing = CubicBezierEasing(0.2f, 0.0f, 0f, 1.0f),
                        ),
                )
            }

            val rootView = LocalView.current
            BalanceTheme(pitchBlackTheme = isPitchBlackThemeEnabled) {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSheetSharedTransitionScope provides this) {
                        val isOnHome = pagerState.currentPage == HOME_PAGE
                        BackHandler(enabled = !isOnHome && sheetTarget == null) {
                            scope.launch { pagerState.animateScrollToPage(HOME_PAGE) }
                        }
                        // Back from the subscriptions view returns to all transactions. Registered before the
                        // screen so the sheet and any open picker, registered later, get back first.
                        BackHandler(enabled = isOnHome && viewModel.isSubscriptionsView && sheetTarget == null) {
                            viewModel.isSubscriptionsView = false
                        }
                        // Registered after the one above, so back leaves search first.
                        BackHandler(enabled = isOnHome && viewModel.searchQuery != null && sheetTarget == null) {
                            viewModel.searchQuery = null
                        }

                        // While a sheet is open the bottom blur grows past its top edge, so the gaps around
                        // the floating sheet show softened content rather than sharp text.
                        val restingBlurHeight =
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + RESTING_BOTTOM_BLUR_EXTRA
                        val bottomBlurHeight by animateDpAsState(
                            targetValue =
                                if (sheetTarget != null) {
                                    maxOf(sheetHeight + SHEET_BLUR_OVERREACH, restingBlurHeight)
                                } else {
                                    restingBlurHeight
                                },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "bottom_blur_height",
                        )
                        BlurredScreen(isBlurEnabled = isBlurEnabled, bottomBlurHeight = bottomBlurHeight) { scrollContentModifier ->
                            val contentOffsetY = with(density) { (1f - entranceProgress.value) * 300.dp.toPx() }
                            val fabOffsetY = with(density) { (1f - entranceProgress.value) * 150.dp.toPx() }

                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                userScrollEnabled = sheetTarget == null && viewModel.searchQuery == null && !isDatePickerOpen,
                            ) { page ->
                                if (page == HOME_PAGE) {
                                    HomeScreen(
                                        balanceCents = balanceCents,
                                        monthSummaries = monthSummaries,
                                        transactions = transactions,
                                        suggestions = suggestedOccurrences,
                                        payouts = gumroadViewModel.timelinePayouts,
                                        recurringRules = recurringRules,
                                        categories = categories,
                                        showTime = isShowTimeEnabled,
                                        sheetTransition = sheetTransition,
                                        onTransactionClick = { openSheet(it, TransactionSheetMode.DETAILS, it.type) },
                                        onTransactionLongClick = { openSheet(it, TransactionSheetMode.EDIT, it.type) },
                                        isSubscriptionsView = viewModel.isSubscriptionsView,
                                        searchQuery = viewModel.searchQuery,
                                        onSearchQueryChange = { viewModel.searchQuery = it },
                                        subscriptionFrequency = viewModel.subscriptionFrequency,
                                        onSubscriptionFrequencyChange = { viewModel.subscriptionFrequency = it },
                                        onAvatarClick = { transaction ->
                                            if (!isSheetMorphing && sheetTarget == null && transaction.categoryId != null) {
                                                sheetTarget = categoryHistoryTarget(transaction)
                                            }
                                        },
                                        onSuggestionClick = { rule ->
                                            if (!isSheetMorphing && sheetTarget == null) {
                                                sheetTarget = TransactionSheetTarget(null, TransactionSheetMode.DETAILS, ruleId = rule.id)
                                            }
                                        },
                                        onPayoutClick = { openTarget(payoutTarget(it.key, fromPayoutsPage = false)) },
                                        onDatePickerOpenChange = { isDatePickerOpen = it },
                                        modifier =
                                            scrollContentModifier
                                                .offset { IntOffset(0, contentOffsetY.toInt()) }
                                                .graphicsLayer { alpha = entranceProgress.value.coerceIn(0f, 1f) },
                                    )
                                } else if (!isGumroadConnected) {
                                    ConnectPage(
                                        isConnecting = gumroadViewModel.isConnecting,
                                        error = gumroadViewModel.connectError,
                                        onConnect = gumroadViewModel::connect,
                                    )
                                } else {
                                    val isActive = pagerState.settledPage == page
                                    when (gumroadTabAt(page)) {
                                        GumroadTab.PAYOUTS ->
                                            PayoutsPage(
                                                viewModel = gumroadViewModel,
                                                sheetTransition = sheetTransition,
                                                onPayoutClick = { openTarget(payoutTarget(it.key, fromPayoutsPage = true)) },
                                                modifier = scrollContentModifier,
                                            )
                                        GumroadTab.SALES -> SalesPage(gumroadViewModel, isActive, scrollContentModifier)
                                    }
                                }
                            }

                            // 0 on Balance, 1 on any Gumroad page, in between while swiping.
                            val gumroadFraction by remember {
                                derivedStateOf { (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f) }
                            }
                            val areBalanceButtonsShown by remember { derivedStateOf { gumroadFraction < 1f } }
                            val isGumroadToolbarShown by remember { derivedStateOf { gumroadFraction > 0f } }

                            if (areBalanceButtonsShown) {
                                // Morphs into the sheet when adding a new transaction.
                                sheetTransition.AnimatedVisibility(
                                    // Only a brand-new transaction morphs out of the whole group; the menu, a suggestion and a
                                    // type's history have no transaction id either but open from elsewhere.
                                    visible = {
                                        !(it != null && it.transactionId == null && it.ruleId == null && it.mode == TransactionSheetMode.EDIT)
                                    },
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                    modifier =
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .windowInsetsPadding(WindowInsets.navigationBars)
                                            .padding(bottom = NewTransactionButtonsBottomMargin)
                                            .offset { IntOffset(0, fabOffsetY.toInt()) }
                                            .graphicsLayer {
                                                alpha = entranceProgress.value.coerceIn(0f, 1f) * (1f - gumroadFraction)
                                                translationY = gumroadFraction * size.height
                                            },
                                ) {
                                    CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides this) {
                                        NewTransactionButtons(
                                            onAdd = { type -> openSheet(null, TransactionSheetMode.EDIT, type) },
                                            onMenu = {
                                                if (!isSheetMorphing && sheetTarget == null) sheetTarget = MenuSheetTarget
                                            },
                                            sheetTransition = sheetTransition,
                                            modifier =
                                                Modifier.sheetSharedContainer(
                                                    sheetSurfaceKey(null),
                                                    RoundedCornerShape(NewTransactionButtonsHeight / 2),
                                                ),
                                        )
                                    }
                                }
                            }

                            if (isGumroadConnected && isGumroadToolbarShown) {
                                PagerToolbar(
                                    tabs = GumroadTab.entries.map { it.toolbarTab },
                                    // Stays on the first tab while swiping in from Balance
                                    position = { (pagerState.currentPage + pagerState.currentPageOffsetFraction - 1f).coerceAtLeast(0f) },
                                    onSelect = { tab -> scope.launch { pagerState.animateScrollToPage(PAYOUTS_PAGE + tab) } },
                                    buttonIconRes = R.drawable.rounded_settings_24,
                                    buttonLabelRes = R.string.settings_title,
                                    onButtonClick = { context.startActivity(SettingsActivity.intent(context, SettingsTab.GUMROAD)) },
                                    modifier =
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .windowInsetsPadding(WindowInsets.navigationBars)
                                            .padding(bottom = NewTransactionButtonsBottomMargin - PagerToolbarBottomInset)
                                            .graphicsLayer {
                                                alpha = gumroadFraction
                                                translationY = (1f - gumroadFraction) * size.height
                                            },
                                )
                            }

                            // Keyed by id so a second delete restarts the countdown.
                            val deleted = viewModel.recentlyDeleted
                            AnimatedVisibility(
                                visible = deleted != null,
                                enter = fadeIn() + slideInVertically { it },
                                exit = fadeOut() + slideOutVertically { it },
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(bottom = NewTransactionButtonsBottomMargin + NewTransactionButtonsHeight + 12.dp),
                            ) {
                                // Keeps the chip filled in while it slides away after the undo state clears.
                                var lastDeleted by remember { mutableStateOf(deleted) }
                                if (deleted != null) lastDeleted = deleted
                                lastDeleted?.let {
                                    key(it.id) {
                                        UndoChip(
                                            message = stringResource(R.string.transaction_deleted),
                                            onUndo = viewModel::undoDelete,
                                            onDismiss = viewModel::dismissUndo,
                                        )
                                    }
                                }
                            }
                        }

                        TransactionSheetHost(
                            onSheetHeightChange = { sheetHeight = it },
                            transition = sheetTransition,
                            transactions = transactions,
                            recurringRules = recurringRules,
                            categories = categories,
                            payoutState =
                                PayoutSheetState(
                                    payouts = gumroadViewModel.payouts,
                                    linkedDeposits = gumroadViewModel.linkedDeposits,
                                    onLink = gumroadViewModel::link,
                                    onUnlink = gumroadViewModel::unlink,
                                    onAddDeposit = { payout ->
                                        gumroadViewModel.addDeposit(payout)
                                        HapticUtil.performCreatedHaptic(rootView)
                                    },
                                    onShowPayout = { jumpTo(PAYOUTS_PAGE, payoutTarget(it.key, fromPayoutsPage = true)) },
                                    onShowDeposit = { jumpTo(HOME_PAGE, TransactionSheetTarget(it.id, TransactionSheetMode.DETAILS)) },
                                ),
                            balanceCents = balanceCents,
                            balanceAfter = viewModel::balanceAfter,
                            onTargetChange = { sheetTarget = it },
                            onStartEditing = viewModel::startEditing,
                            onStopEditing = viewModel::clearDraft,
                            onConfirmRule = { rule ->
                                viewModel.confirmRecurring(rule)
                                HapticUtil.performCreatedHaptic(rootView)
                            },
                            onStopRule = viewModel::stopRecurringRule,
                            onSkipRule = viewModel::skipRecurring,
                            onRenewRule = viewModel::renewRecurring,
                            onDelete = viewModel::deleteTransaction,
                            onDuplicate = { original, timestamp ->
                                viewModel.addTransaction(original.type, original.amountCents, original.note, original.categoryId, timestamp)
                                HapticUtil.performCreatedHaptic(rootView)
                            },
                            isSubscriptionsView = viewModel.isSubscriptionsView,
                            onSubscriptionsViewChange = { viewModel.isSubscriptionsView = it },
                            onOpenSettings = { context.startActivity(SettingsActivity.intent(context, SettingsTab.BALANCE)) },
                            onOpenSearch = { viewModel.searchQuery = "" },
                            onDraftChange = viewModel::updateDraft,
                            onSave = { original, type, amountCents, note, categoryId, timestamp, repeat ->
                                if (original != null) {
                                    viewModel.updateTransaction(original, type, amountCents, note, categoryId, timestamp, repeat)
                                } else {
                                    viewModel.addTransaction(type, amountCents, note, categoryId, timestamp, repeat)
                                    HapticUtil.performCreatedHaptic(rootView)
                                }
                            },
                        )
                    }
                }

                // Covers everything while locked, and asks to unlock as soon as it shows.
                val isLocked by AppLock.isLocked
                if (isLocked) {
                    LaunchedEffect(Unit) { AppLock.unlock(this@MainActivity) }
                    LockScreen(onUnlock = { AppLock.unlock(this@MainActivity) })
                }
            }
        }
    }
}

private const val HOME_PAGE = 0
private const val PAYOUTS_PAGE = 1
private const val SALES_PAGE = 2

private fun gumroadTabAt(page: Int): GumroadTab = GumroadTab.entries[(page - 1).coerceIn(GumroadTab.entries.indices)]

// Matches BlurredScreen's own resting height, so nothing jumps when the override takes over.
private val RESTING_BOTTOM_BLUR_EXTRA = 96.dp

// How far above an open sheet's top edge the blur reaches. The blur fades out towards its top, so it
// has to reach well past the sheet for the area right above it to still be properly soft.
private val SHEET_BLUR_OVERREACH = 320.dp
