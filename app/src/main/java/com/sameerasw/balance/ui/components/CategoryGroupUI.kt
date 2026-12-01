package com.sameerasw.balance.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.CategoryGroup
import com.sameerasw.balance.utils.ColorUtil

@get:DrawableRes
val CategoryGroup.iconRes: Int
    get() =
        when (this) {
            CategoryGroup.COMMUTE -> R.drawable.rounded_directions_bus_24
            CategoryGroup.FUEL -> R.drawable.rounded_local_gas_station_24
            CategoryGroup.BILLS -> R.drawable.rounded_receipt_long_24
            CategoryGroup.UTILITIES -> R.drawable.rounded_bolt_24
            CategoryGroup.MOBILE -> R.drawable.rounded_smartphone_24
            CategoryGroup.INTERNET -> R.drawable.rounded_wifi_24
            CategoryGroup.HOUSING -> R.drawable.rounded_home_24
            CategoryGroup.FOOD -> R.drawable.rounded_restaurant_24
            CategoryGroup.GROCERIES -> R.drawable.rounded_shopping_cart_24
            CategoryGroup.SHOPPING -> R.drawable.rounded_shopping_bag_24
            CategoryGroup.HEALTH -> R.drawable.rounded_local_hospital_24
            CategoryGroup.FITNESS -> R.drawable.rounded_fitness_center_24
            CategoryGroup.ENTERTAINMENT -> R.drawable.rounded_movie_24
            CategoryGroup.GAMING -> R.drawable.rounded_sports_esports_24
            CategoryGroup.EDUCATION -> R.drawable.rounded_school_24
            CategoryGroup.TRAVEL -> R.drawable.rounded_flight_24
            CategoryGroup.PETS -> R.drawable.rounded_pets_24
            CategoryGroup.GIFTS -> R.drawable.rounded_card_giftcard_24
            CategoryGroup.INCOME -> R.drawable.rounded_attach_money_24
            CategoryGroup.SAVINGS -> R.drawable.rounded_savings_24
        }

@get:StringRes
val CategoryGroup.labelRes: Int
    get() =
        when (this) {
            CategoryGroup.COMMUTE -> R.string.group_commute
            CategoryGroup.FUEL -> R.string.group_fuel
            CategoryGroup.BILLS -> R.string.group_bills
            CategoryGroup.UTILITIES -> R.string.group_utilities
            CategoryGroup.MOBILE -> R.string.group_mobile
            CategoryGroup.INTERNET -> R.string.group_internet
            CategoryGroup.HOUSING -> R.string.group_housing
            CategoryGroup.FOOD -> R.string.group_food
            CategoryGroup.GROCERIES -> R.string.group_groceries
            CategoryGroup.SHOPPING -> R.string.group_shopping
            CategoryGroup.HEALTH -> R.string.group_health
            CategoryGroup.FITNESS -> R.string.group_fitness
            CategoryGroup.ENTERTAINMENT -> R.string.group_entertainment
            CategoryGroup.GAMING -> R.string.group_gaming
            CategoryGroup.EDUCATION -> R.string.group_education
            CategoryGroup.TRAVEL -> R.string.group_travel
            CategoryGroup.PETS -> R.string.group_pets
            CategoryGroup.GIFTS -> R.string.group_gifts
            CategoryGroup.INCOME -> R.string.group_income
            CategoryGroup.SAVINGS -> R.string.group_savings
        }

// A pastel picked from the group's name, so each group has its own colour that stays the same.
val CategoryGroup.pastelColor: Color
    get() = ColorUtil.getPastelColorFor("group_${name.lowercase()}")

val CategoryGroup.richColor: Color
    get() = ColorUtil.toRichColor(pastelColor)
