package com.sameerasw.balance.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.sameerasw.balance.gumroad.widget.GumroadWidget

object Widgets {
    suspend fun updateAll(context: Context) {
        BalanceWidget().updateAll(context)
        GumroadWidget().updateAll(context)
        SummaryWidget().updateAll(context)
    }
}
