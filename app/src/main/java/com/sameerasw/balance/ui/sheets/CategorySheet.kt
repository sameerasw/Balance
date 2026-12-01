package com.sameerasw.balance.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.CategoryGroup
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.TransactionTypeToggle
import com.sameerasw.balance.ui.components.iconRes
import com.sameerasw.balance.ui.components.imageModel
import com.sameerasw.balance.ui.components.labelRes
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.components.richColor
import com.sameerasw.balance.ui.core.menus.SegmentedDropdownMenu
import com.sameerasw.balance.ui.core.menus.SegmentedDropdownMenuItem
import com.sameerasw.balance.ui.core.pickers.ColorSwatchPicker
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.utils.CategoryImageStore
import com.sameerasw.balance.utils.HapticUtil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun CategorySheet(
    onDismissRequest: () -> Unit,
    onSave: (category: Category, pickedImage: Uri?) -> Unit,
    onDelete: (Long) -> Unit,
    category: Category? = null,
    defaultType: TransactionType = TransactionType.WITHDRAWAL,
) {
    val view = LocalView.current
    var name by remember { mutableStateOf(category?.name ?: "") }
    var type by remember { mutableStateOf(category?.type ?: defaultType) }
    var color by remember { mutableStateOf(category?.color) }
    var group by remember { mutableStateOf(category?.group) }
    var existingImage by remember { mutableStateOf(category?.imageUri) }
    // A device content URI from the photo picker or an http(s) link; copied into app storage on save.
    var pickedImage by remember { mutableStateOf<Uri?>(null) }
    var showImageMenu by remember { mutableStateOf(false) }
    var showLinkField by remember { mutableStateOf(false) }
    var linkText by remember { mutableStateOf("") }
    val trimmedName = name.trim()
    val preview = Category(id = 0, name = trimmedName, type = type, imageUri = existingImage, color = color)
    val previewImage: Any? = pickedImage ?: preview.imageModel
    val hasImage = previewImage != null

    val imagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                pickedImage = uri
                showLinkField = false
                linkText = ""
            }
        }
    val pickFromDevice = {
        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val openImageMenu = {
        HapticUtil.performUIHaptic(view)
        showImageMenu = true
    }
    val removeImage = {
        HapticUtil.performUIHaptic(view)
        pickedImage = null
        existingImage = null
        linkText = ""
        showLinkField = false
    }
    val linkFocusRequester = remember { FocusRequester() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val nameFocusRequester = remember { FocusRequester() }

    // Focusing before the sheet settles makes the keyboard race the slide-in animation.
    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue == SheetValue.Expanded && sheetState.targetValue == SheetValue.Expanded }
            .first { it }
        if (category == null) nameFocusRequester.requestFocus()
    }

    val close: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        scope
            .launch { sheetState.hide() }
            .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
    }

    // An empty name is allowed: it makes a custom type whose transactions use their note as the title.
    val save = {
        HapticUtil.performVirtualKeyHaptic(view)
        // Copied from the existing type so fields this sheet doesn't edit (like its position) are kept.
        val groupKey = group?.name
        val edited =
            category?.copy(name = trimmedName, type = type, imageUri = existingImage, color = color, groupName = groupKey)
                ?: Category(id = 0, name = trimmedName, type = type, imageUri = existingImage, color = color, groupName = groupKey)
        onSave(edited, pickedImage)
        close()
    }

    BalanceBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    CategoryIcon(
                        category = preview,
                        imageModel = previewImage,
                        size = 64.dp,
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .clickable(onClickLabel = stringResource(R.string.category_pick_image), onClick = openImageMenu),
                    )
                    // Adds an image when there is none, removes it when there is one.
                    FilledIconButton(
                        onClick = { if (hasImage) removeImage() else openImageMenu() },
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 6.dp, y = 6.dp)
                                .size(28.dp),
                    ) {
                        Icon(
                            painter =
                                painterResource(
                                    id = if (hasImage) R.drawable.rounded_close_24 else R.drawable.rounded_add_photo_alternate_24,
                                ),
                            contentDescription =
                                stringResource(if (hasImage) R.string.category_remove_image else R.string.category_pick_image),
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    SegmentedDropdownMenu(
                        expanded = showImageMenu,
                        onDismissRequest = { showImageMenu = false },
                    ) {
                        SegmentedDropdownMenuItem(
                            text = { Text(stringResource(R.string.category_image_from_device)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_add_photo_alternate_24),
                                    contentDescription = null,
                                )
                            },
                            onClick = pickFromDevice,
                        )
                        SegmentedDropdownMenuItem(
                            text = { Text(stringResource(R.string.category_image_from_link)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_globe_24),
                                    contentDescription = null,
                                )
                            },
                            onClick = { showLinkField = true },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier =
                        Modifier
                            .weight(1f)
                            .focusRequester(nameFocusRequester),
                    label = { Text(stringResource(R.string.category_name)) },
                    supportingText =
                        if (trimmedName.isEmpty()) {
                            { Text(stringResource(R.string.category_name_empty_hint)) }
                        } else {
                            null
                        },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                )
            }

            AnimatedVisibility(
                visible = showLinkField,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                LaunchedEffect(Unit) { linkFocusRequester.requestFocus() }
                val isValidLink = CategoryImageStore.isWebUrl(linkText)
                OutlinedTextField(
                    value = linkText,
                    onValueChange = { text ->
                        linkText = text
                        pickedImage =
                            when {
                                CategoryImageStore.isWebUrl(text) -> Uri.parse(text.trim())
                                pickedImage?.scheme?.startsWith("http") == true -> null
                                else -> pickedImage
                            }
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(linkFocusRequester),
                    label = { Text(stringResource(R.string.category_image_link)) },
                    isError = linkText.isNotBlank() && !isValidLink,
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                )
            }

            Text(
                text = stringResource(R.string.category_group),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = group == null,
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        group = null
                    },
                    label = { Text(stringResource(R.string.category_group_none)) },
                )
                CategoryGroup.entries.forEach { option ->
                    FilterChip(
                        selected = group == option,
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            group = if (group == option) null else option
                        },
                        label = { Text(stringResource(option.labelRes)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = option.iconRes),
                                contentDescription = null,
                                tint = option.richColor,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }

            ColorSwatchPicker(
                selectedColor = color,
                onColorSelected = { color = it },
                autoColor = preview.copy(color = null).pastelColor,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransactionTypeToggle(
                    type = type,
                    onTypeChange = { type = it },
                    height = BOTTOM_ROW_HEIGHT,
                )
                if (category != null) {
                    FilledTonalIconButton(
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onDelete(category.id)
                            close()
                        },
                        shapes =
                            IconButtonDefaults.shapes(
                                shape = IconButtonDefaults.largeRoundShape,
                                pressedShape = IconButtonDefaults.largePressedShape,
                            ),
                        colors =
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        modifier = Modifier.size(BOTTOM_ROW_HEIGHT),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_delete_24),
                            contentDescription = stringResource(R.string.action_delete),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Button(
                    onClick = save,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(BOTTOM_ROW_HEIGHT),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_check_24),
                        contentDescription = stringResource(R.string.action_save),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
