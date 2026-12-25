package com.sameerasw.balance.gumroad.ui

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.GumroadViewModel
import com.sameerasw.balance.gumroad.data.api.ProductDto
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.ui.features.SectionLabel
import com.sameerasw.balance.utils.HapticUtil

@Composable
fun ProductsSection(viewModel: GumroadViewModel) {
    val context = LocalContext.current
    val products = viewModel.products
    val items = products.items.orEmpty()
    var shownId by remember { mutableStateOf<String?>(null) }
    val showError: (String?) -> Unit = { message -> Toast.makeText(context, message, Toast.LENGTH_LONG).show() }

    LaunchedEffect(Unit) { viewModel.refreshProducts() }

    if (products.items?.isEmpty() == true) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.gumroad_products))
        if (products.isRefreshing && products.items != null) LoadingIndicator(modifier = Modifier.size(24.dp))
    }
    RoundedCardContainer(modifier = Modifier.animateContentSize()) {
        items.forEachIndexed { index, product ->
            key(product.id) {
                ProductRow(product = product, index = index, count = items.size, onClick = { shownId = product.id })
            }
        }
        if (products.refreshError != null) {
            GumroadError(message = products.refreshError, onRetry = { viewModel.refreshProducts(force = true) })
        } else if (products.items == null) {
            LoadingRow()
        }
    }

    items.firstOrNull { it.id == shownId }?.let { product ->
        ProductSheet(
            product = product,
            onSetPublished = { published -> viewModel.setProductPublished(product, published, showError) },
            onDelete = {
                shownId = null
                viewModel.deleteProduct(product.id, showError)
            },
            onDismiss = { shownId = null },
        )
    }
}

@Composable
private fun ProductRow(
    product: ProductDto,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val isPublished = product.published == true
    SegmentRow(shape = segmentShape(index, count), onClick = onClick) {
        if (!product.thumbnailUrl.isNullOrEmpty()) {
            AsyncImage(
                model = product.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(if (isPublished) R.string.gumroad_product_published else R.string.gumroad_product_hidden),
                style = MaterialTheme.typography.bodySmall,
                color = if (isPublished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = product.formattedPrice.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            product.salesCount?.takeIf { it.isNotEmpty() }?.let {
                Text(
                    text = stringResource(R.string.gumroad_product_sales, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private enum class ProductAction { TOGGLE, DELETE }

@Composable
private fun ProductSheet(
    product: ProductDto,
    onSetPublished: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isPublished = product.published == true
    var pendingAction by remember { mutableStateOf<ProductAction?>(null) }

    BalanceBottomSheet(onDismissRequest = onDismiss, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = product.name.orEmpty(), style = MaterialTheme.typography.headlineSmall)
            RoundedCardContainer {
                DetailItem(stringResource(R.string.gumroad_product_price), product.formattedPrice.orEmpty())
                product.salesCount?.takeIf { it.isNotEmpty() }?.let {
                    DetailItem(stringResource(R.string.gumroad_tab_sales), it)
                }
                product.salesUsdCents?.toBigDecimalOrNull()?.let {
                    DetailItem(stringResource(R.string.gumroad_product_revenue), GumroadFormat.money(it.toLong(), "USD"))
                }
                product.shortUrl?.let { DetailItem(stringResource(R.string.gumroad_product_link), it) }
            }
            product.description?.takeIf { it.isNotBlank() }?.let { description ->
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceBright,
                ) {
                    Text(
                        text = remember(description) { AnnotatedString.fromHtml(description) },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            if (!product.tags.isNullOrEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    product.tags.forEach { tag ->
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = if (isPublished) R.drawable.rounded_visibility_24 else R.drawable.rounded_visibility_off_24,
                    title = stringResource(R.string.gumroad_product_published),
                    isChecked = isPublished,
                    onCheckedChange = { pendingAction = ProductAction.TOGGLE },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_delete_24,
                    title = stringResource(R.string.gumroad_product_delete),
                    showToggle = false,
                    onClick = { pendingAction = ProductAction.DELETE },
                )
            }
        }
    }

    pendingAction?.let { action ->
        ConfirmDialog(
            title =
                stringResource(
                    when {
                        action == ProductAction.DELETE -> R.string.gumroad_product_delete_title
                        isPublished -> R.string.gumroad_product_hide_title
                        else -> R.string.gumroad_product_publish_title
                    },
                ),
            text = if (action == ProductAction.DELETE) stringResource(R.string.gumroad_product_delete_desc) else null,
            confirmLabel = stringResource(if (action == ProductAction.DELETE) R.string.action_delete else R.string.action_confirm),
            onConfirm = {
                pendingAction = null
                if (action == ProductAction.DELETE) onDelete() else onSetPublished(!isPublished)
            },
            onDismiss = { pendingAction = null },
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String?,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = text?.let { { Text(it) } },
        confirmButton = {
            TextButton(
                onClick = {
                    HapticUtil.performHeavyHaptic(view)
                    onConfirm()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
