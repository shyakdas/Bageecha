package com.bageecha.ui.photo

/** What Bageecha's own camera shows. */
sealed interface CameraStage {
    /** The live picture, ready for the shutter. */
    data object Live : CameraStage

    /** The shutter was pressed, or a photo from the gallery is loading. */
    data object Taking : CameraStage

    /** The photo just taken or picked, to use or take again. */
    class Review(val photo: ByteArray) : CameraStage

    /** No camera permission. [canAsk] while the phone's own prompt can still be shown. */
    data class NoAccess(val canAsk: Boolean) : CameraStage

    /** The phone has no camera, or it couldn't start. The gallery still works. */
    data object Unavailable : CameraStage
}

/** The camera's light (torch): [None] where the camera has none. */
enum class CameraLight { None, Off, On }
