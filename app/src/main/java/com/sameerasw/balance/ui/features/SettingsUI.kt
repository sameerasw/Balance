package com.sameerasw.balance.ui.features

import android.widget.Toast
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.sameerasw.balance.R
import com.sameerasw.balance.coffee.ui.CoffeeSettings
import com.sameerasw.balance.gumroad.ui.GumroadSettings
import com.sameerasw.balance.sponsors.ui.SponsorsSettings
import com.sameerasw.balance.ui.components.PagerToolbar
import com.sameerasw.balance.ui.components.PagerToolbarBottomInset
import com.sameerasw.balance.ui.components.PagerToolbarBottomMargin
import com.sameerasw.balance.ui.components.PagerToolbarButton
import com.sameerasw.balance.ui.components.PagerToolbarHeight
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.ToolbarTab
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.core.sheets.InfoBottomSheet
import com.sameerasw.balance.viewmodels.MainViewModel
import kotlinx.coroutines.launch

enum class SettingsTab(
    val toolbarTab: ToolbarTab,
) {
    BALANCE(ToolbarTab(R.string.app_name, R.drawable.ic_stat_name)),
    GUMROAD(ToolbarTab(R.string.gumroad, R.drawable.ic_gumroad_glyph)),
    SPONSORS(ToolbarTab(R.string.sponsors_tab, R.drawable.brand_github)),
    COFFEE(ToolbarTab(R.string.coffee_tab, R.drawable.rounded_local_cafe_24)),
    APP(ToolbarTab(R.string.settings_tab_app, R.drawable.rounded_settings_24)),
}

@Composable
fun BoxScope.SettingsScreen(
    viewModel: MainViewModel,
    initialTab: SettingsTab,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = initialTab.ordinal) { SettingsTab.entries.size }
    val isDeveloperModeEnabled by viewModel.isDeveloperModeEnabled
    var showInfo by remember { mutableStateOf(false) }

    HorizontalPager(state = pagerState) { page ->
        when (SettingsTab.entries[page]) {
            SettingsTab.BALANCE -> BalanceSettings(viewModel, modifier)
            SettingsTab.GUMROAD -> GumroadSettings(isDeveloperModeEnabled, modifier)
            SettingsTab.SPONSORS ->
                SettingsPage(title = stringResource(R.string.sponsors_title), modifier = modifier) {
                    SponsorsSettings(isDeveloperModeEnabled)
                }
            SettingsTab.COFFEE ->
                SettingsPage(title = stringResource(R.string.coffee_title), modifier = modifier) {
                    CoffeeSettings(isDeveloperModeEnabled)
                }
            SettingsTab.APP -> AppSettings(viewModel, modifier)
        }
    }

    PagerToolbar(
        tabs = SettingsTab.entries.map { it.toolbarTab },
        position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
        onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
        floatingActionButton = {
            PagerToolbarButton(iconRes = R.drawable.rounded_info_24, labelRes = R.string.settings_info, onClick = { showInfo = true })
        },
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = PagerToolbarBottomMargin - PagerToolbarBottomInset),
    )

    if (showInfo) {
        InfoBottomSheet(
            onAvatarLongClick = {
                val isEnabled = !isDeveloperModeEnabled
                viewModel.setDeveloperModeEnabled(context, isEnabled)
                val messageRes = if (isEnabled) R.string.developer_options_enabled_toast else R.string.developer_options_disabled_toast
                Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = { showInfo = false },
        )
    }
}

@Composable
fun SettingsPage(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val headerState = rememberPullTitleHeaderState()
    ScreenColumn(modifier = modifier, nestedScrollConnection = headerState.nestedScrollConnection) {
        PullTitleHeader(title = title, state = headerState)
        content()
        // Clears the toolbar floating over the end of the page
        Spacer(modifier = Modifier.height(PagerToolbarBottomMargin + PagerToolbarHeight))
    }
}
