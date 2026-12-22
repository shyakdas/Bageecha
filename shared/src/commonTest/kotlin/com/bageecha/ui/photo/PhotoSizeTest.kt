package com.bageecha.ui.photo

import kotlin.test.Test
import kotlin.test.assertEquals

class PhotoSizeTest {
    @Test
    fun decodesBigPhotosInPowerOfTwoSteps() {
        assertEquals(1, PhotoSize.sampleSize(1600, 1200))
        assertEquals(2, PhotoSize.sampleSize(4000, 3000))
        assertEquals(4, PhotoSize.sampleSize(3000, 6000))
    }

    @Test
    fun smallPhotosKeepTheirSize() {
        assertEquals(1, PhotoSize.sampleSize(800, 600))
        assertEquals(PixelSize(800, 600), PhotoSize.fit(800, 600))
        assertEquals(PixelSize(1024, 1024), PhotoSize.fit(1024, 1024))
    }

    @Test
    fun shrinksTheLongerSideToTheLimitKeepingTheShape() {
        assertEquals(PixelSize(1024, 768), PhotoSize.fit(2000, 1500))
        assertEquals(PixelSize(384, 1024), PhotoSize.fit(1500, 4000))
        assertEquals(PixelSize(1024, 1), PhotoSize.fit(5000, 2))
    }
}
