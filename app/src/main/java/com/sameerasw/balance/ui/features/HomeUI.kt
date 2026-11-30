package com.sameerasw.balance.ui.features

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded

@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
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
fun HomeScreen() {
    ScreenColumn {
        Column(modifier = Modifier.padding(start = 8.dp, top = 32.dp, bottom = 8.dp)) {
            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = GoogleSansFlexRounded),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.home_total_balance),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "0.00",
                    style =
                        TextStyle(
                            fontFamily = GoogleSansFlexRounded,
                            fontSize = MaterialTheme.typography.displayMedium.fontSize,
                            lineHeight = MaterialTheme.typography.displayMedium.lineHeight,
                        ),
                )
            }
        }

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
fun ActivityScreen() {
    ScreenColumn {
        Text(
            text = stringResource(R.string.nav_activity),
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = GoogleSansFlexRounded),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 8.dp, top = 32.dp, bottom = 8.dp),
        )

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
