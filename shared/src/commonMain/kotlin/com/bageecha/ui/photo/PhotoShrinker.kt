package com.bageecha.ui.photo

/**
 * Makes the small copy of a camera photo that is kept as the plant's photo: at most
 * [PhotoSize.THUMBNAIL_SIDE] pixels a side, as a JPEG at [PhotoSize.THUMBNAIL_QUALITY]. Each platform
 * binds its own (Android's Bitmap, iOS's UIKit) and does the work off the main thread.
 */
interface PhotoShrinker {
    /** The small JPEG, or null when [jpeg] can't be read. */
    suspend fun thumbnail(jpeg: ByteArray): ByteArray?
}
