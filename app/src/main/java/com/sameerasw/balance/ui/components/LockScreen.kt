package com.sameerasw.balance.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import com.sameerasw.balance.R

// Shown over the whole app while it's locked; it swallows touches so nothing behind can be used.
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(interactionSource = null, indication = null, onClick = {}),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_stat_name),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp),
        )
        Button(onClick = onUnlock) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_lock_24),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(stringResource(R.string.app_lock_unlock), modifier = Modifier.padding(start = 8.dp))
        }
    }
}
