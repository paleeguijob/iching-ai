package com.iching.ai.ui.layout

import androidx.compose.ui.window.DialogProperties

internal actual fun wholeWindowDialog(dismissible: Boolean) = DialogProperties(
    dismissOnBackPress = dismissible,
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false,
    usePlatformInsets = false,
    useSoftwareKeyboardInset = false,
)
