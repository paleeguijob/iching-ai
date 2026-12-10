package com.iching.ai.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage
import platform.UIKit.UIImageWriteToSavedPhotosAlbum

/** Adds to the photo library; iOS asks once, with NSPhotoLibraryAddUsageDescription from Info.plist. */
private class IosImageSaver : ImageSaver {
    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    override suspend fun save(png: ByteArray, name: String): Boolean {
        val data = png.usePinned { NSData.create(bytes = it.addressOf(0), length = png.size.toULong()) }
        val image = UIImage.imageWithData(data) ?: return false
        UIImageWriteToSavedPhotosAlbum(image, null, null, null)
        return true
    }
}

@Composable
actual fun rememberImageSaver(): ImageSaver = remember { IosImageSaver() }
