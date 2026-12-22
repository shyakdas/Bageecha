package com.bageecha.ui.photo

import kotlin.test.Test
import kotlin.test.assertEquals

class PhotoSizeTest {
    @Test
    fun aPhotoForTheAiIsOneGeminiTile() {
        assertEquals(768, PhotoSize.MAX_SIDE)
        assertEquals(320, PhotoSize.THUMBNAIL_SIDE)
    }

    @Test
    fun decodesBigPhotosInPowerOfTwoSteps() {
        assertEquals(1, PhotoSize.sampleSize(1200, 900))
        assertEquals(2, PhotoSize.sampleSize(1600, 1200))
        assertEquals(4, PhotoSize.sampleSize(4000, 3000))
        assertEquals(4, PhotoSize.sampleSize(3000, 6000))
    }

    @Test
    fun smallPhotosKeepTheirSize() {
        assertEquals(1, PhotoSize.sampleSize(700, 500))
        assertEquals(PixelSize(700, 500), PhotoSize.fit(700, 500))
        assertEquals(PixelSize(768, 768), PhotoSize.fit(768, 768))
    }

    @Test
    fun shrinksTheLongerSideToTheLimitKeepingTheShape() {
        assertEquals(PixelSize(768, 576), PhotoSize.fit(2000, 1500))
        assertEquals(PixelSize(288, 768), PhotoSize.fit(1500, 4000))
        assertEquals(PixelSize(768, 1), PhotoSize.fit(5000, 2))
    }
}
