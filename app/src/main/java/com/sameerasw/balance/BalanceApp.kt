package com.sameerasw.balance

import android.app.Application
import android.content.Context
import com.sameerasw.balance.coffee.notifications.CoffeeChecks
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.notifications.SaleChecks
import com.sameerasw.balance.notifications.AppChannel
import com.sameerasw.balance.sponsors.notifications.SponsorChecks
import com.sameerasw.balance.utils.AppLock
import com.sameerasw.balance.utils.HapticUtil

class BalanceApp : Application() {
    companion object {
        lateinit var context: Context
            private set
    }

    override fun onCreate() {
        super.onCreate()
        context = applicationContext
        HapticUtil.isAppHapticsEnabled.value = SettingsRepository(this).isHapticsEnabled()
        AppLock.init(this)
        AppChannel.createAll(this)
        if (SettingsRepository(this).isSaleNotificationsEnabled()) SaleChecks.schedule(this)
        if (SettingsRepository(this).isSponsorNotificationsEnabled()) SponsorChecks.schedule(this)
        if (SettingsRepository(this).isCoffeeNotificationsEnabled()) CoffeeChecks.schedule(this)
    }
}
