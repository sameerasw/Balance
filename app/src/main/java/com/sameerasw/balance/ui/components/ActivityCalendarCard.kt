package com.sameerasw.balance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.utils.HapticUtil
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

// Money in and out on one day.
data class DayFlow(
    val inCents: Long,
    val outCents: Long,
) {
    val largest: Long get() = maxOf(inCents, outCents)

    // Coloured by whichever way more money went that day.
    val isMostlyIn: Boolean get() = inCents > outCents
}

// A month calendar for jumping to a day. Each day is tinted in the deposit or withdrawal colour,
// whichever was larger that day, stronger the more moved; the picked day and today get an outline.
// Tapping a day picks it straight away.
@Composable
fun ActivityCalendarCard(
    initialDate: LocalDate,
    dailyTotals: Map<LocalDate, DayFlow>,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var month by remember { mutableStateOf(YearMonth.from(initialDate)) }
    val today = LocalDate.now()
    val firstDayOfWeek = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val busiest = remember(month, dailyTotals) {
        (1..month.lengthOfMonth()).maxOfOrNull { dailyTotals[month.atDay(it)]?.largest ?: 0L }?.coerceAtLeast(1L) ?: 1L
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        month = month.minusMonths(1)
                    },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_chevron_backward_24),
                        contentDescription = stringResource(R.string.summary_previous_month),
                    )
                }
                Text(
                    text = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        month = month.plusMonths(1)
                    },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_chevron_forward_24),
                        contentDescription = stringResource(R.string.summary_next_month),
                    )
                }
            }

            val weekDays = (0 until 7).map { firstDayOfWeek.plus(it.toLong()) }
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { day ->
                    Text(
                        text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Blank cells before the 1st so it lands under its weekday.
            val leading = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
            val cells = List(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (date != null) {
                                val flow = dailyTotals[date]
                                DayCell(
                                    date = date,
                                    intensity = (flow?.largest ?: 0L).toFloat() / busiest,
                                    isMostlyIn = flow?.isMostlyIn == true,
                                    isMarked = date == initialDate || date == today,
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        onPick(date)
                                    },
                                )
                            }
                        }
                    }
                    repeat(7 - week.size) { Box(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    // 0 for a day with nothing, 1 for the month's busiest day.
    intensity: Float,
    isMostlyIn: Boolean,
    isMarked: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val hasActivity = intensity > 0f
    // A floor keeps even small days visibly tinted.
    val tint = if (hasActivity) amountColor(isMostlyIn).copy(alpha = 0.18f + 0.82f * intensity) else null
    val textColor = if (hasActivity && intensity > 0.5f) scheme.surface else scheme.onSurface
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .then(if (tint != null) Modifier.background(tint) else Modifier)
                .then(if (isMarked) Modifier.border(2.dp, scheme.primary, CircleShape) else Modifier)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
        )
    }
}
