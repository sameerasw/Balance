package com.sameerasw.balance.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.VerticalScrollMode
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as dayNightColor
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.coffee.data.CoffeeException
import com.sameerasw.balance.coffee.data.CoffeeRepository
import com.sameerasw.balance.coffee.data.atMillis
import com.sameerasw.balance.coffee.notifications.CoffeeChecks
import com.sameerasw.balance.coffee.notifications.CoffeeNotifications
import com.sameerasw.balance.coffee.ui.amountLabel
import com.sameerasw.balance.coffee.ui.supportLabel
import com.sameerasw.balance.coffee.ui.supporterName
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadException
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.gumroad.data.PayoutSource
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.gumroad.ui.statusRes
import com.sameerasw.balance.gumroad.widget.GumroadWidget
import com.sameerasw.balance.sponsors.data.SponsorsException
import com.sameerasw.balance.sponsors.data.SponsorsRepository
import com.sameerasw.balance.sponsors.data.createdMillis
import com.sameerasw.balance.sponsors.data.sponsorName
import com.sameerasw.balance.sponsors.notifications.SponsorChecks
import com.sameerasw.balance.sponsors.notifications.SponsorNotifications
import com.sameerasw.balance.sponsors.ui.tierLabel
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.utils.FormatUtil
import kotlinx.coroutines.flow.first

class SummaryWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val summaries = WidgetSummary.observe(context)
        val initial = summaries.first()
        val settings = SettingsRepository(context)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val pageSettings = settings.observeWidgetPages(appWidgetId)
        val initialPages = settings.widgetPages(appWidgetId)
        provideContent {
            val pages by pageSettings.collectAsState(initialPages)
            // Collected here since an update to a running session recomposes without calling provideGlance again
            val summary by summaries.collectAsState(initial)
            LaunchedEffect(Unit) { refreshSources(context) }
            GlanceTheme { Pages(summary, pages.visible) }
        }
    }
}

// Each one only loads when its saved data is old, and one failing doesn't hold back the others.
private suspend fun refreshSources(context: Context) {
    try {
        GumroadRepository.getInstance(context).sync()
    } catch (_: GumroadException) {
    }
    val sponsors = SponsorsRepository.getInstance(context)
    try {
        if (sponsors.isConnected && sponsors.isRefreshDue) SponsorChecks.refresh(context)
    } catch (_: SponsorsException) {
    }
    val coffee = CoffeeRepository.getInstance(context)
    try {
        if (coffee.isConnected && coffee.isRefreshDue) CoffeeChecks.refresh(context)
    } catch (_: CoffeeException) {
    }
}

class SummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SummaryWidget()

    override fun onDeleted(
        context: Context,
        appWidgetIds: IntArray,
    ) {
        super.onDeleted(context, appWidgetIds)
        SettingsRepository(context).clearWidgetPages(appWidgetIds)
    }
}

