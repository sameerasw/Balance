package com.sameerasw.balance.island

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.theme.GoogleSansFlex
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.island.sdk.HostInfo
import com.sameerasw.island.sdk.compose.islandSnapshot

@Composable
fun BalanceIslandCard(
    state: BalanceIslandState,
    host: HostInfo?,
    square: Boolean,
    onSnapshot: (Bitmap) -> Unit,
) {
    val isDark = host?.darkTheme != false
    val ink = if (isDark) Color.White else Color.Black
    val accent = Color(host?.accent ?: 0xFFFFFFFF.toInt())
    val balanceText = FormatUtil.formatAmount(state.balanceCents)
    val label = stringResource(R.string.home_header_caption)

    val amountStyle = TextStyle(
        color = ink,
        fontFamily = GoogleSansFlexRounded,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
    )
    val subtitleStyle = TextStyle(
        color = ink.copy(alpha = 0.7f),
        fontFamily = GoogleSansFlex,
        fontSize = 13.sp,
    )

    if (square) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .islandSnapshot(onSnapshot = onSnapshot)
                .padding(14.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_stat_name),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = balanceText,
                style = amountStyle.copy(fontSize = 24.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = subtitleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .islandSnapshot(onSnapshot = onSnapshot)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_stat_name),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = balanceText,
                style = amountStyle.copy(fontSize = 24.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = subtitleStyle.copy(fontSize = 14.sp),
                maxLines = 1,
            )
        }
    }
}
