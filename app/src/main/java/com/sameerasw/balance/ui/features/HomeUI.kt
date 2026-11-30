package com.sameerasw.balance.ui.features

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.PullTitleText
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.utils.FormatUtil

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
fun HomeScreen(balance: Double = 0.0) {
    val headerState = rememberPullTitleHeaderState()

    ScreenColumn(nestedScrollConnection = headerState.nestedScrollConnection) {
        PullTitleHeader(
            title = FormatUtil.formatAmount(balance),
            caption = stringResource(R.string.home_header_caption),
            state = headerState,
        )

        SectionLabel(stringResource(R.string.home_section_accounts))

        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_account_balance_24,
                title = stringResource(R.string.home_empty_accounts_title),
                description = stringResource(R.string.home_empty_accounts_desc),
                showToggle = false,
            )
        }
    }
}

@Composable
fun ActivityScreen(
    moneyIn: Double = 0.0,
    moneyOut: Double = 0.0,
) {
    val headerState = rememberPullTitleHeaderState()

    ScreenColumn(nestedScrollConnection = headerState.nestedScrollConnection) {
        PullTitleHeader(
            caption = stringResource(R.string.nav_activity),
            state = headerState,
        ) { style ->
            PullTitleText(
                text = "+" + FormatUtil.formatAmount(moneyIn),
                style = style,
                color = MaterialTheme.colorScheme.primary,
            )
            PullTitleText(
                text = "−" + FormatUtil.formatAmount(moneyOut),
                style = style,
                color = MaterialTheme.colorScheme.error,
            )
        }

        SectionLabel(stringResource(R.string.activity_section_recent))

        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_history_24,
                title = stringResource(R.string.activity_empty_title),
                description = stringResource(R.string.activity_empty_desc),
                showToggle = false,
            )
        }
    }
}