@Composable
private fun Pages(
    summary: WidgetSummary,
    visiblePages: List<SummaryPage>,
) {
    val size = LocalSize.current
    val pages =
        visiblePages
            .filter { page ->
                when (page) {
                    SummaryPage.OVERVIEW -> true
                    SummaryPage.GUMROAD -> summary.gumroad != null
                    SummaryPage.GITHUB -> summary.sponsors != null
                    SummaryPage.COFFEE -> summary.coffee != null
                    SummaryPage.MONTH -> summary.spending.isNotEmpty()
                    SummaryPage.UPCOMING -> summary.upcoming.isNotEmpty()
                    SummaryPage.RECENT -> summary.recent.isNotEmpty()
                }
            }.ifEmpty { listOf(SummaryPage.OVERVIEW) }
    val scrollMode =
        if (Build.VERSION.SDK_INT >= 37) VerticalScrollMode.SnapScrollMatchHeight(size.height) else VerticalScrollMode.Normal

    Box(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .shape(32.dp, GlanceTheme.colors.widgetBackground),
    ) {
        LazyColumn(modifier = GlanceModifier.fillMaxSize(), verticalScrollMode = scrollMode) {
            items(pages, itemId = { it.ordinal.toLong() }) { page ->
                Box(
                    modifier =
                        GlanceModifier
                            .fillMaxWidth()
                            .height(size.height)
                            .padding(PAGE_PADDING),
                ) {
                    val content = DpSize(size.width - PAGE_PADDING * 2, size.height - PAGE_PADDING * 2)
                    when (page) {
                        SummaryPage.OVERVIEW -> OverviewPage(summary, content)
                        SummaryPage.GUMROAD -> summary.gumroad?.let { gumroad ->
                            GumroadPage(gumroad, summary.openPayouts.filter { it.source == PayoutSource.GUMROAD }, content)
                        }
                        SummaryPage.GITHUB -> summary.sponsors?.let { SponsorsPage(it, content) }
                        SummaryPage.COFFEE -> summary.coffee?.let { CoffeePage(it, content) }
                        SummaryPage.MONTH -> MonthPage(summary, content)
                        SummaryPage.UPCOMING -> EntriesPage(R.string.summary_widget_upcoming, summary.upcoming, content, isMuted = true)
                        SummaryPage.RECENT -> EntriesPage(R.string.summary_widget_recent, summary.recent, content, isMuted = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewPage(
    summary: WidgetSummary,
    size: DpSize,
) {
    val isWide = size.width >= WIDE_WIDTH
    val isTall = size.height >= TALL_HEIGHT
    val payouts = summary.openPayouts
    val half = DpSize((size.width - GAP) / 2, if (isTall) (size.height - GAP) / 2 else size.height)
    val full = DpSize(size.width, half.height)
    when {
        isTall && isWide ->
            Column(modifier = GlanceModifier.fillMaxSize()) {
                BalanceTile(summary, full, GlanceModifier.fillMaxWidth().defaultWeight())
                Spacer(modifier = GlanceModifier.height(GAP))
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    MonthTile(summary, if (payouts.isEmpty()) full else half, GlanceModifier.fillMaxHeight().defaultWeight())
                    if (payouts.isNotEmpty()) {
                        Spacer(modifier = GlanceModifier.width(GAP))
                        PayoutTile(payouts, half, GlanceModifier.fillMaxHeight().defaultWeight())
                    }
                }
            }
        isTall ->
            Column(modifier = GlanceModifier.fillMaxSize()) {
                BalanceTile(summary, full, GlanceModifier.fillMaxWidth().defaultWeight())
                Spacer(modifier = GlanceModifier.height(GAP))
                val modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                if (payouts.isNotEmpty()) PayoutTile(payouts, full, modifier) else MonthTile(summary, full, modifier)
            }
        isWide ->
            Row(modifier = GlanceModifier.fillMaxSize()) {
                BalanceTile(summary, half, GlanceModifier.fillMaxHeight().defaultWeight())
                Spacer(modifier = GlanceModifier.width(GAP))
                val modifier = GlanceModifier.fillMaxHeight().defaultWeight()
                if (payouts.isNotEmpty()) PayoutTile(payouts, half, modifier) else MonthTile(summary, half, modifier)
            }
        else -> BalanceTile(summary, full, GlanceModifier.fillMaxSize())
    }
}

@Composable
private fun BalanceTile(
    summary: WidgetSummary,
    size: DpSize,
    modifier: GlanceModifier,
) {
    val balance = FormatUtil.formatAmount(summary.balanceCents)
    val color = GlanceTheme.colors.onPrimaryContainer
    val innerWidth = size.width - HERO_PADDING * 2
    Box(
        modifier = modifier.shape(GROUP_CORNER, GlanceTheme.colors.primaryContainer).opensApp().padding(HERO_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        when {
            size.height >= HERO_STACKED_HEIGHT && innerWidth >= BUTTON_WIDTH * 2 ->
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                        Amount(balance, sizeSp = 46f, color = color, maxWidth = innerWidth - 8.dp)
                    }
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        QuickAddButton(TransactionType.WITHDRAWAL)
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        QuickAddButton(TransactionType.DEPOSIT)
                    }
                }
            innerWidth >= BUTTON_WIDTH * 2 + 120.dp && size.height >= BUTTON_HEIGHT + HERO_PADDING * 2 ->
                Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    QuickAddButton(TransactionType.WITHDRAWAL)
                    Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                        Amount(balance, sizeSp = 32f, color = color, maxWidth = innerWidth - BUTTON_WIDTH * 2 - 16.dp)
                    }
                    QuickAddButton(TransactionType.DEPOSIT)
                }
            else -> Amount(balance, sizeSp = 32f, color = color, maxWidth = innerWidth)
        }
    }
}

@Composable
private fun QuickAddButton(type: TransactionType) {
    val context = LocalContext.current
    val isDeposit = type == TransactionType.DEPOSIT
    val colors = GlanceTheme.colors
    Box(
        modifier =
            GlanceModifier
                .size(width = BUTTON_WIDTH, height = BUTTON_HEIGHT)
                .shape(BUTTON_HEIGHT / 2, if (isDeposit) colors.primary else colors.secondary)
                .clickable(actionStartActivity(openIntent(context).putExtra(BalanceWidget.EXTRA_NEW_TRANSACTION_TYPE, type.name))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(if (isDeposit) R.drawable.rounded_add_24 else R.drawable.rounded_remove_24),
            contentDescription = context.getString(if (isDeposit) R.string.transaction_new_deposit else R.string.transaction_new_withdrawal),
            colorFilter = ColorFilter.tint(if (isDeposit) colors.onPrimary else colors.onSecondary),
            modifier = GlanceModifier.size(26.dp),
        )
    }
}

@Composable
private fun MonthTile(
    summary: WidgetSummary,
    size: DpSize,
    modifier: GlanceModifier,
) {
    val maxWidth = size.width - TILE_PADDING * 2
    Column(
        modifier = modifier.shape(GROUP_CORNER, GlanceTheme.colors.surfaceVariant).opensApp().padding(TILE_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (size.height >= LABELLED_TILE_HEIGHT) {
            Label(LocalContext.current.getString(R.string.island_this_month), GlanceTheme.colors.onSurfaceVariant, maxWidth, sizeSp = 14f)
            Spacer(modifier = GlanceModifier.height(10.dp))
        }
        FlowLine(summary.inCents, isDeposit = true, maxWidth = maxWidth)
        Spacer(modifier = GlanceModifier.height(6.dp))
        FlowLine(summary.outCents, isDeposit = false, maxWidth = maxWidth)
    }
}

@Composable
private fun FlowLine(
    cents: Long,
    isDeposit: Boolean,
    maxWidth: Dp,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SignBadge(isDeposit, 24.dp)
        Spacer(modifier = GlanceModifier.width(8.dp))
        Amount(
            FormatUtil.formatAmount(cents),
            sizeSp = 18f,
            color = if (isDeposit) IN_COLOR else OUT_COLOR,
            maxWidth = maxWidth - 32.dp,
        )
    }
}

@Composable
private fun PayoutTile(
    payouts: List<GumroadPayout>,
    size: DpSize,
    modifier: GlanceModifier,
) {
    val context = LocalContext.current
    val content = GlanceTheme.colors.onTertiaryContainer
    val maxWidth = size.width - TILE_PADDING * 2
    val shown = payouts.take(if (size.height >= TWO_PAYOUTS_HEIGHT) 2 else 1)
    val isMixed = shown.distinctBy { it.source }.size > 1
    Column(
        modifier =
            modifier
                .shape(GROUP_CORNER, GlanceTheme.colors.tertiaryContainer)
                .clickable(actionStartActivity(openIntent(context, payouts.first().source.widgetExtra)))
                .padding(TILE_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (size.height >= if (shown.size > 1) TWO_PAYOUTS_LABELLED_HEIGHT else LABELLED_TILE_HEIGHT) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isMixed) {
                    SourceIcon(shown.first().source, 22.dp)
                    Spacer(modifier = GlanceModifier.width(8.dp))
                }
                val title = if (isMixed) R.string.gumroad_tab_payouts else shown.first().source.nameRes
                Label(context.getString(title), content, maxWidth - 30.dp, sizeSp = 14f)
            }
            Spacer(modifier = GlanceModifier.height(8.dp))
        }
        shown.forEachIndexed { index, payout ->
            if (index > 0) Spacer(modifier = GlanceModifier.height(8.dp))
            Amount(
                GumroadFormat.money(payout.amountCents, payout.currency),
                sizeSp = if (shown.size > 1) 20f else 28f,
                color = content,
                maxWidth = maxWidth,
            )
            val date = FormatUtil.formatDate(payout.createdAt)
            val detail = if (payout.isUpcoming && !payout.isPaused) date else context.getString(payout.statusRes())
            Label(
                if (isMixed) "${context.getString(payout.source.nameRes)} · $detail" else detail,
                content,
                maxWidth,
                sizeSp = 12f,
            )
        }
    }
}

