package com.iching.ai.platform

import androidx.compose.runtime.Composable

/** Keeps an image in the phone's photo library. */
interface ImageSaver {
    /** True when the picture was written; false when it failed or the person refused the permission. */
    suspend fun save(png: ByteArray, name: String): Boolean
}

@Composable
expect fun rememberImageSaver(): ImageSaver
