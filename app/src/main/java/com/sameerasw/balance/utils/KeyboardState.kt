package com.sameerasw.balance.utils

import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Reads the keyboard from the current window's own view. Compose's WindowInsets.isImeVisible does
// not update reliably inside a ModalBottomSheet, which runs in a separate window.
@Composable
fun rememberKeyboardVisible(): State<Boolean> {
    val view = LocalView.current
    val isVisible = remember { mutableStateOf(false) }

    DisposableEffect(view) {
        fun update() {
            isVisible.value = ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
        val listener = ViewTreeObserver.OnGlobalLayoutListener { update() }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        update()
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
    }
    return isVisible
}