@Composable
private fun GumroadPage(
    gumroad: WidgetSummary.Gumroad,
    openPayouts: List<GumroadPayout>,
    size: DpSize,
) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val rowHeight = ROW_MIN_HEIGHT + ROW_GAP
    val afterAvailable = if (gumroad.available != null) size.height - MONEY_TILE_HEIGHT - GAP else size.height
    val afterMonth = afterAvailable - MONEY_TILE_HEIGHT - GAP
    val showsMonth = if (openPayouts.isEmpty()) afterAvailable >= MONEY_TILE_HEIGHT else afterMonth >= rowHeight
    val rowsSpace = if (showsMonth) afterMonth else afterAvailable
    val rows = openPayouts.take((rowsSpace / rowHeight).toInt().coerceIn(0, MAX_OPEN_PAYOUTS))

    Column(modifier = GlanceModifier.fillMaxSize()) {
        val tile = GlanceModifier.fillMaxWidth().then(if (rows.isEmpty()) GlanceModifier.defaultWeight() else GlanceModifier.height(MONEY_TILE_HEIGHT))
        if (gumroad.available != null) {
            MoneyTile(
                label = context.getString(R.string.summary_widget_available),
                money = gumroad.available,
                container = colors.tertiaryContainer,
                content = colors.onTertiaryContainer,
                width = size.width,
                modifier = tile,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_gumroad),
                    contentDescription = context.getString(R.string.gumroad),
                    modifier = GlanceModifier.size(MONEY_ICON_SIZE),
                )
            }
        }
        if (showsMonth) {
            if (gumroad.available != null) Spacer(modifier = GlanceModifier.height(GAP))
            MoneyTile(
                label = context.getString(R.string.island_this_month),
                money = gumroad.receivedThisMonth,
                container = colors.secondaryContainer,
                content = colors.onSecondaryContainer,
                width = size.width,
                modifier = tile,
            ) {
                Box(
                    modifier = GlanceModifier.size(MONEY_ICON_SIZE).shape(MONEY_ICON_SIZE / 2, colors.secondary),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.rounded_check_24),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.onSecondary),
                        modifier = GlanceModifier.size(24.dp),
                    )
                }
            }
        }
        if (rows.isNotEmpty()) {
            if (gumroad.available != null || showsMonth) Spacer(modifier = GlanceModifier.height(GAP))
            Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight().cornerRadius(GROUP_CORNER)) {
                rows.forEachIndexed { index, payout ->
                    ListRow(index, GlanceModifier.fillMaxWidth().defaultWeight(), extra = GumroadWidget.EXTRA_OPEN_PAYOUTS) { PayoutContent(payout, size.width) }
                }
            }
        }
    }
}

