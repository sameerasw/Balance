package com.sameerasw.balance.coffee.ui

import android.content.Context
import com.sameerasw.balance.R
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import com.sameerasw.balance.coffee.data.isSubscription
import com.sameerasw.balance.gumroad.ui.GumroadFormat

fun Context.supporterName(event: CoffeeEventDto): String = event.name ?: getString(R.string.coffee_someone)

fun Context.amountLabel(event: CoffeeEventDto): String {
    val amount = GumroadFormat.money(event.amountCents ?: 0L, event.currency ?: "USD")
    return when {
        !event.isSubscription -> amount
        event.interval == "year" -> getString(R.string.coffee_amount_yearly, amount)
        else -> getString(R.string.coffee_amount_monthly, amount)
    }
}

fun Context.supportLabel(event: CoffeeEventDto): String {
    val coffees = event.coffees
    return when {
        event.title != null -> event.title
        coffees != null && coffees > 0 -> resources.getQuantityString(R.plurals.coffee_count, coffees, coffees)
        event.kind == "membership" -> getString(R.string.coffee_kind_membership)
        event.kind == "recurring_donation" -> getString(R.string.coffee_kind_monthly)
        else -> getString(R.string.coffee_kind_support)
    }
}
