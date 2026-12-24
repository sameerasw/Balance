package com.sameerasw.balance.island

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.ui.theme.GoogleSansFlex
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.island.sdk.HostInfo
import com.sameerasw.island.sdk.compose.islandSnapshot

data class PayoutIslandState(
    val amount: String,
    val isUpcoming: Boolean,
    val expected: String?,
    val destination: String?,
    val lastPayout: String?,
) {
    companion object {
        fun from(payouts: List<GumroadPayout>): PayoutIslandState? {
            val next = payouts.filter { it.isUpcoming }.minByOrNull { it.createdAt }
            val last = payouts.filter { it.isCompleted }.maxByOrNull { it.createdAt }
            val shown = next ?: last ?: return null
            return PayoutIslandState(
                amount = GumroadFormat.money(shown.amountCents, shown.currency),
                isUpcoming = next != null,
                expected = next?.let { GumroadFormat.date(it.createdAt) },
                destination = shown.destination,
                lastPayout = last?.let { "${GumroadFormat.money(it.amountCents, it.currency)} · ${GumroadFormat.date(it.createdAt)}" },
            )
        }
    }
}

private val PayoutIslandState.labelRes: Int
    get() = if (isUpcoming) R.string.gumroad_island_available else R.string.gumroad_island_last

@Composable
fun PayoutIslandCard(
    state: PayoutIslandState,
    host: HostInfo?,
    onSnapshot: (Bitmap) -> Unit,
) {
    val ink = if (host?.darkTheme != false) Color.White else Color.Black
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .islandSnapshot(onSnapshot = onSnapshot)
                .padding(14.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.rounded_shopping_bag_24),
            contentDescription = null,
            tint = Color(host?.accent ?: 0xFFFFFFFF.toInt()),
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = state.amount,
            style = TextStyle(color = ink, fontFamily = GoogleSansFlexRounded, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(state.labelRes),
            style = TextStyle(color = ink.copy(alpha = 0.7f), fontFamily = GoogleSansFlex, fontSize = 13.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PayoutIslandDetail(
    state: PayoutIslandState,
    host: HostInfo?,
    onOpenApp: () -> Unit,
    onHeight: (Int) -> Unit,
    onSnapshot: (Bitmap) -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val clearTop = with(density) { (host?.cameraClearancePx ?: 0).toDp() }
    val outset = with(density) { (host?.outsetPx ?: 0).toDp() }
    val sidePadding = with(density) { (host?.expandedPaddingPx ?: 0).toDp() } + outset + 10.dp
    val corner = with(density) { (host?.cornerPx ?: 0).toDp() }
    val ink = if (host?.darkTheme != false) Color.White else Color.Black
    val small = TextStyle(color = ink.copy(alpha = 0.7f), fontFamily = GoogleSansFlex, fontSize = 13.sp)

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .onSizeChanged { onHeight(it.height) }
                .islandSnapshot(onSnapshot = onSnapshot)
                .clip(RoundedCornerShape(corner))
                .clickable {
                    HapticUtil.performUIHaptic(view)
                    onOpenApp()
                }.padding(horizontal = sidePadding)
                .padding(top = clearTop, bottom = 16.dp + outset),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = state.amount,
            style = TextStyle(color = ink, fontFamily = GoogleSansFlexRounded, fontWeight = FontWeight.Bold, fontSize = 36.sp),
            maxLines = 1,
        )
        Text(stringResource(state.labelRes), style = small)
        Spacer(Modifier.height(12.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ink.copy(alpha = 0.1f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.expected?.let { DetailLine(stringResource(R.string.gumroad_expected), it, small, ink) }
            state.destination?.let { DetailLine(stringResource(R.string.gumroad_paid_to), it, small, ink) }
            state.lastPayout?.let { DetailLine(stringResource(R.string.gumroad_island_last), it, small, ink) }
        }
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
    style: TextStyle,
    ink: Color,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = style)
        Spacer(Modifier.width(12.dp))
        Text(text = value, style = style.copy(color = ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