@Composable
private fun MoneyTile(
    label: String,
    money: WidgetSummary.Money,
    container: ColorProvider,
    content: ColorProvider,
    width: Dp,
    modifier: GlanceModifier,
    extra: String = GumroadWidget.EXTRA_OPEN_PAYOUTS,
    icon: @Composable () -> Unit,
) {
    val textWidth = width - MONEY_TILE_PADDING * 2 - MONEY_ICON_SIZE - 16.dp
    Row(
        modifier =
            modifier
                .shape(GROUP_CORNER, container)
                .clickable(actionStartActivity(openIntent(LocalContext.current, extra)))
                .padding(horizontal = MONEY_TILE_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Label(label, content, textWidth)
            Amount(GumroadFormat.money(money.cents, money.currency), sizeSp = 28f, color = content, maxWidth = textWidth)
        }
        icon()
    }
}

@Composable
private fun RowScope.PayoutContent(
    payout: GumroadPayout,
    width: Dp,
) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val amountWidth = (width - ROW_PADDING * 2 - AVATAR_SIZE - 10.dp) * 0.5f
    Box(
        modifier = GlanceModifier.size(AVATAR_SIZE).shape(AVATAR_SIZE / 2, colors.tertiaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(if (payout.isUpcoming) R.drawable.rounded_calendar_today_24 else R.drawable.rounded_schedule_24),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.onTertiaryContainer),
            modifier = GlanceModifier.size(20.dp),
        )
    }
    Spacer(modifier = GlanceModifier.width(10.dp))
    Column(modifier = GlanceModifier.defaultWeight()) {
        RowText(context.getString(payout.statusRes()), colors.onSurface, sizeSp = 15f)
        RowText(FormatUtil.formatDate(payout.createdAt), colors.onSurfaceVariant, sizeSp = 12f)
    }
    Amount(GumroadFormat.money(payout.amountCents, payout.currency), sizeSp = 17f, color = colors.onSurface, maxWidth = amountWidth)
}

@Composable
private fun SponsorsPage(
    sponsors: WidgetSummary.Sponsors,
    size: DpSize,
) {
    val context = LocalContext.current
    IntegrationPage(
        size = size,
        extra = SponsorNotifications.EXTRA_OPEN_SPONSORS,
        headline =
            sponsors.nextPayout?.let {
                Headline("${context.getString(it.statusRes())} · ${FormatUtil.formatDate(it.createdAt)}", WidgetSummary.Money(it.amountCents, it.currency))
            },
        stats =
            listOf(
                context.getString(R.string.sponsors_monthly_income) to GumroadFormat.money(sponsors.monthlyIncome.cents, sponsors.monthlyIncome.currency),
                context.getString(R.string.sponsors_active) to FormatUtil.formatCount(sponsors.sponsorCount),
            ),
        people =
            sponsors.recent.map {
                Person(
                    name = it.sponsorName ?: context.getString(R.string.sponsors_private),
                    detail = it.createdMillis?.let { millis -> FormatUtil.formatDate(millis) }.orEmpty(),
                    amount = context.tierLabel(it.sponsorsTier),
                )
            },
        rowIconRes = R.drawable.rounded_heart_smile_24,
    ) { SourceIcon(PayoutSource.GITHUB, MONEY_ICON_SIZE) }
}

