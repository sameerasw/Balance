package com.sameerasw.balance.widget

import android.animation.ValueAnimator
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.core.animation.doOnEnd
import androidx.core.graphics.drawable.toDrawable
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
        // setupEdgeToEdge fills the window with a solid colour
        window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        // Off in battery saver, for one; the usual dimming takes over then
        val hasBlur = windowManager.isCrossWindowBlurEnabled
        if (hasBlur) animateBlur(from = 0, to = BLUR_RADIUS)
        val settings = SettingsRepository(this)

        setContent {
            BalanceTheme(pitchBlackTheme = settings.isPitchBlackThemeEnabled()) {
                WidgetPagesSheet(
                    pages = remember { settings.widgetPages(appWidgetId) },
                    onChange = {
                        settings.setWidgetPages(appWidgetId, it)
                        updateWidget(appWidgetId)
                    },
                    onDismissRequest = { if (hasBlur) animateBlur(from = BLUR_RADIUS, to = 0, onEnd = ::finish) else finish() },
                    scrimColor = if (hasBlur) ComposeColor.Transparent else BottomSheetDefaults.ScrimColor,
                )
            }
        }
    }

    private fun animateBlur(
        from: Int,
        to: Int,
        onEnd: () -> Unit = {},
    ) {
        ValueAnimator.ofInt(from, to).apply {
            duration = BLUR_DURATION_MS
            addUpdateListener { animator ->
                window.attributes = window.attributes.apply { blurBehindRadius = animator.animatedValue as Int }
            }
            doOnEnd { onEnd() }
            start()
        }
    }

    // Not tied to this activity, which can close before the update is done.
    private fun updateWidget(appWidgetId: Int) {
        val context = applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            SummaryWidget().update(context, GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId))
        }
    }

    private companion object {
        const val BLUR_RADIUS = 60
        const val BLUR_DURATION_MS = 200L
    }
}
