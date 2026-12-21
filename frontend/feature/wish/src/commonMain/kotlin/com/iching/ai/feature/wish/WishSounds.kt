package com.iching.ai.feature.wish

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.iching.ai.platform.ZenSound
import com.iching.ai.platform.rememberSoundPlayer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The rite's sounds, each at the moment it marks. Nothing is kept for a screen that comes later, so turning or folding
 * the phone never plays one again; with sound off in the settings nothing is sent at all.
 */
internal class WishSounds(private val enabled: StateFlow<Boolean>) {
    private val _played = MutableSharedFlow<ZenSound>(extraBufferCapacity = 8)
    val played: SharedFlow<ZenSound> = _played.asSharedFlow()

    fun play(sound: ZenSound) {
        if (enabled.value) _played.tryEmit(sound)
    }
}

/** Plays [sounds] while the screen is in sight; one that falls while the app is away is dropped. */
@Composable
internal fun PlaySounds(sounds: SharedFlow<ZenSound>) {
    val player = rememberSoundPlayer()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(sounds, player, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { sounds.collect(player::play) }
    }
}