@Composable
private fun CoffeePage(
    coffee: WidgetSummary.Coffee,
    size: DpSize,
) {
    val context = LocalContext.current
    val totals = coffee.totals
    IntegrationPage(
        size = size,
        extra = CoffeeNotifications.EXTRA_OPEN_COFFEE,
        headline = Headline(context.getString(R.string.island_this_month), WidgetSummary.Money(totals.monthCents, totals.currency)),
        stats =
            listOf(
                context.getString(R.string.coffee_recurring) to GumroadFormat.money(totals.recurringCents, totals.currency),
                context.getString(R.string.coffee_members) to FormatUtil.formatCount(totals.activeMembers),
            ),
        people =
            coffee.recent.map {
                Person(
                    name = context.supporterName(it),
                    detail = "${context.supportLabel(it)} · ${FormatUtil.formatDate(it.atMillis)}",
                    amount = context.amountLabel(it),
                )
            },
        rowIconRes = R.drawable.rounded_local_cafe_24,
    ) { IconBadge(R.drawable.rounded_local_cafe_24, MONEY_ICON_SIZE, GlanceTheme.colors.tertiary, GlanceTheme.colors.onTertiary) }
}

private class Headline(
    val label: String,
    val money: WidgetSummary.Money,
)

private class Person(
    val name: String,
    val detail: String,
    val amount: String,
)

