package com.bageecha.ui.photo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The plant's photo, made with Android's Bitmap off the main thread. */
internal class AndroidPhotoShrinker : PhotoShrinker {
    override suspend fun thumbnail(jpeg: ByteArray): ByteArray? = withContext(Dispatchers.Default) {
        runCatching { PhotoJpeg.thumbnail(jpeg) }.getOrNull()
    }
}
