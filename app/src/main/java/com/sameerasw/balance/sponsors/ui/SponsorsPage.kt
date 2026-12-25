package com.sameerasw.balance.sponsors.ui

import androidx.compose.animation.core.Transition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.gumroad.ui.GumroadRefreshBox
import com.sameerasw.balance.gumroad.ui.SegmentRow
import com.sameerasw.balance.gumroad.ui.SummaryCard
import com.sameerasw.balance.gumroad.ui.SummaryCardPager
import com.sameerasw.balance.gumroad.ui.gumroadContentPadding
import com.sameerasw.balance.gumroad.ui.payoutRows
import com.sameerasw.balance.gumroad.ui.segmentShape
import com.sameerasw.balance.gumroad.ui.statusRes
import com.sameerasw.balance.sponsors.SponsorsViewModel
import com.sameerasw.balance.sponsors.data.api.SavedSponsors
import com.sameerasw.balance.sponsors.data.api.SponsorActivityDto
import com.sameerasw.balance.sponsors.data.sponsorName
import com.sameerasw.balance.ui.features.SectionLabel
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget

@Composable
fun SponsorsPage(
    viewModel: SponsorsViewModel,
    payouts: List<GumroadPayout>,
    linkedKeys: Set<String>,
    isActive: Boolean,
    sheetTransition: Transition<TransactionSheetTarget?>,
    onPayoutClick: (GumroadPayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val saved by viewModel.saved.collectAsState()
    val current = saved ?: return
    val (upcoming, past) = remember(payouts) { payouts.partition { it.isUpcoming } }

    LaunchedEffect(isActive) {
        if (isActive) viewModel.refresh()
    }

    GumroadRefreshBox(isRefreshing = viewModel.isLoading, onRefresh = { viewModel.refresh(force = true) }) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = gumroadContentPadding(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "cards") { SponsorCards(current, upcoming, onPayoutClick) }
            viewModel.error?.let { error ->
                item(key = "error") {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }
            if (past.isNotEmpty()) {
                sectionLabel(R.string.gumroad_tab_payouts)
                payoutRows(past, 0, past.size, linkedKeys, sheetTransition, onPayoutClick)
            }
            if (current.recent.isNotEmpty()) {
                sectionLabel(R.string.sponsors_recent)
                itemsIndexed(current.recent, key = { _, sponsor -> sponsor.id }, contentType = { _, _ -> "sponsor" }) { index, sponsor ->
                    SponsorRow(
                        sponsor = sponsor,
                        shape = segmentShape(index, current.recent.size),
                        modifier =
                            Modifier
                                .animateItem()
                                .padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.sectionLabel(textRes: Int) {
    item(key = "label_$textRes", contentType = "label") {
        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)) {
            SectionLabel(stringResource(textRes))
        }
    }
}

@Composable
private fun SponsorCards(
    saved: SavedSponsors,
    upcoming: List<GumroadPayout>,
    onPayoutClick: (GumroadPayout) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SummaryCardPager(
        upcoming.map { payout ->
            SummaryCard(
                iconRes = R.drawable.rounded_payments_24,
                label = stringResource(payout.statusRes()),
                value = GumroadFormat.money(payout.amountCents, payout.currency),
                caption = GumroadFormat.date(payout.createdAt),
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
                onClick = { onPayoutClick(payout) },
            )
        } +
            listOf(
                SummaryCard(
                    iconRes = R.drawable.rounded_savings_24,
                    label = stringResource(R.string.sponsors_monthly_income),
                    value = GumroadFormat.money(saved.monthlyIncomeCents, "USD"),
                    caption = null,
                    containerColor = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer,
                ),
                SummaryCard(
                    iconRes = R.drawable.rounded_heart_smile_24,
                    label = stringResource(R.string.sponsors_active),
                    value = saved.sponsorCount.toString(),
                    caption = saved.login?.let { "@$it" },
                    containerColor = colors.tertiaryContainer,
                    contentColor = colors.onTertiaryContainer,
                ),
            ),
    )
}

@Composable
private fun SponsorRow(
    sponsor: SponsorActivityDto,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    SegmentRow(
        shape = shape,
        onClick = { sponsor.sponsor?.login?.let { uriHandler.openUri("https://github.com/$it") } },
        modifier = modifier,
    ) {
        SponsorAvatar(sponsor.sponsor?.avatarUrl)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sponsor.sponsorName ?: stringResource(R.string.sponsors_private),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = GumroadFormat.dateTime(sponsor.timestamp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = context.tierLabel(sponsor.sponsorsTier),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SponsorAvatar(url: String?) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.rounded_heart_smile_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(20.dp),
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
