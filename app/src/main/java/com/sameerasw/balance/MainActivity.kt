package com.sameerasw.balance

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.zIndex
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.ui.components.BalanceFloatingToolbar
import com.sameerasw.balance.ui.components.ToolbarItem
import com.sameerasw.balance.ui.features.ActivityScreen
import com.sameerasw.balance.ui.features.HomeScreen
import com.sameerasw.balance.ui.features.SettingsScreen
import com.sameerasw.balance.ui.modifiers.BlurDirection
import com.sameerasw.balance.ui.modifiers.progressiveBlur
import com.sameerasw.balance.ui.sheets.AddTransactionSheet
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.balance.utils.setupEdgeToEdge
import com.sameerasw.balance.viewmodels.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
            val view = LocalView.current
            val density = LocalDensity.current
            val scope = rememberCoroutineScope()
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
            val monthInCents by viewModel.projectedMonthInCents
            val monthOutCents by viewModel.projectedMonthOutCents
            val transactions by viewModel.transactions
            var showAddTransactionSheet by remember { mutableStateOf(false) }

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

            val pagerState = rememberPagerState(pageCount = { 3 })

            LaunchedEffect(pagerState) {
                var isFirst = true
                snapshotFlow { pagerState.currentPage }.collect {
                    if (isFirst) isFirst = false else HapticUtil.performHeavyHaptic(view)
                }
            }

            val toolbarItems =
                listOf(
                    ToolbarItem(
                        iconRes = R.drawable.rounded_home_24,
                        labelRes = R.string.nav_home,
                        onClick = { scope.launch { pagerState.animateScrollToPage(0, animationSpec = tween(300)) } },
                    ),
                    ToolbarItem(
                        iconRes = R.drawable.rounded_receipt_long_24,
                        labelRes = R.string.nav_activity,
                        onClick = { scope.launch { pagerState.animateScrollToPage(1, animationSpec = tween(300)) } },
                    ),
                    ToolbarItem(
                        iconRes = R.drawable.rounded_settings_24,
                        labelRes = R.string.settings_title,
                        onClick = { scope.launch { pagerState.animateScrollToPage(2, animationSpec = tween(300)) } },
                    ),
                )

            BalanceTheme(pitchBlackTheme = isPitchBlackThemeEnabled) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) { _ ->
                    val blurRadius = if (isBlurEnabled) 40f else 0f
                    val statusBarHeightPx =
                        with(density) {
                            WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
                        }
                    val contentOffsetY = with(density) { (1f - entranceProgress.value) * 300.dp.toPx() }
                    val toolbarOffsetY = with(density) { (1f - entranceProgress.value) * 150.dp.toPx() }

                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .progressiveBlur(
                                    blurRadius = blurRadius,
                                    height = statusBarHeightPx * 1.15f,
                                    direction = BlurDirection.TOP,
                                ),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .progressiveBlur(
                                        blurRadius = blurRadius,
                                        height = with(density) { 150.dp.toPx() },
                                        direction = BlurDirection.BOTTOM,
                                    )
                                    .offset { IntOffset(0, contentOffsetY.toInt()) }
                                    .graphicsLayer { alpha = entranceProgress.value.coerceIn(0f, 1f) },
                            verticalAlignment = Alignment.Top,
                        ) { page ->
                            when (page) {
                                0 -> HomeScreen(balanceCents = balanceCents)
                                1 ->
                                    ActivityScreen(
                                        monthInCents = monthInCents,
                                        monthOutCents = monthOutCents,
                                        transactions = transactions,
                                    )
                                else -> SettingsScreen(viewModel = viewModel)
                            }
                        }

                        BalanceFloatingToolbar(
                            items = toolbarItems,
                            selectedIndex = pagerState.currentPage,
                            fabIconRes = R.drawable.rounded_plus_minus_24,
                            fabAction = { showAddTransactionSheet = true },
                            fabContentDescription = stringResource(R.string.transaction_new_title),
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset { IntOffset(0, toolbarOffsetY.toInt()) }
                                    .graphicsLayer { alpha = entranceProgress.value }
                                    .zIndex(1f),
                        )
                    }

                    if (showAddTransactionSheet) {
                        AddTransactionSheet(
                            onDismissRequest = {
                                viewModel.clearDraft()
                                showAddTransactionSheet = false
                            },
                            onDraftChange = viewModel::updateDraft,
                            onSave = { type, amountCents, note ->
                                viewModel.addTransaction(type, amountCents, note)
                            },
                        )
                    }
                }
            }
        }
    }
}
