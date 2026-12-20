package com.sameerasw.balance.island

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.components.richColor
import com.sameerasw.balance.ui.theme.GoogleSansFlex
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.ColorUtil
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.island.sdk.HostInfo
import com.sameerasw.island.sdk.compose.islandSnapshot

private val PASTEL_GREEN = Color(0xFFA5D6A7)
private val PASTEL_RED = Color(0xFFEF9A9A)

@Composable
fun BalanceIslandExpanded(
    state: BalanceIslandState,
    host: HostInfo?,
    onOpenApp: () -> Unit,
    onCreateTransaction: (TransactionType) -> Unit,
    onHeight: (Int) -> Unit,
    onSnapshot: (Bitmap) -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val clearTop = with(density) { (host?.cameraClearancePx ?: 0).toDp() }
    val compactHeight = with(density) { (host?.compactHeightPx ?: 0).toDp() }
    val cameraSlot = with(density) { (host?.cameraSlotWidthPx ?: 0).toDp() }
    val outset = with(density) { (host?.outsetPx ?: 0).toDp() }
    val sidePadding = with(density) { (host?.expandedPaddingPx ?: 0).toDp() } + outset + 10.dp
    val corner = with(density) { (host?.cornerPx ?: 0).toDp() }

    val isDark = host?.darkTheme != false
    val ink = if (isDark) Color.White else Color.Black
    val tileBg = ink.copy(alpha = 0.1f)
    val accent = Color(host?.accent ?: 0xFFFFFFFF.toInt())
    val green = if (isDark) PASTEL_GREEN else ColorUtil.toRichColor(PASTEL_GREEN)
    val red = if (isDark) PASTEL_RED else ColorUtil.toRichColor(PASTEL_RED)

    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.merge(TextStyle(fontFamily = GoogleSansFlex))) {
        Box(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .onSizeChanged { onHeight(it.height) }
                .islandSnapshot(onSnapshot = onSnapshot)
                .clip(RoundedCornerShape(corner))
                .clickable(onClick = {
                    HapticUtil.performUIHaptic(view)
                    onOpenApp()
                }),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Spacer(Modifier.height((clearTop - compactHeight).coerceAtLeast(0.dp)))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(compactHeight.coerceAtLeast(32.dp))
                        .padding(horizontal = sidePadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_stat_name),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_header_caption),
                            color = ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(cameraSlot))
                    Text(
                        text = stringResource(R.string.island_this_month),
                        color = ink.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Balance summary + quick-create +/- buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sidePadding)
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(tileBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = FormatUtil.formatAmount(state.balanceCents),
                            color = ink,
                            fontFamily = GoogleSansFlexRounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 26.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "+" + FormatUtil.formatAmount(state.monthInCents),
                                color = green,
                                fontFamily = GoogleSansFlexRounded,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            )
                            Text(
                                text = "−" + FormatUtil.formatAmount(state.monthOutCents),
                                color = red,
                                fontFamily = GoogleSansFlexRounded,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        QuickActionButton(
                            iconRes = R.drawable.rounded_add_24,
                            contentDescription = stringResource(R.string.transaction_new_deposit),
                            tint = green,
                            background = tileBg,
                            shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                onCreateTransaction(TransactionType.DEPOSIT)
                            },
                        )
                        QuickActionButton(
                            iconRes = R.drawable.rounded_remove_24,
                            contentDescription = stringResource(R.string.transaction_new_withdrawal),
                            tint = red,
                            background = tileBg,
                            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp),
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                onCreateTransaction(TransactionType.WITHDRAWAL)
                            },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Last 3 transactions rendered as in-app chat bubbles
                val bubbles = state.recentTransactions.take(3).asReversed()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sidePadding)
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (bubbles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tileBg)
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.home_empty_title),
                                color = ink.copy(alpha = 0.6f),
                                fontSize = 13.sp,
                            )
                        }
                    } else {
                        bubbles.forEach { tx ->
                            IslandTransactionBubble(
                                transaction = tx,
                                category = tx.categoryId?.let { state.categoriesById[it] },
                                isDark = isDark,
                                ink = ink,
                                bubbleBg = tileBg,
                                green = green,
                                red = red,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    background: Color,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 66.dp)
            .clip(shape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun IslandTransactionBubble(
    transaction: Transaction,
    category: Category?,
    isDark: Boolean,
    ink: Color,
    bubbleBg: Color,
    green: Color,
    red: Color,
) {
    val isDeposit = transaction.type == TransactionType.DEPOSIT
    val amountColor = if (isDeposit) green else red
    val shape = if (isDeposit) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 6.dp, bottomStart = 20.dp)
    }
    val usesNoteAsTitle = category?.isCustom == true
    val title = if (usesNoteAsTitle) transaction.note else category?.name
    val hasTitle = category != null && !title.isNullOrBlank()
    val sign = if (isDeposit) "+" else "−"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isDeposit) 0.dp else 32.dp,
                end = if (isDeposit) 32.dp else 0.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (isDeposit) Alignment.Start else Alignment.End),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (isDeposit) {
            BubbleAvatar(transaction, category, ink, bubbleBg)
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(shape)
                .background(bubbleBg)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalAlignment = if (isDeposit) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            if (hasTitle) {
                Text(
                    text = title.orEmpty(),
                    color = if (isDark) category!!.pastelColor else category!!.richColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = sign + FormatUtil.formatAmount(transaction.amountCents),
                color = amountColor,
                fontFamily = GoogleSansFlexRounded,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                maxLines = 1,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
            if (transaction.note.isNotBlank() && !usesNoteAsTitle) {
                Text(
                    text = transaction.note,
                    color = ink.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (isDeposit) TextAlign.Start else TextAlign.End,
                )
            }
        }

        if (!isDeposit) {
            BubbleAvatar(transaction, category, ink, bubbleBg)
        }
    }
}

@Composable
private fun BubbleAvatar(
    transaction: Transaction,
    category: Category?,
    ink: Color,
    bubbleBg: Color,
) {
    when {
        category != null -> CategoryIcon(category = category, size = 28.dp)
        transaction.isFromSms -> Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(bubbleBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.rounded_notifications_24),
                contentDescription = null,
                tint = ink.copy(alpha = 0.7f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
