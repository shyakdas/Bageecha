package com.bageecha.testing

import com.bageecha.ui.photo.PhotoShrinker

/** Stands in for the platform's photo shrinker: the "small" copy is the photo with a marker byte in front. */
class TestPhotoShrinker : PhotoShrinker {
    var calls = 0

    override suspend fun thumbnail(jpeg: ByteArray): ByteArray {
        calls++
        return small(jpeg)
    }

    companion object {
        private const val MARK: Byte = 7

        /** What [thumbnail] makes of [jpeg]. */
        fun small(jpeg: ByteArray): ByteArray = byteArrayOf(MARK) + jpeg
    }
}