// A headline amount, two smaller numbers, and as many recent people as fit below.
@Composable
private fun IntegrationPage(
    size: DpSize,
    extra: String,
    headline: Headline?,
    stats: List<Pair<String, String>>,
    people: List<Person>,
    rowIconRes: Int,
    icon: @Composable () -> Unit,
) {
    val colors = GlanceTheme.colors
    val afterHeadline = if (headline != null) size.height - MONEY_TILE_HEIGHT - GAP else size.height
    val showsStats = headline == null || afterHeadline >= STAT_TILE_HEIGHT
    val rowsSpace = if (showsStats) afterHeadline - STAT_TILE_HEIGHT - GAP else afterHeadline
    val rows = people.take((rowsSpace / (ROW_MIN_HEIGHT + ROW_GAP)).toInt().coerceIn(0, MAX_OPEN_PAYOUTS))

    // Without rows below, the tiles share the page instead
    fun fixedHeight(height: Dp) = height.takeIf { rows.isNotEmpty() }

    Column(modifier = GlanceModifier.fillMaxSize()) {
        if (headline != null) {
            val modifier = GlanceModifier.fillMaxWidth()
            MoneyTile(
                label = headline.label,
                money = headline.money,
                container = colors.tertiaryContainer,
                content = colors.onTertiaryContainer,
                width = size.width,
                modifier = fixedHeight(MONEY_TILE_HEIGHT)?.let { modifier.height(it) } ?: modifier.defaultWeight(),
                extra = extra,
                icon = icon,
            )
        }
        if (showsStats) {
            if (headline != null) Spacer(modifier = GlanceModifier.height(GAP))
            val modifier = GlanceModifier.fillMaxWidth()
            Row(modifier = fixedHeight(STAT_TILE_HEIGHT)?.let { modifier.height(it) } ?: modifier.defaultWeight()) {
                stats.forEachIndexed { index, (label, value) ->
                    if (index > 0) Spacer(modifier = GlanceModifier.width(GAP))
                    val isFirst = index == 0
                    StatTile(
                        label = label,
                        value = value,
                        container = if (isFirst) colors.secondaryContainer else colors.primaryContainer,
                        content = if (isFirst) colors.onSecondaryContainer else colors.onPrimaryContainer,
                        width = (size.width - GAP) / 2,
                        extra = extra,
                        modifier = GlanceModifier.fillMaxHeight().defaultWeight(),
                    )
                }
            }
        }
        if (rows.isNotEmpty()) {
            Spacer(modifier = GlanceModifier.height(GAP))
            Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight().cornerRadius(GROUP_CORNER)) {
                rows.forEachIndexed { index, person ->
                    ListRow(index, GlanceModifier.fillMaxWidth().defaultWeight(), extra = extra) {
                        IconBadge(rowIconRes, AVATAR_SIZE, colors.tertiaryContainer, colors.onTertiaryContainer)
                        Spacer(modifier = GlanceModifier.width(10.dp))
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            RowText(person.name, colors.onSurface, sizeSp = 15f)
                            RowText(person.detail, colors.onSurfaceVariant, sizeSp = 12f)
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        RowText(person.amount, colors.onSurface, sizeSp = 15f)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    container: ColorProvider,
    content: ColorProvider,
    width: Dp,
    extra: String,
    modifier: GlanceModifier,
) {
    val maxWidth = width - TILE_PADDING * 2
    Column(
        modifier =
            modifier
                .shape(GROUP_CORNER, container)
                .clickable(actionStartActivity(openIntent(LocalContext.current, extra)))
                .padding(horizontal = TILE_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(label, content, sizeSp = 12f)
        Amount(value, sizeSp = 20f, color = content, maxWidth = maxWidth)
    }
}

@Composable
private fun IconBadge(
    iconRes: Int,
    size: Dp,
    container: ColorProvider,
    content: ColorProvider,
) {
    Box(
        modifier = GlanceModifier.size(size).shape(size / 2, container),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(content),
            modifier = GlanceModifier.size(size * 0.6f),
        )
    }
}

@Composable
private fun SourceIcon(
    source: PayoutSource,
    size: Dp,
) {
    if (source == PayoutSource.GITHUB) {
        IconBadge(R.drawable.brand_github, size, GlanceTheme.colors.onSurface, GlanceTheme.colors.surface)
    } else {
        Image(provider = ImageProvider(R.drawable.ic_gumroad), contentDescription = null, modifier = GlanceModifier.size(size))
    }
}

private val PayoutSource.nameRes: Int
    get() = if (this == PayoutSource.GITHUB) R.string.sponsors_title else R.string.gumroad

@Composable
private fun MonthPage(
    summary: WidgetSummary,
    size: DpSize,
) {
    val context = LocalContext.current
    val bodyHeight = bodyHeight(size.height)
    val hasDonut = size.width >= WIDE_WIDTH && bodyHeight >= DONUT_MIN_HEIGHT
    val donutWidth = if (hasDonut) minOf(size.width * 0.42f, bodyHeight) else 0.dp
    val listWidth = if (hasDonut) size.width - donutWidth - GAP else size.width

    Column(modifier = GlanceModifier.fillMaxSize().opensApp()) {
        PageHeader(context.getString(R.string.island_this_month), size)
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            if (hasDonut) {
                DonutTile(summary, DpSize(donutWidth, bodyHeight))
                Spacer(modifier = GlanceModifier.width(GAP))
            }
            val shown = summary.spending.take(rowsFor(size.height))
            Column(modifier = GlanceModifier.fillMaxHeight().defaultWeight().cornerRadius(GROUP_CORNER)) {
                shown.forEachIndexed { index, spending ->
                    ListRow(index, GlanceModifier.fillMaxWidth().defaultWeight()) { SpendingContent(spending, listWidth) }
                }
            }
        }
    }
}

@Composable
private fun DonutTile(
    summary: WidgetSummary,
    size: DpSize,
) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val ring = minOf(size.width, size.height) - TILE_PADDING * 2
    val otherColor = colors.outline.getColor(context).toArgb()
    val slices = summary.spending.map { it.fraction to (it.category?.pastelColor?.toArgb() ?: otherColor) }
    Box(
        modifier = GlanceModifier.width(size.width).fillMaxHeight().shape(GROUP_CORNER, colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(WidgetGraphics.donut(context, slices, colors.widgetBackground.getColor(context).toArgb(), ring.value)),
            contentDescription = null,
            modifier = GlanceModifier.size(ring),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Amount(FormatUtil.formatAmount(summary.outCents), sizeSp = 18f, color = colors.onSurface, maxWidth = ring * 0.62f)
            Label(context.getString(R.string.summary_spent), colors.onSurfaceVariant, ring * 0.62f)
        }
    }
}

@Composable
private fun RowScope.SpendingContent(
    spending: WidgetSummary.Spending,
    width: Dp,
) {
    val title = spending.title.ifBlank { LocalContext.current.getString(R.string.summary_ungrouped) }
    val textWidth = width - ROW_PADDING * 2 - AVATAR_SIZE - 10.dp
    val amountWidth = textWidth * 0.5f
    val barColor = spending.category?.let { ColorProvider(it.pastelColor) } ?: GlanceTheme.colors.outline
    Avatar(spending.category, title, isDeposit = false)
    Spacer(modifier = GlanceModifier.width(10.dp))
    Column(modifier = GlanceModifier.defaultWeight()) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = GlanceModifier.defaultWeight()) {
                RowText(title, GlanceTheme.colors.onSurface, sizeSp = 14f)
            }
            Amount(FormatUtil.formatAmount(spending.cents), sizeSp = 13f, color = GlanceTheme.colors.onSurface, maxWidth = amountWidth)
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Box(modifier = GlanceModifier.fillMaxWidth().height(BAR_HEIGHT).shape(BAR_HEIGHT / 2, GlanceTheme.colors.widgetBackground)) {
            Box(
                modifier =
                    GlanceModifier
                        .width(maxOf(textWidth * spending.fraction, BAR_HEIGHT))
                        .height(BAR_HEIGHT)
                        .shape(BAR_HEIGHT / 2, barColor),
            ) {}
        }
    }
}

