package com.sameerasw.balance.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntSize
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import kotlinx.coroutines.launch

enum class TransactionSheetMode {
    DETAILS,
    EDIT,
}

// One sheet for viewing, adding and editing. Switching between details and edit keeps the sheet open
// and morphs the shared pieces (amount digits, date, time, note, balance) from one layout into the
// other. Opened on details, saving or going back returns to details; opened on edit, saving closes it.
@Composable
fun TransactionSheet(
    // Latest saved version, or null for a new transaction.
    transaction: Transaction?,
    startMode: TransactionSheetMode,
    categories: List<Category>,
    balanceCents: Long,
    balanceAfterCents: Long,
    onStartEditing: (Transaction) -> Unit,
    onStopEditing: () -> Unit,
    onDraftChange: (TransactionDraft?) -> Unit,
    onSave: (original: Transaction?, type: TransactionType, amountCents: Long, note: String, categoryId: Long?, timestamp: Long?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var mode by remember { mutableStateOf(if (transaction == null) TransactionSheetMode.EDIT else startMode) }
    val returnsToDetails = startMode == TransactionSheetMode.DETAILS && transaction != null

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val close: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        scope
            .launch { sheetState.hide() }
            .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
    }
    val backToDetails = {
        focusManager.clearFocus()
        keyboardController?.hide()
        mode = TransactionSheetMode.DETAILS
    }

    // Scrollable so the note row can never push the keypad and save button off a short screen.
    BalanceBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        scrollState = rememberScrollState(),
    ) {
        // Declared inside the sheet so it takes priority over the sheet's own back-to-dismiss.
        BackHandler(enabled = mode == TransactionSheetMode.EDIT && returnsToDetails) {
            onStopEditing()
            backToDetails()
        }

        SharedTransitionLayout {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (fadeIn(tween(durationMillis = 220, delayMillis = 90)) togetherWith fadeOut(tween(durationMillis = 90)))
                        .using(
                            SizeTransform(clip = false) { _, _ ->
                                spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                    visibilityThreshold = IntSize.VisibilityThreshold,
                                )
                            },
                        )
                },
                label = "transaction_sheet_mode",
            ) { targetMode ->
                CompositionLocalProvider(
                    LocalSheetSharedTransitionScope provides this@SharedTransitionLayout,
                    LocalSheetAnimatedVisibilityScope provides this,
                ) {
                    when {
                        targetMode == TransactionSheetMode.DETAILS && transaction != null ->
                            TransactionDetailsContent(
                                transaction = transaction,
                                category = transaction.categoryId?.let { id -> categories.firstOrNull { it.id == id } },
                                balanceAfterCents = balanceAfterCents,
                                onEdit = {
                                    onStartEditing(transaction)
                                    mode = TransactionSheetMode.EDIT
                                },
                            )

                        else ->
                            TransactionEditContent(
                                transaction = transaction,
                                categories = categories,
                                balanceCents = balanceCents,
                                onDraftChange = onDraftChange,
                                onSave = { type, amountCents, note, categoryId, timestamp ->
                                    onSave(transaction, type, amountCents, note, categoryId, timestamp)
                                    if (returnsToDetails) backToDetails() else close()
                                },
                            )
                    }
                }
            }
        }
    }
}
