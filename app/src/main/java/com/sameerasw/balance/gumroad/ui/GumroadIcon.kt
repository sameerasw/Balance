package com.sameerasw.balance.gumroad.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.gumroad.data.PayoutSource
import com.sameerasw.balance.ui.components.CategoryIcon

@Composable
fun GumroadIcon(
    category: Category?,
    size: Dp,
    source: PayoutSource = PayoutSource.GUMROAD,
) {
    if (category?.imageUri != null) {
        CategoryIcon(category = category, size = size)
    } else if (source == PayoutSource.GITHUB) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(size)
                    .background(MaterialTheme.colorScheme.onSurface, CircleShape),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.brand_github),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(size * 0.6f),
            )
        }
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_gumroad),
            contentDescription = null,
            modifier = Modifier.size(size),
        )
    }
}

@get:StringRes
val PayoutSource.titleRes: Int
    get() = if (this == PayoutSource.GITHUB) R.string.sponsors_payout else R.string.gumroad_payout

@get:DrawableRes
val PayoutSource.glyphRes: Int
    get() = if (this == PayoutSource.GITHUB) R.drawable.brand_github else R.drawable.ic_gumroad_glyph