@Composable
private fun EntriesPage(
    titleRes: Int,
    entries: List<WidgetSummary.Entry>,
    size: DpSize,
    isMuted: Boolean,
) {
    val context = LocalContext.current
    val shown = entries.take(rowsFor(size.height))
    Column(modifier = GlanceModifier.fillMaxSize().opensApp()) {
        PageHeader(context.getString(titleRes), size)
        Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight().cornerRadius(GROUP_CORNER)) {
            shown.forEachIndexed { index, entry ->
                ListRow(
                    index = index,
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    extra = entry.payout?.source?.widgetExtra,
                ) { EntryContent(entry, size.width, isMuted) }
            }
        }
    }
}

@Composable
private fun RowScope.EntryContent(
    entry: WidgetSummary.Entry,
    width: Dp,
    isMuted: Boolean,
) {
    val context = LocalContext.current
    val payout = entry.payout
    val title =
        when {
            payout != null -> context.getString(payout.source.nameRes)
            entry.title.isNotBlank() -> entry.title
            else -> context.getString(if (entry.isDeposit) R.string.transaction_type_deposit else R.string.transaction_type_withdraw)
        }
    val amount = if (payout != null) GumroadFormat.timelineAmount(payout) else FormatUtil.formatAmount(entry.amountCents)
    val date = FormatUtil.formatDate(entry.timestamp)
    val isOnItsWay = payout != null && !payout.isUpcoming
    val textWidth = width - ROW_PADDING * 2 - AVATAR_SIZE - 10.dp
    val amountWidth = textWidth * 0.45f

    if (payout != null) {
        SourceIcon(payout.source, AVATAR_SIZE)
    } else {
        Avatar(entry.category, title, entry.isDeposit)
    }
    Spacer(modifier = GlanceModifier.width(10.dp))
    Column(modifier = GlanceModifier.defaultWeight()) {
        RowText(title, GlanceTheme.colors.onSurface, sizeSp = 15f)
        RowText(
            if (isOnItsWay) "${context.getString(payout.statusRes())} · $date" else date,
            GlanceTheme.colors.onSurfaceVariant,
            sizeSp = 12f,
        )
    }
    Amount(
        (if (entry.isDeposit) "+" else "−") + amount,
        sizeSp = 16f,
        color = if (isMuted) GlanceTheme.colors.onSurfaceVariant else if (entry.isDeposit) IN_COLOR else OUT_COLOR,
        maxWidth = amountWidth,
    )
}

@Composable
private fun PageHeader(
    title: String,
    size: DpSize,
) {
    if (size.height < HEADER_MIN_HEIGHT) return
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(HEADER_HEIGHT).padding(start = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Amount(title, sizeSp = 20f, color = GlanceTheme.colors.primary, maxWidth = size.width - 16.dp)
    }
}

