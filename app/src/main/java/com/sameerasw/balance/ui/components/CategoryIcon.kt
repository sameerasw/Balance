package com.sameerasw.balance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.ColorUtil
import java.io.File

// The picked color, or one chosen from the name when the type is left on auto.
val Category.pastelColor: Color
    get() = color?.let { Color(it) } ?: ColorUtil.getPastelColorFor(name.trim().lowercase())

val Category.richColor: Color
    get() = ColorUtil.toRichColor(pastelColor)

// What Coil should load for the icon: the copied file, or null to show the letter.
val Category.imageModel: Any?
    get() = imageUri?.let { File(it) }

// Image icons fill the circle with a border in the type's color; otherwise the first letter is shown.
@Composable
fun CategoryIcon(
    category: Category,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    imageModel: Any? = category.imageModel,
) {
    if (imageModel != null) {
        AsyncImage(
            model = imageModel,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(width = borderWidthFor(size), color = category.pastelColor, shape = CircleShape),
        )
    } else {
        Box(
            modifier =
                modifier
                    .size(size)
                    .background(category.pastelColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CategoryInitial(category = category, color = category.richColor)
        }
    }
}

@Composable
fun CategoryImage(
    model: Any,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = model,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
fun CategoryInitial(
    category: Category,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (category.isCustom) {
        Icon(
            painter = painterResource(id = R.drawable.rounded_edit_24),
            contentDescription = null,
            tint = color,
            modifier = modifier.size(22.dp),
        )
    } else {
        Text(
            text = category.initial,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = GoogleSansFlexRounded),
            color = color,
            maxLines = 1,
            modifier = modifier,
        )
    }
}

private fun borderWidthFor(size: Dp): Dp = if (size >= 48.dp) 3.dp else 2.dp
