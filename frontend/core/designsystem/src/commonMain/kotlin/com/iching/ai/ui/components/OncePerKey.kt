package com.iching.ai.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope

/**
 * A LaunchedEffect that remembers what it last ran for, even when Android rebuilds the screen (folding a phone
 * does that): a sound or a buzz belongs to the moment it marks and must not play again.
 * [key] is compared as text, so pass a number, an enum or a string.
 */
@Composable
fun OncePerKey(key: Any, block: suspend CoroutineScope.() -> Unit) {
    val now = key.toString()
    var done by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(now) {
        if (done != now) {
            done = now
            block()
        }
    }
}
