package com.sameerasw.balance.gumroad.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.gumroad.ui.statusRes
import com.sameerasw.balance.widget.WidgetText
import kotlinx.coroutines.flow.first

class GumroadWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val latest = GumroadRepository.getInstance(context).observePayouts()
        val initial = latest.first()
        provideContent {
            val payouts by latest.collectAsState(initial)
            val shown = payouts.filter { it.isUpcoming }.sortedBy { it.createdAt } + payouts.filterNot { it.isUpcoming }
            GlanceTheme { Content(context, shown.take(MAX_ROWS)) }
        }
    }

    @Composable
    private fun Content(
        context: Context,
        payouts: List<GumroadPayout>,
    ) {
        Box(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(GlanceTheme.colors.widgetBackground)
                    .cornerRadius(24.dp)
                    .padding(8.dp)
                    .clickable(actionStartActivity(openIntent(context))),
            contentAlignment = Alignment.Center,
        ) {
            if (payouts.isEmpty()) {
                Text(
                    text = context.getString(R.string.gumroad_no_payouts),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
                )
            } else {
                LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                    itemsIndexed(payouts) { _, payout -> PayoutRow(context, payout) }
                }
            }
        }
    }

    @Composable
    private fun PayoutRow(
        context: Context,
        payout: GumroadPayout,
    ) {
        val isUpcoming = payout.isUpcoming
        val container = if (isUpcoming) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.secondaryContainer
        val content = if (isUpcoming) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSecondaryContainer
        val amount = GumroadFormat.money(payout.amountCents, payout.currency)
        Box(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Column(
                modifier =
                    GlanceModifier
                        .fillMaxWidth()
                        .background(container)
                        .cornerRadius(16.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .clickable(actionStartActivity(openIntent(context))),
            ) {
                Image(
                    provider =
                        ImageProvider(
                            WidgetText.render(context, amount, if (isUpcoming) 22f else 17f, content.getColor(context).toArgb(), WidgetText.Style.AMOUNT),
                        ),
                    contentDescription = amount,
                )
                Text(
                    text = "${context.getString(payout.statusRes())} · ${GumroadFormat.date(payout.createdAt)}",
                    style = TextStyle(color = content, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        }
    }

    private fun openIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_OPEN_PAYOUTS, true)

    companion object {
        const val EXTRA_OPEN_PAYOUTS = "open_payouts"
        private const val MAX_ROWS = 20
    }
}

class GumroadWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GumroadWidget()
}
