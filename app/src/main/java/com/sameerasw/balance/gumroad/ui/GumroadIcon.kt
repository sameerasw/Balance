package com.sameerasw.balance.gumroad.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.ui.components.CategoryIcon

@Composable
fun GumroadIcon(
    category: Category?,
    size: Dp,
) {
    if (category?.imageUri != null) {
        CategoryIcon(category = category, size = size)
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_gumroad),
            contentDescription = null,
            modifier = Modifier.size(size),
        )
    }
}
