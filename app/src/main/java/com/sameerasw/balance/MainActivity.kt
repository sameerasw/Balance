package com.sameerasw.balance

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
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
import com.sameerasw.balance.ui.activities.SettingsActivity
import com.sameerasw.balance.ui.components.BlurredScreen
import com.sameerasw.balance.ui.components.LongPressFab
import com.sameerasw.balance.ui.components.LongPressFabBottomMargin
import com.sameerasw.balance.ui.features.HomeScreen
import com.sameerasw.balance.ui.sheets.AddTransactionSheet
import com.sameerasw.balance.ui.sheets.TransactionDetailsSheet
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.setupEdgeToEdge
import com.sameerasw.balance.viewmodels.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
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
            val isShowTimeEnabled by viewModel.isShowTimeEnabled
            var showTransactionSheet by remember { mutableStateOf(false) }
            // Held here rather than read from the view model, which clears it on save while the sheet is still closing.
            var sheetTransaction by remember { mutableStateOf<Transaction?>(null) }
            var detailsTransactionId by remember { mutableStateOf<Long?>(null) }
            val openEditor: (Transaction) -> Unit = { transaction ->
                if (!showTransactionSheet) {
                    sheetTransaction = transaction
                    viewModel.startEditing(transaction)
                    showTransactionSheet = true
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

            BalanceTheme(pitchBlackTheme = isPitchBlackThemeEnabled) {
                BlurredScreen(isBlurEnabled = isBlurEnabled) { scrollContentModifier ->
                    val contentOffsetY = with(density) { (1f - entranceProgress.value) * 300.dp.toPx() }
                    val fabOffsetY = with(density) { (1f - entranceProgress.value) * 150.dp.toPx() }

                    HomeScreen(
                        balanceCents = balanceCents,
                        monthSummaries = monthSummaries,
                        transactions = transactions,
                        categories = categories,
                        showTime = isShowTimeEnabled,
                        onTransactionClick = { detailsTransactionId = it.id },
                        onTransactionLongClick = openEditor,
                        modifier =
                            scrollContentModifier
                                .offset { IntOffset(0, contentOffsetY.toInt()) }
                                .graphicsLayer { alpha = entranceProgress.value.coerceIn(0f, 1f) },
                    )

                    LongPressFab(
                        iconRes = R.drawable.rounded_plus_minus_24,
                        contentDescription = stringResource(R.string.transaction_new_title),
                        onClick = {
                            sheetTransaction = null
                            showTransactionSheet = true
                        },
                        onLongClick = { context.startActivity(Intent(context, SettingsActivity::class.java)) },
                        onLongClickLabel = stringResource(R.string.settings_title),
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(bottom = LongPressFabBottomMargin)
                                .offset { IntOffset(0, fabOffsetY.toInt()) }
                                .graphicsLayer { alpha = entranceProgress.value.coerceIn(0f, 1f) },
                    )
                }

                // Looked up by id so the sheet always shows the latest saved version.
                transactions.firstOrNull { it.id == detailsTransactionId }?.let { transaction ->
                    key(transaction.id) {
                        TransactionDetailsSheet(
                            transaction = transaction,
                            category = transaction.categoryId?.let { id -> categories.firstOrNull { it.id == id } },
                            balanceAfterCents = viewModel.balanceAfter(transaction),
                            onEdit = {
                                detailsTransactionId = null
                                openEditor(transaction)
                            },
                            onDismissRequest = { detailsTransactionId = null },
                        )
                    }
                }

                if (showTransactionSheet) {
                    // Keyed so switching between new and edited transactions starts from fresh sheet state.
                    key(sheetTransaction?.id) {
                        val original = sheetTransaction
                        AddTransactionSheet(
                            transaction = original,
                            categories = categories,
                            balanceCents = balanceCents,
                            onDismissRequest = {
                                viewModel.clearDraft()
                                showTransactionSheet = false
                            },
                            onDraftChange = viewModel::updateDraft,
                            onSave = { type, amountCents, note, categoryId, timestamp ->
                                if (original != null) {
                                    viewModel.updateTransaction(original, type, amountCents, note, categoryId, timestamp)
                                } else {
                                    viewModel.addTransaction(type, amountCents, note, categoryId, timestamp)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
