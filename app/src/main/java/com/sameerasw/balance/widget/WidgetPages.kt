package com.sameerasw.balance.widget

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.balance.R

// Listed in their default order. Saved by name, so renaming one loses its place.
enum class SummaryPage(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    OVERVIEW(R.string.widget_page_overview, R.drawable.ic_stat_name),
    GUMROAD(R.string.gumroad, R.drawable.ic_gumroad_glyph),
    GITHUB(R.string.sponsors_title, R.drawable.brand_github),
    COFFEE(R.string.coffee_title, R.drawable.rounded_local_cafe_24),
    UPCOMING(R.string.summary_widget_upcoming, R.drawable.rounded_calendar_today_24),
    RECENT(R.string.summary_widget_recent, R.drawable.rounded_history_24),
    MONTH(R.string.island_this_month, R.drawable.rounded_insights_24),
}

data class WidgetPages(
    val visible: List<SummaryPage>,
    val hidden: List<SummaryPage>,
) {
    fun serialize(): String = listOf(visible, hidden).joinToString(SECTION_SEPARATOR) { pages -> pages.joinToString(",") { it.name } }

    companion object {
        private const val SECTION_SEPARATOR = "|"

        val DEFAULT = WidgetPages(visible = SummaryPage.entries, hidden = emptyList())

        // Pages added in a later version show up at the end instead of going missing.
        fun parse(value: String?): WidgetPages {
            if (value == null) return DEFAULT
            val sections = value.split(SECTION_SEPARATOR).map(::pagesIn)
            val hidden = sections.getOrNull(1).orEmpty()
            val visible = sections.first().filter { it !in hidden }
            return WidgetPages(visible + SummaryPage.entries.filter { it !in visible && it !in hidden }, hidden)
        }

        private fun pagesIn(section: String): List<SummaryPage> =
            section.split(',').mapNotNull { name -> SummaryPage.entries.firstOrNull { it.name == name } }.distinct()
    }
}
