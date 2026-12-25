package com.sameerasw.balance.ui.sheets

import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.gumroad.ui.glyphRes
import com.sameerasw.balance.gumroad.ui.titleRes
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.DatePickerCard
import com.sameerasw.balance.ui.components.MorphOverlay
import com.sameerasw.balance.ui.components.MorphSource
import com.sameerasw.balance.ui.components.labelRes
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.ui.theme.readablePastel
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// The details layout of TransactionSheet: everything known about one transaction, with a shortcut
// into editing it. Shared-element keys match TransactionEditContent.
@Composable
fun TransactionDetailsContent(
    transaction: Transaction,
    category: Category?,
    balanceAfterCents: Long,
    payout: GumroadPayout?,
    onShowPayout: (GumroadPayout) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: (timestamp: Long) -> Unit,
) {
    var isPickingDuplicateDate by remember { mutableStateOf(false) }
    val duplicateTransition = updateTransition(isPickingDuplicateDate.takeIf { it }, label = "duplicate_date")
    val screenOverlay = LocalScreenOverlaySlot.current
    if (screenOverlay != null) {
        val pickerOverlay: @Composable BoxScope.() -> Unit = {
            MorphOverlay(
                transition = duplicateTransition,
                sharedKey = { DUPLICATE_PICKER_KEY },
                shape = MaterialTheme.shapes.extraLarge,
                onDismiss = { isPickingDuplicateDate = false },
            ) { _, cardModifier ->
                DatePickerCard(
                    // Today's date at the original time of day.
                    initialMillis =
                        Instant
                            .ofEpochMilli(transaction.timestamp)
                            .atZone(ZoneId.systemDefault())
                            .with(LocalDate.now())
                            .toInstant()
                            .toEpochMilli(),
                    onConfirm = { picked ->
                        isPickingDuplicateDate = false
                        onDuplicate(picked)
                    },
                    onDismiss = { isPickingDuplicateDate = false },
                    modifier = cardModifier,
                )
            }
        }
        SideEffect { screenOverlay.value = pickerOverlay }
        DisposableEffect(screenOverlay) { onDispose { screenOverlay.value = null } }
    }
    val context = LocalContext.current
    val view = LocalView.current
    val isDeposit = transaction.type == TransactionType.DEPOSIT
    val typeLabel = stringResource(transaction.type.labelRes())
    // Custom (nameless) types are titled by the note, matching the chat bubble.
    val title =
        when {
            category == null -> typeLabel
            category.isCustom -> transaction.note.ifBlank { stringResource(R.string.category_custom) }
            else -> category.name
        }
    val fullDate =
        Instant
            .ofEpochMilli(transaction.timestamp)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))

    Column(
        modifier =
            Modifier
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (category != null) {
                CategoryIcon(category = category, size = 56.dp)
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = category?.let { readablePastel(it.pastelColor) } ?: MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                )
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SharedAmount(
            keyPrefix = sharedKeyPrefix(transaction.id),
            sign = if (isDeposit) "+" else "−",
            digits = FormatUtil.formatAmount(transaction.amountCents),
            signColor = amountColor(isDeposit),
            digitsColor = amountColor(isDeposit),
        )

        RoundedCardContainer {
            DetailRow(iconRes = R.drawable.rounded_calendar_today_24, modifier = Modifier.sheetSharedBounds(SHARED_DATE)) {
                DetailValue(fullDate)
            }
            DetailRow(iconRes = R.drawable.rounded_schedule_24, modifier = Modifier.sheetSharedBounds(SHARED_TIME)) {
                DetailValue(FormatUtil.formatTime(context, transaction.timestamp))
            }
            if (transaction.note.isNotBlank()) {
                DetailRow(
                    iconRes = R.drawable.rounded_description_24,
                    label = stringResource(R.string.transaction_note),
                    modifier = Modifier.sheetSharedBounds(SHARED_NOTE),
                ) {
                    DetailValue(transaction.note)
                }
            }
            if (payout != null) {
                DetailRow(
                    iconRes = payout.source.glyphRes,
                    label = stringResource(payout.source.titleRes),
                    modifier =
                        Modifier.clickable {
                            HapticUtil.performUIHaptic(view)
                            onShowPayout(payout)
                        },
                ) {
                    DetailValue(
                        "${GumroadFormat.money(payout.amountCents, payout.currency)} · ${GumroadFormat.date(payout.createdAt)}",
                    )
                }
            }
            // The balance just before this transaction, then right after it.
            DetailRow(iconRes = R.drawable.rounded_payments_24, modifier = Modifier.sheetSharedBounds(SHARED_BALANCE)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DetailValue(FormatUtil.formatAmount(balanceAfterCents - transaction.signedAmountCents))
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_arrow_forward_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    DetailValue(FormatUtil.formatAmount(balanceAfterCents))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SplitButtonDefaults.LeadingButton(
                onClick = {
                    HapticUtil.performHeavyHaptic(view)
                    onDelete()
                },
                shapes = SplitButtonDefaults.leadingButtonShapesFor(BOTTOM_ROW_HEIGHT),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                modifier = Modifier.size(width = 80.dp, height = BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_delete_24),
                    contentDescription = stringResource(R.string.action_delete),
                    modifier = Modifier.size(20.dp),
                )
            }
            // Duplicate: grows into a date picker; the copy lands on the picked day at the same time.
            MorphSource(
                transition = duplicateTransition,
                id = true,
                sharedKey = DUPLICATE_PICKER_KEY,
                shape = RoundedCornerShape(DUPLICATE_CORNER),
            ) { morphModifier ->
                Button(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        isPickingDuplicateDate = true
                    },
                    shape = RoundedCornerShape(DUPLICATE_CORNER),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = morphModifier.size(width = 56.dp, height = BOTTOM_ROW_HEIGHT),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_content_copy_24),
                        contentDescription = stringResource(R.string.action_duplicate),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            SplitButtonDefaults.TrailingButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onEdit()
                },
                shapes = SplitButtonDefaults.trailingButtonShapesFor(BOTTOM_ROW_HEIGHT),
                modifier =
                    Modifier
                        .weight(1f)
                        .height(BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_edit_24),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_edit))
            }
        }
    }
}

@Composable
private fun DetailRow(
    iconRes: Int,
    label: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ListItem(
        leadingContent = {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        },
        overlineContent =
            label?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        headlineContent = content,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun DetailValue(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

private const val DUPLICATE_PICKER_KEY = "duplicate_date"

// Inner corners of the middle button, matching the split button halves beside it.
private val DUPLICATE_CORNER = 4.dp
