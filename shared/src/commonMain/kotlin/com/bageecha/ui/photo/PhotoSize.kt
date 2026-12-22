package com.bageecha.ui.photo

/** A width and height in pixels. */
data class PixelSize(val width: Int, val height: Int)

/**
 * How big a plant photo may be before it goes to the AI: 768 pixels a side, as a JPEG. Gemini cuts a
 * picture into 768-pixel tiles, so this is one tile, sent and read sooner than a bigger photo.
 */
object PhotoSize {
    const val MAX_SIDE = 768
    const val JPEG_QUALITY = 85

    /** A plant's own photo, kept in its document: about 320 pixels a side, well under 40 KB. */
    const val THUMBNAIL_SIDE = 320
    const val THUMBNAIL_QUALITY = 70

    /**
     * The largest power-of-two step for decoding a [width] by [height] photo (Android's
     * `inSampleSize`) that still leaves its longer side at least [maxSide], so the last resize to
     * [fit] stays sharp while the phone never holds the full-size picture.
     */
    fun sampleSize(width: Int, height: Int, maxSide: Int = MAX_SIDE): Int {
        var sample = 1
        while (width / (sample * 2) >= maxSide || height / (sample * 2) >= maxSide) sample *= 2
        return sample
    }

    /** [width] by [height] shrunk, keeping its shape, so the longer side is at most [maxSide]. */
    fun fit(width: Int, height: Int, maxSide: Int = MAX_SIDE): PixelSize {
        val longest = maxOf(width, height)
        if (longest <= maxSide) return PixelSize(width, height)
        return PixelSize(
            width = (width.toLong() * maxSide / longest).toInt().coerceAtLeast(1),
            height = (height.toLong() * maxSide / longest).toInt().coerceAtLeast(1),
        )
    }
}
