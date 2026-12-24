package com.sameerasw.balance.island

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.sameerasw.balance.R
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.island.sdk.BriefCardPayload
import com.sameerasw.island.sdk.IslandAction
import com.sameerasw.island.sdk.IslandActionType
import com.sameerasw.island.sdk.IslandCardShape
import com.sameerasw.island.sdk.IslandCellPayload
import com.sameerasw.island.sdk.IslandExpandedPayload
import com.sameerasw.island.sdk.IslandInteractionsPayload
import com.sameerasw.island.sdk.IslandItemPayload
import com.sameerasw.island.sdk.IslandLinePayload
import com.sameerasw.island.sdk.IslandOptionPayload
import com.sameerasw.island.sdk.IslandPayload
import com.sameerasw.island.sdk.IslandPlacement
import com.sameerasw.island.sdk.IslandTone

class BalanceIslandContent(
    val payload: IslandPayload,
    val assets: Map<String, Bitmap>,
)

object BalanceIslandPayload {
    const val ITEM_KEY = "balance"
    const val PAYOUT_KEY = "payout"
    const val OPTION_COMPACT = "compact"

    private const val PRIORITY = 58
    private const val ICON_ID = "balance"
    private const val ICON_SIZE_PX = 96
    private const val PAYOUT_ICON_ID = "payout"
    private const val HEIGHT_DP = 360
    private const val PAYOUT_HEIGHT_DP = 260

    fun build(
        context: Context,
        state: BalanceIslandState,
        withCard: Boolean,
    ): BalanceIslandContent {
        val options = listOf(
            IslandOptionPayload(
                key = OPTION_COMPACT,
                title = context.getString(R.string.island_option_compact),
                checked = state.showCompact,
            ),
        )

        val assets = HashMap<String, Bitmap>()
        bitmap(context, R.drawable.ic_stat_name)?.let { assets[ICON_ID] = it }

        val balanceText = FormatUtil.formatAmount(state.balanceCents)
        val iconAsset = ICON_ID.takeIf { it in assets }

        val item = IslandItemPayload(
            key = ITEM_KEY,
            priority = PRIORITY,
            placement = IslandPlacement.DYNAMIC,
            compact = listOf(
                IslandCellPayload(key = "$ITEM_KEY.icon", iconId = iconAsset, tone = IslandTone.ACCENT),
                IslandCellPayload(key = "$ITEM_KEY.amount", text = balanceText, tone = IslandTone.NONE),
            ),
            compactVisible = state.showCompact,
            expanded = IslandExpandedPayload(heightDp = HEIGHT_DP),
            line = LinePayload(context, balanceText, iconAsset),
            interactions = IslandInteractionsPayload(
                onLongPress = IslandAction(IslandActionType.OPEN_APP),
            ),
        )

        val card = BriefCardPayload(
            key = ITEM_KEY,
            title = balanceText,
            subtitle = context.getString(R.string.home_header_caption),
            iconId = iconAsset,
            tone = IslandTone.ACCENT,
            pageHeightDp = HEIGHT_DP,
            drawsContent = true,
        )

        val payoutCard =
            state.payout?.takeIf { withCard }?.let { payout ->
                bitmap(context, R.drawable.rounded_shopping_bag_24)?.let { assets[PAYOUT_ICON_ID] = it }
                BriefCardPayload(
                    key = PAYOUT_KEY,
                    title = payout.amount,
                    subtitle = context.getString(R.string.gumroad_payout),
                    iconId = PAYOUT_ICON_ID.takeIf { it in assets },
                    tone = IslandTone.ACCENT,
                    pageHeightDp = PAYOUT_HEIGHT_DP,
                    shape = IslandCardShape.SQUARE,
                    drawsContent = true,
                )
            }

        return BalanceIslandContent(
            payload = IslandPayload(
                items = listOf(item),
                briefCards = listOfNotNull(card.takeIf { withCard }, payoutCard),
                options = options,
            ),
            assets = assets,
        )
    }

    private fun LinePayload(
        context: Context,
        balanceText: String,
        iconAsset: String?,
    ) = IslandLinePayload(
        start = context.getString(R.string.home_header_caption),
        end = balanceText,
        iconId = iconAsset,
        tone = IslandTone.ACCENT,
    )

    private fun bitmap(
        context: Context,
        @DrawableRes res: Int,
    ): Bitmap? = ContextCompat.getDrawable(context, res)?.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX)
}
