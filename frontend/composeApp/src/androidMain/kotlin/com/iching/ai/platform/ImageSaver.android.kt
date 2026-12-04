package com.iching.ai.platform

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes into Pictures/IChing through MediaStore. Android 10 and later need no permission for that;
 * Android 8 and 9 ask for storage access the first time.
 */
private class AndroidImageSaver(
    private val context: Context,
    private val askForStorage: suspend () -> Boolean,
) : ImageSaver {
    override suspend fun save(png: ByteArray, name: String): Boolean {
        val scoped = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        if (!scoped) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted && !askForStorage()) return false
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (scoped) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/IChing")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                val written = resolver.openOutputStream(uri)?.use { it.write(png); true } ?: false
                if (!written) {
                    resolver.delete(uri, null, null)
                    return@runCatching false
                }
                if (scoped) resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                true
            }.getOrDefault(false)
        }
    }
}

@Composable
actual fun rememberImageSaver(): ImageSaver {
    val context = LocalContext.current
    val pending = remember { arrayOfNulls<CompletableDeferred<Boolean>>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pending[0]?.complete(granted)
        pending[0] = null
    }
    return remember(context) {
        AndroidImageSaver(context) {
            val answer = CompletableDeferred<Boolean>().also { pending[0] = it }
            launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            answer.await()
        }
    }
}
