package com.sameerasw.balance.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sameerasw.balance.utils.ColorUtil

// Pastel green for money in, pastel red for money out.
@Composable
fun amountColor(isDeposit: Boolean): Color = readablePastel(if (isDeposit) PASTEL_GREEN else PASTEL_RED)

// Pastels read well on dark surfaces but are too faint on light ones, so a richer shade is used there.
@Composable
fun readablePastel(pastel: Color): Color {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDarkSurface) pastel else ColorUtil.toRichColor(pastel)
}

private val PASTEL_GREEN = Color(0xFFA5D6A7)
private val PASTEL_RED = Color(0xFFEF9A9A)
