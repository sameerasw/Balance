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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.sameerasw.balance.coffee.CoffeeViewModel
import com.sameerasw.balance.coffee.notifications.CoffeeNotifications
import com.sameerasw.balance.coffee.ui.CoffeePage
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.GumroadViewModel
import com.sameerasw.balance.gumroad.data.PayoutSource
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.gumroad.ui.ConnectPage
import com.sameerasw.balance.gumroad.ui.GumroadPage
import com.sameerasw.balance.gumroad.ui.GumroadSection
import com.sameerasw.balance.gumroad.widget.GumroadWidget
import com.sameerasw.balance.island.BalanceIslandService
import com.sameerasw.balance.reminders.DailyReminder
import com.sameerasw.balance.sponsors.SponsorsViewModel
import com.sameerasw.balance.sponsors.notifications.SponsorNotifications
import com.sameerasw.balance.sponsors.ui.SponsorsPage
import com.sameerasw.balance.ui.activities.SettingsActivity
import com.sameerasw.balance.ui.components.BlurredScreen
import com.sameerasw.balance.ui.components.FabMenuAction
import com.sameerasw.balance.ui.components.LockScreen
import com.sameerasw.balance.ui.components.MainFab
import com.sameerasw.balance.ui.components.PagerToolbar
import com.sameerasw.balance.ui.components.PagerToolbarBottomInset
import com.sameerasw.balance.ui.components.PagerToolbarBottomMargin
import com.sameerasw.balance.ui.components.PagerToolbarHeight
import com.sameerasw.balance.ui.components.UndoChip
import com.sameerasw.balance.ui.features.HomeScreen
import com.sameerasw.balance.ui.features.SettingsTab
import com.sameerasw.balance.ui.sheets.LocalSheetSharedTransitionScope
import com.sameerasw.balance.ui.sheets.PayoutSheetState
import com.sameerasw.balance.ui.sheets.SummarySheetTarget
import com.sameerasw.balance.ui.sheets.TransactionSheetHost
import com.sameerasw.balance.ui.sheets.TransactionSheetMode
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget
import com.sameerasw.balance.ui.sheets.categoryHistoryTarget
import com.sameerasw.balance.ui.sheets.payoutTarget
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
    private val notificationOpenSponsors = mutableStateOf(false)
    private val notificationOpenCoffee = mutableStateOf(false)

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
        if (intent?.getBooleanExtra(SponsorNotifications.EXTRA_OPEN_SPONSORS, false) == true) {
            intent.removeExtra(SponsorNotifications.EXTRA_OPEN_SPONSORS)
            notificationOpenSponsors.value = true
        }
        if (intent?.getBooleanExtra(CoffeeNotifications.EXTRA_OPEN_COFFEE, false) == true) {
            intent.removeExtra(CoffeeNotifications.EXTRA_OPEN_COFFEE)
            notificationOpenCoffee.value = true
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
            val sponsorsViewModel: SponsorsViewModel = viewModel()
            val coffeeViewModel: CoffeeViewModel = viewModel()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer =
                    LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.check(context)
                            gumroadViewModel.sync()
                            gumroadViewModel.syncSponsors()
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
            val savedSponsors by sponsorsViewModel.saved.collectAsState()
            // GitHub and Buy Me a Coffee only get a page once connected
            val tabs =
                listOfNotNull(
                    SettingsTab.BALANCE,
                    SettingsTab.GUMROAD,
                    SettingsTab.SPONSORS.takeIf { savedSponsors != null },
                    SettingsTab.COFFEE.takeIf { coffeeViewModel.isConnected },
                )
            val sponsorsPage = tabs.indexOf(SettingsTab.SPONSORS).takeIf { it >= 0 }
            val coffeePage = tabs.indexOf(SettingsTab.COFFEE).takeIf { it >= 0 }
            val pagerState = rememberPagerState { tabs.size }
            val scope = rememberCoroutineScope()
            var gumroadSection by remember { mutableStateOf(GumroadSection.PAYOUTS) }
            LaunchedEffect(pagerState.settledPage) {
                if (pagerState.settledPage != GUMROAD_PAGE) gumroadSection = GumroadSection.PAYOUTS
            }
            var isDatePickerOpen by remember { mutableStateOf(false) }
            var isFabMenuOpen by remember { mutableStateOf(false) }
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
                    pagerState.scrollToPage(GUMROAD_PAGE)
                    gumroadSection = GumroadSection.PAYOUTS
                    widgetOpenPayouts.value = false
                    BalanceIslandService.pendingOpenPayouts.value = false
                    sheetTarget = null
                }
            }
            val isSalesPending = notificationOpenSales.value
            LaunchedEffect(isSalesPending) {
                if (isSalesPending) {
                    pagerState.scrollToPage(GUMROAD_PAGE)
                    gumroadSection = GumroadSection.SALES
                    notificationOpenSales.value = false
                    sheetTarget = null
                    gumroadViewModel.refreshSales(force = true)
                }
            }
            val isSponsorsPending = notificationOpenSponsors.value
            LaunchedEffect(isSponsorsPending) {
                if (isSponsorsPending) {
                    if (sponsorsPage != null) pagerState.scrollToPage(sponsorsPage)
                    notificationOpenSponsors.value = false
                    sheetTarget = null
                }
            }
            val isCoffeePending = notificationOpenCoffee.value
            LaunchedEffect(isCoffeePending) {
                if (isCoffeePending) {
                    if (coffeePage != null) pagerState.scrollToPage(coffeePage)
                    notificationOpenCoffee.value = false
                    sheetTarget = null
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
                        BackHandler(enabled = isFabMenuOpen) { isFabMenuOpen = false }
                        LaunchedEffect(isOnHome, sheetTarget) {
                            if (!isOnHome || sheetTarget != null) isFabMenuOpen = false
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
                                userScrollEnabled = sheetTarget == null && viewModel.searchQuery == null && !isDatePickerOpen && !isFabMenuOpen,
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
                                } else if (page == sponsorsPage) {
                                    SponsorsPage(
                                        viewModel = sponsorsViewModel,
                                        payouts = gumroadViewModel.sponsorPayouts,
                                        linkedKeys = gumroadViewModel.linkedDeposits.keys,
                                        isActive = pagerState.settledPage == page,
                                        sheetTransition = sheetTransition,
                                        onPayoutClick = { openTarget(payoutTarget(it.key, fromPayoutsPage = true)) },
                                        modifier = scrollContentModifier,
                                    )
                                } else if (page == coffeePage) {
                                    CoffeePage(
                                        viewModel = coffeeViewModel,
                                        isActive = pagerState.settledPage == page,
                                        modifier = scrollContentModifier,
                                    )
                                } else if (!isGumroadConnected) {
                                    ConnectPage(
                                        isConnecting = gumroadViewModel.isConnecting,
                                        error = gumroadViewModel.connectError,
                                        onConnect = gumroadViewModel::connect,
                                    )
                                } else {
                                    GumroadPage(
                                        viewModel = gumroadViewModel,
                                        section = gumroadSection,
                                        onSectionChange = { gumroadSection = it },
                                        isActive = pagerState.settledPage == page,
                                        sheetTransition = sheetTransition,
                                        onPayoutClick = { openTarget(payoutTarget(it.key, fromPayoutsPage = true)) },
                                        modifier = scrollContentModifier,
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isFabMenuOpen, enter = fadeIn(), exit = fadeOut()) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(BottomSheetDefaults.ScrimColor)
                                            .clickable(interactionSource = null, indication = null) { isFabMenuOpen = false },
                                )
                            }

                            val openSettings = {
                                isFabMenuOpen = false
                                val tab = tabs.getOrNull(pagerState.currentPage) ?: SettingsTab.BALANCE
                                context.startActivity(SettingsActivity.intent(context, tab))
                            }
                            PagerToolbar(
                                tabs = tabs.map { it.toolbarTab },
                                position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                                onSelect = { page ->
                                    isFabMenuOpen = false
                                    if (page != HOME_PAGE) viewModel.searchQuery = null
                                    scope.launch { pagerState.animateScrollToPage(page) }
                                },
                                onHold = openSettings,
                                floatingActionButton = {
                                    MainFab(
                                        actions =
                                            listOf(
                                                FabMenuAction(R.string.settings_title, R.drawable.rounded_settings_24, onClick = openSettings),
                                                FabMenuAction(R.string.menu_search, R.drawable.rounded_search_24) { viewModel.searchQuery = "" },
                                                if (viewModel.isSubscriptionsView) {
                                                    FabMenuAction(R.string.menu_view_all, R.drawable.rounded_history_24) {
                                                        viewModel.isSubscriptionsView = false
                                                    }
                                                } else {
                                                    FabMenuAction(R.string.menu_view_subscriptions, R.drawable.rounded_repeat_24) {
                                                        viewModel.isSubscriptionsView = true
                                                    }
                                                },
                                                FabMenuAction(R.string.menu_summary, R.drawable.rounded_insights_24) { openTarget(SummarySheetTarget) },
                                                FabMenuAction(R.string.transaction_new_withdrawal, R.drawable.rounded_remove_24, isPrimary = true) {
                                                    openSheet(null, TransactionSheetMode.EDIT, TransactionType.WITHDRAWAL)
                                                },
                                                FabMenuAction(R.string.transaction_new_deposit, R.drawable.rounded_add_24, isPrimary = true) {
                                                    openSheet(null, TransactionSheetMode.EDIT, TransactionType.DEPOSIT)
                                                },
                                            ),
                                        isExpanded = isFabMenuOpen,
                                        onExpandedChange = { isFabMenuOpen = it },
                                        onOpenSettings = openSettings,
                                        settingsFraction = {
                                            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
                                        },
                                        isSettings = !isOnHome,
                                        sheetTransition = sheetTransition,
                                    )
                                },
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(bottom = PagerToolbarBottomMargin - PagerToolbarBottomInset)
                                        .offset { IntOffset(0, fabOffsetY.toInt()) }
                                        .graphicsLayer { alpha = entranceProgress.value.coerceIn(0f, 1f) },
                            )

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
                                        .padding(bottom = PagerToolbarBottomMargin + PagerToolbarHeight + 12.dp),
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
                                    payouts = gumroadViewModel.payouts + gumroadViewModel.sponsorPayouts,
                                    linkedDeposits = gumroadViewModel.linkedDeposits,
                                    onLink = gumroadViewModel::link,
                                    onUnlink = gumroadViewModel::unlink,
                                    onAddDeposit = { payout ->
                                        gumroadViewModel.addDeposit(payout)
                                        HapticUtil.performCreatedHaptic(rootView)
                                    },
                                    onShowPayout = {
                                        val page = if (it.source == PayoutSource.GITHUB) sponsorsPage else GUMROAD_PAGE
                                        jumpTo(page ?: HOME_PAGE, payoutTarget(it.key, fromPayoutsPage = page != null))
                                    },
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
private const val GUMROAD_PAGE = 1

// Matches BlurredScreen's own resting height, so nothing jumps when the override takes over.
private val RESTING_BOTTOM_BLUR_EXTRA = 96.dp

// How far above an open sheet's top edge the blur reaches. The blur fades out towards its top, so it
// has to reach well past the sheet for the area right above it to still be properly soft.
private val SHEET_BLUR_OVERREACH = 320.dp
