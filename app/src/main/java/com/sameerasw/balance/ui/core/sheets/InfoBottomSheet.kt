package com.sameerasw.balance.ui.core.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.components.HelpAndGuidesContent
import com.sameerasw.balance.ui.components.MadebySameeraswCard
import com.sameerasw.balance.ui.components.dialogs.AboutSection
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.features.SectionLabel

@Composable
fun InfoBottomSheet(
    onAvatarLongClick: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    BalanceBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RoundedCardContainer { AboutSection(onAvatarLongClick = onAvatarLongClick) }
            MadebySameeraswCard()
            SectionLabel(stringResource(R.string.help_guides_title))
            HelpAndGuidesContent()
        }
    }
}
