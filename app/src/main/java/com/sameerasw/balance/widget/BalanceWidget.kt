package com.sameerasw.balance.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.utils.FormatUtil

// Home screen widget: the current balance, with + and − to log a deposit or withdrawal straight away.
// The layout follows the widget's size: stacked when it's tall, side by side when it's wide and short,
// and scaled down when small.
class BalanceWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(COMPACT, STACKED, WIDE, LARGE))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val balanceCents = BalanceDatabase.getInstance(context).transactionDao().balanceCents()
        provideContent {
            GlanceTheme {
                Content(context, FormatUtil.formatAmount(balanceCents))
            }
        }
    }

    @Composable
    private fun Content(
        context: Context,
        balance: String,
    ) {
        val size = LocalSize.current
        val isWide = size.width >= WIDE.width && size.height < STACKED.height
        val isLarge = size.width >= LARGE.width && size.height >= LARGE.height
        val buttonSize = if (isLarge) 56.dp else if (size.height < STACKED.height && !isWide) 36.dp else 44.dp
        val amountSize = if (isLarge) 40.sp else if (size.width < STACKED.width + 20.dp) 22.sp else 28.sp

        val container =
            GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(24.dp)
                .padding(16.dp)
                .clickable(actionStartActivity(openIntent(context, null)))

        if (isWide) {
            Row(modifier = container, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    BalanceText(context, balance, amountSize)
                }
                Buttons(context, buttonSize)
            }
        } else {
            Column(
                modifier = container,
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BalanceText(context, balance, amountSize)
                Spacer(modifier = GlanceModifier.height(if (isLarge) 20.dp else 10.dp))
                Buttons(context, buttonSize)
            }
        }
    }

    // Glance can't use the app's own font, so text is drawn into images with Google Sans Flex.
    // The amount uses a wider, bolder cut of it, like the balance inside the app.
    @Composable
    private fun BalanceText(
        context: Context,
        balance: String,
        amountSize: TextUnit,
    ) {
        val amountColor = GlanceTheme.colors.primary.getColor(context).toArgb()
        val captionColor = GlanceTheme.colors.onSurfaceVariant.getColor(context).toArgb()
        Image(
            provider = ImageProvider(WidgetText.render(context, balance, amountSize.value, amountColor, WidgetText.Style.AMOUNT)),
            contentDescription = balance,
        )
        Image(
            provider =
                ImageProvider(
                    WidgetText.render(context, context.getString(R.string.home_header_caption), 13f, captionColor, WidgetText.Style.LABEL),
                ),
            contentDescription = null,
        )
    }

    @Composable
    private fun Buttons(
        context: Context,
        buttonSize: Dp,
    ) {
        // Joined like a split button: outer ends fully round, the inner edges barely rounded.
        Row(verticalAlignment = Alignment.CenterVertically) {
            QuickAddButton(
                context,
                TransactionType.DEPOSIT,
                R.drawable.rounded_add_24,
                R.string.transaction_new_deposit,
                R.drawable.widget_split_leading,
                buttonSize,
            )
            Spacer(modifier = GlanceModifier.width(2.dp))
            QuickAddButton(
                context,
                TransactionType.WITHDRAWAL,
                R.drawable.rounded_remove_24,
                R.string.transaction_new_withdrawal,
                R.drawable.widget_split_trailing,
                buttonSize,
            )
        }
    }

    // One half of the split button, drawn from a shape tinted with the theme, so it shows on every launcher.
    @Composable
    private fun QuickAddButton(
        context: Context,
        type: TransactionType,
        iconRes: Int,
        labelRes: Int,
        shapeRes: Int,
        size: Dp,
    ) {
        Box(
            modifier =
                GlanceModifier
                    .size(width = size * 1.5f, height = size)
                    .background(
                        imageProvider = ImageProvider(shapeRes),
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                    ).clickable(actionStartActivity(openIntent(context, type))),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = context.getString(labelRes),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
                modifier = GlanceModifier.size(size * 0.55f),
            )
        }
    }

    private fun openIntent(
        context: Context,
        newType: TransactionType?,
    ): Intent =
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .apply { if (newType != null) putExtra(EXTRA_NEW_TRANSACTION_TYPE, newType.name) }

    companion object {
        const val EXTRA_NEW_TRANSACTION_TYPE = "new_transaction_type"

        private val COMPACT = DpSize(110.dp, 80.dp)
        private val STACKED = DpSize(140.dp, 120.dp)
        private val WIDE = DpSize(240.dp, 80.dp)
        private val LARGE = DpSize(240.dp, 200.dp)
    }
}

class BalanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BalanceWidget()
}
