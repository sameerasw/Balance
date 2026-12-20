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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.sameerasw.balance.island.BalanceIslandService
import com.sameerasw.balance.reminders.DailyReminder
import com.sameerasw.balance.ui.activities.SettingsActivity
import com.sameerasw.balance.ui.components.BlurredScreen
import com.sameerasw.balance.ui.components.LockScreen
import com.sameerasw.balance.ui.components.NewTransactionButtons
import com.sameerasw.balance.ui.components.NewTransactionButtonsBottomMargin
import com.sameerasw.balance.ui.components.NewTransactionButtonsHeight
import com.sameerasw.balance.ui.components.UndoChip
import com.sameerasw.balance.ui.features.HomeScreen
import com.sameerasw.balance.ui.sheets.LocalSheetAnimatedVisibilityScope
import com.sameerasw.balance.ui.sheets.LocalSheetSharedTransitionScope
import com.sameerasw.balance.ui.sheets.MenuSheetTarget
import com.sameerasw.balance.ui.sheets.TransactionSheetHost
import com.sameerasw.balance.ui.sheets.TransactionSheetMode
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget
import com.sameerasw.balance.ui.sheets.categoryHistoryTarget
import com.sameerasw.balance.ui.sheets.sheetSharedContainer
import com.sameerasw.balance.ui.sheets.sheetSurfaceKey
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.AppLock
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.balance.utils.setupEdgeToEdge
import com.sameerasw.balance.viewmodels.MainViewModel
import com.sameerasw.balance.widget.BalanceWidget
import kotlinx.coroutines.delay

class MainActivity : AppCompatActivity() {
    // Set when the widget's + or − opened the app; the new-transaction sheet opens on that side.
    private val widgetNewType = mutableStateOf<TransactionType?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readWidgetIntent(intent)
    }

    private fun readWidgetIntent(intent: Intent?) {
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

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer =
                    LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) viewModel.check(context)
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
            var pendingOpen by remember { mutableStateOf<Triple<Transaction?, TransactionSheetMode, TransactionType>?>(null) }
            val isSheetMorphing = sheetTransition.currentState != sheetTransition.targetState
            // newType only matters for a new transaction: which of the + / − buttons opened it.
            val openSheet: (Transaction?, TransactionSheetMode, TransactionType) -> Unit = { transaction, mode, newType ->
                when {
                    isSheetMorphing -> pendingOpen = Triple(transaction, mode, newType)
                    sheetTarget == null -> {
                        if (transaction != null && mode == TransactionSheetMode.EDIT) viewModel.startEditing(transaction)
                        sheetTarget = TransactionSheetTarget(transaction?.id, mode, newType = newType)
                    }
                }
            }
            val pendingWidgetType = widgetNewType.value
            LaunchedEffect(pendingWidgetType) {
                if (pendingWidgetType != null) {
                    widgetNewType.value = null
                    sheetTarget = null
                    openSheet(null, TransactionSheetMode.EDIT, pendingWidgetType)
                }
            }
            val pendingIslandType = BalanceIslandService.pendingNewTransactionType.value
            LaunchedEffect(pendingIslandType) {
                if (pendingIslandType != null) {
                    BalanceIslandService.pendingNewTransactionType.value = null
                    sheetTarget = null
                    openSheet(null, TransactionSheetMode.EDIT, pendingIslandType)
                }
            }
            LaunchedEffect(isSheetMorphing, sheetTarget) {
                val pending = pendingOpen
                if (!isSheetMorphing && sheetTarget == null && pending != null) {
                    pendingOpen = null
                    openSheet(pending.first, pending.second, pending.third)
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
                        // Back from the subscriptions view returns to all transactions. Registered before the
                        // screen so the sheet and any open picker, registered later, get back first.
                        BackHandler(enabled = viewModel.isSubscriptionsView && sheetTarget == null) {
                            viewModel.isSubscriptionsView = false
                        }
                        // Registered after the one above, so back leaves search first.
                        BackHandler(enabled = viewModel.searchQuery != null && sheetTarget == null) {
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

                            HomeScreen(
                                balanceCents = balanceCents,
                                monthSummaries = monthSummaries,
                                transactions = transactions,
                                suggestions = suggestedOccurrences,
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
                                modifier =
                                    scrollContentModifier
                                        .offset { IntOffset(0, contentOffsetY.toInt()) }
                                        .graphicsLayer { alpha = entranceProgress.value.coerceIn(0f, 1f) },
                            )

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
                                        .graphicsLayer { alpha = entranceProgress.value.coerceIn(0f, 1f) },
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
                            onOpenSettings = { context.startActivity(Intent(context, SettingsActivity::class.java)) },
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

// Matches BlurredScreen's own resting height, so nothing jumps when the override takes over.
private val RESTING_BOTTOM_BLUR_EXTRA = 96.dp

// How far above an open sheet's top edge the blur reaches. The blur fades out towards its top, so it
// has to reach well past the sheet for the area right above it to still be properly soft.
private val SHEET_BLUR_OVERREACH = 320.dp
