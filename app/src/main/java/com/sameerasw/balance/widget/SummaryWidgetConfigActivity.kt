package com.sameerasw.balance.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.remember
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.ui.sheets.WidgetPagesSheet
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.setupEdgeToEdge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Opened by the launcher when editing one Summary widget, as a sheet over the home screen.
class SummaryWidgetConfigActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        setupEdgeToEdge()
        val settings = SettingsRepository(this)

        setContent {
            BalanceTheme(pitchBlackTheme = settings.isPitchBlackThemeEnabled()) {
                WidgetPagesSheet(
                    pages = remember { settings.widgetPages(appWidgetId) },
                    onChange = {
                        settings.setWidgetPages(appWidgetId, it)
                        updateWidget(appWidgetId)
                    },
                    onDismissRequest = ::finish,
                )
            }
        }
    }

    // Not tied to this activity, which can close before the update is done.
    private fun updateWidget(appWidgetId: Int) {
        val context = applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            SummaryWidget().update(context, GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId))
        }
    }
}
