package com.sameerasw.balance.ui.core.pickers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.utils.ColorUtil
import com.sameerasw.balance.utils.HapticUtil

// Carousel of color swatches, based on Essentials' picker. A null color is the "auto" swatch.
@Composable
fun ColorSwatchPicker(
    selectedColor: Int?,
    onColorSelected: (Int?) -> Unit,
    autoColor: Color,
    modifier: Modifier = Modifier,
    colors: List<Color> = ColorUtil.pastelPalette,
) {
    val view = LocalView.current
    val swatches: List<Int?> = listOf(null) + colors.map { it.toArgb() }
    val state = rememberCarouselState { swatches.size }
    val autoLabel = stringResource(R.string.color_auto)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceBright)
                .padding(vertical = 8.dp),
    ) {
        HorizontalMultiBrowseCarousel(
            state = state,
            preferredItemWidth = 44.dp,
            minSmallItemWidth = 10.dp,
            maxSmallItemWidth = 40.dp,
            itemSpacing = 6.dp,
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp),
        ) { index ->
            val swatch = swatches[index]
            val isSelected = swatch == selectedColor
            val fill = swatch?.let { Color(it) } ?: autoColor
            val onFill = ColorUtil.toRichColor(fill)

            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .maskClip(RoundedCornerShape(14.dp))
                        .background(fill)
                        .clickable {
                            HapticUtil.performUIHaptic(view)
                            onColorSelected(swatch)
                        }.semantics {
                            if (swatch == null) contentDescription = autoLabel
                            selected = isSelected
                            role = Role.RadioButton
                        },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isSelected ->
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_check_24),
                            contentDescription = null,
                            tint = onFill,
                            modifier = Modifier.size(18.dp),
                        )

                    swatch == null ->
                        Text(
                            text = "A",
                            color = onFill,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                }
            }
        }
    }
}
