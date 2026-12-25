package com.sameerasw.balance.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import com.sameerasw.balance.R

private const val TEST_TIMEOUT_MS = 60_000L

fun NotificationCompat.Builder.markAsTest(
    context: Context,
    isTest: Boolean,
): NotificationCompat.Builder =
    if (isTest) setSubText(context.getString(R.string.notification_test_label)).setTimeoutAfter(TEST_TIMEOUT_MS) else this
