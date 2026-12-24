package com.sameerasw.balance.gumroad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.utils.HapticUtil

@Composable
fun ConnectPage(
    isConnecting: Boolean,
    error: String?,
    onConnect: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .imePadding()
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.rounded_shopping_bag_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = stringResource(R.string.gumroad_connect_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ConnectForm(isConnecting = isConnecting, error = error, onConnect = onConnect)
    }
}

@Composable
private fun ConnectForm(
    isConnecting: Boolean,
    error: String?,
    onConnect: (String) -> Unit,
) {
    val view = LocalView.current
    val keyboard = LocalSoftwareKeyboardController.current
    // Not saveable: that would write the token into the activity's saved state.
    var token by remember { mutableStateOf("") }
    val submit = {
        HapticUtil.performUIHaptic(view)
        keyboard?.hide()
        onConnect(token)
    }

    OutlinedTextField(
        value = token,
        onValueChange = { token = it },
        label = { Text(stringResource(R.string.gumroad_token_label)) },
        supportingText = { Text(error ?: stringResource(R.string.gumroad_token_help)) },
        isError = error != null,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (token.isNotBlank()) submit() }),
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = submit,
        enabled = token.isNotBlank() && !isConnecting,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(56.dp),
    ) {
        if (isConnecting) {
            LoadingIndicator(modifier = Modifier.size(32.dp))
        } else {
            Text(text = stringResource(R.string.gumroad_connect))
        }
    }
}