@Composable
private fun ListRow(
    index: Int,
    modifier: GlanceModifier,
    extra: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    // Padding rather than spacers between rows, as Glance containers hold at most 10 children
    Box(modifier = modifier.padding(top = if (index == 0) 0.dp else ROW_GAP)) {
        Row(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .shape(4.dp, GlanceTheme.colors.surfaceVariant)
                    .clickable(actionStartActivity(openIntent(LocalContext.current, extra)))
                    .padding(horizontal = ROW_PADDING),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun Avatar(
    category: Category?,
    title: String,
    isDeposit: Boolean,
) {
    if (category == null) {
        SignBadge(isDeposit, AVATAR_SIZE)
        return
    }
    val context = LocalContext.current
    val avatar = WidgetGraphics.categoryAvatar(context, category, title, AVATAR_SIZE.value)
    Image(provider = ImageProvider(avatar), contentDescription = null, modifier = GlanceModifier.size(AVATAR_SIZE))
}

@Composable
private fun SignBadge(
    isDeposit: Boolean,
    size: Dp,
) {
    Box(
        modifier = GlanceModifier.size(size).shape(size / 2, (if (isDeposit) IN_CONTAINER else OUT_CONTAINER).resolved()),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(if (isDeposit) R.drawable.rounded_add_24 else R.drawable.rounded_remove_24),
            contentDescription = null,
            colorFilter = ColorFilter.tint((if (isDeposit) IN_COLOR else OUT_COLOR).resolved()),
            modifier = GlanceModifier.size(size * 0.6f),
        )
    }
}

@Composable
private fun Label(
    text: String,
    color: ColorProvider,
    maxWidth: Dp,
    sizeSp: Float = 13f,
) = RenderedText(text, sizeSp, color, maxWidth, WidgetText.Style.LABEL)

@Composable
private fun Amount(
    text: String,
    sizeSp: Float,
    color: ColorProvider,
    maxWidth: Dp,
) = RenderedText(text, sizeSp, color, maxWidth, WidgetText.Style.AMOUNT)

// Plain text for the many list rows: drawn text would push the widget towards the update size limit
@Composable
private fun RowText(
    text: String,
    color: ColorProvider,
    sizeSp: Float,
) {
    Text(text = text, style = TextStyle(color = color, fontSize = sizeSp.sp), maxLines = 1)
}

@Composable
private fun RenderedText(
    text: String,
    sizeSp: Float,
    color: ColorProvider,
    maxWidth: Dp,
    style: WidgetText.Style,
) {
    val context = LocalContext.current
    Image(
        provider = ImageProvider(WidgetText.render(context, text, sizeSp, color.getColor(context).toArgb(), style, maxWidth.value)),
        contentDescription = text,
    )
}

// Snap scrolling draws with Remote Compose, which only rounds a background that comes after the corners
private fun GlanceModifier.shape(
    radius: Dp,
    color: ColorProvider,
): GlanceModifier = cornerRadius(radius).background(color)

// Remote Compose skips day/night colours used as backgrounds
@Composable
private fun ColorProvider.resolved(): ColorProvider = ColorProvider(getColor(LocalContext.current))

@Composable
private fun GlanceModifier.opensApp(): GlanceModifier = clickable(actionStartActivity(openIntent(LocalContext.current)))

private fun bodyHeight(height: Dp): Dp = if (height < HEADER_MIN_HEIGHT) height else height - HEADER_HEIGHT

private fun rowsFor(height: Dp): Int = ((bodyHeight(height) + ROW_GAP) / (ROW_MIN_HEIGHT + ROW_GAP)).toInt().coerceIn(1, MAX_ROWS)

private fun openIntent(
    context: Context,
    // Which page MainActivity should open
    extra: String? = null,
): Intent =
    Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .apply { if (extra != null) putExtra(extra, true) }

private val PayoutSource.widgetExtra: String
    get() = if (this == PayoutSource.GITHUB) SponsorNotifications.EXTRA_OPEN_SPONSORS else GumroadWidget.EXTRA_OPEN_PAYOUTS

private val IN_COLOR = dayNightColor(day = Color(0xFF2E7D32), night = Color(0xFFA5D6A7))
private val OUT_COLOR = dayNightColor(day = Color(0xFFC62828), night = Color(0xFFEF9A9A))
private val IN_CONTAINER = dayNightColor(day = Color(0xFFC8E6C9), night = Color(0xFF1F4023))
private val OUT_CONTAINER = dayNightColor(day = Color(0xFFFFCDD2), night = Color(0xFF55262A))

private val PAGE_PADDING = 12.dp
private val HERO_PADDING = 12.dp
private val TILE_PADDING = 14.dp
private val GAP = 6.dp
private val GROUP_CORNER = 24.dp
private val BUTTON_WIDTH = 72.dp
private val BUTTON_HEIGHT = 48.dp
private val ROW_MIN_HEIGHT = 50.dp
private val ROW_PADDING = 12.dp
private val ROW_GAP = 2.dp
private val AVATAR_SIZE = 34.dp
private val BAR_HEIGHT = 8.dp
private val HEADER_HEIGHT = 40.dp
private val HEADER_MIN_HEIGHT = 140.dp
private val WIDE_WIDTH = 250.dp
private val TALL_HEIGHT = 160.dp
private val HERO_STACKED_HEIGHT = 124.dp
private val LABELLED_TILE_HEIGHT = 104.dp
private val TWO_PAYOUTS_HEIGHT = 116.dp
private val TWO_PAYOUTS_LABELLED_HEIGHT = 146.dp
private val DONUT_MIN_HEIGHT = 110.dp
private val MONEY_TILE_HEIGHT = 72.dp
private val STAT_TILE_HEIGHT = 60.dp
private val MONEY_TILE_PADDING = 16.dp
private val MONEY_ICON_SIZE = 40.dp
private const val MAX_OPEN_PAYOUTS = 3
private const val MAX_ROWS = 5
