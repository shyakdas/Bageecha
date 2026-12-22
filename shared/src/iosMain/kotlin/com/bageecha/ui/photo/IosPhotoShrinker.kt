@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.bageecha.ui.photo

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy

/** The plant's photo, made with UIKit off the main thread. */
internal class IosPhotoShrinker : PhotoShrinker {
    override suspend fun thumbnail(jpeg: ByteArray): ByteArray? = withContext(Dispatchers.Default) {
        runCatching { shrink(jpeg) }.getOrNull()
    }
}

private const val PERCENT = 100.0

private fun shrink(jpeg: ByteArray): ByteArray? {
    val image = jpeg.takeIf { it.isNotEmpty() }?.let { UIImage.imageWithData(it.toNSData()) } ?: return null
    val small = image.scaledDown(PhotoSize.THUMBNAIL_SIDE)
    return UIImageJPEGRepresentation(small, PhotoSize.THUMBNAIL_QUALITY / PERCENT)?.toByteArray()
}

/** The image redrawn so its longer side is at most [maxSide] pixels (one pixel per point). */
private fun UIImage.scaledDown(maxSide: Int): UIImage {
    val (width, height) = size.useContents { width to height }
    val target = PhotoSize.fit(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1), maxSide)
    val drawWidth = target.width.toDouble()
    val drawHeight = target.height.toDouble()
    val format = UIGraphicsImageRendererFormat.preferredFormat()
    format.scale = 1.0
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(drawWidth, drawHeight), format = format)
    return renderer.imageWithActions { _ -> drawInRect(CGRectMake(0.0, 0.0, drawWidth, drawHeight)) }
}

private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
}

private fun NSData.toByteArray(): ByteArray {
    val out = ByteArray(length.toInt())
    if (out.isNotEmpty()) out.usePinned { pinned -> memcpy(pinned.addressOf(0), bytes, length) }
    return out
}
