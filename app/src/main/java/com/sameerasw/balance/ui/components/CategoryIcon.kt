package com.sameerasw.balance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.ColorUtil

// Placeholder colors picked from the name until types get a color picker.
val Category.pastelColor: Color
    get() = ColorUtil.getPastelColorFor(colorKey)

val Category.richColor: Color
    get() = ColorUtil.getVibrantColorFor(colorKey)

private val Category.colorKey: String
    get() = name.trim().lowercase()

// Shows the first letter of the name; custom images will replace this once they can be set.
@Composable
fun CategoryIcon(
    category: Category,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color = category.pastelColor,
    contentColor: Color = category.richColor,
) {
    Box(
        modifier =
            modifier
                .size(size)
                .background(containerColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        CategoryInitial(category = category, color = contentColor)
    }
}

@Composable
fun CategoryInitial(
    category: Category,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = category.initial,
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = GoogleSansFlexRounded),
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}
