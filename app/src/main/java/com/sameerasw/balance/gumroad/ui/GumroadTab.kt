package com.sameerasw.balance.gumroad.ui

import com.sameerasw.balance.R
import com.sameerasw.balance.ui.components.ToolbarTab

enum class GumroadTab(
    val toolbarTab: ToolbarTab,
) {
    PAYOUTS(ToolbarTab(R.string.gumroad_tab_payouts, R.drawable.ic_gumroad_glyph)),
    SALES(ToolbarTab(R.string.gumroad_tab_sales, R.drawable.rounded_shopping_cart_24)),
}
