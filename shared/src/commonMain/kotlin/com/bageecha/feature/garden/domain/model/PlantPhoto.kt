package com.bageecha.feature.garden.domain.model

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * A small JPEG of the plant (about 320 pixels on its longer side), kept base64 in its own document
 * (`users/{uid}/plantPhotos/{plantId}`, see [com.bageecha.feature.garden.domain.PlantPhotoRepository])
 * so it shows on every phone the owner signs in on. Two photos are equal when their bytes are, so
 * screens only decode a photo again when it changes.
 */
@OptIn(ExperimentalEncodingApi::class)
class PlantPhoto(val base64: String) {
    /** The JPEG bytes, decoded the first time they are needed. */
    val jpeg: ByteArray by lazy { Base64.decode(base64) }

    override fun equals(other: Any?): Boolean = other is PlantPhoto && other.base64 == base64

    override fun hashCode(): Int = base64.hashCode()

    override fun toString(): String = "PlantPhoto(${base64.length} characters)"

    companion object {
        fun of(jpeg: ByteArray): PlantPhoto = PlantPhoto(Base64.encode(jpeg))
    }
}
