package com.bageecha.ui.photo

import androidx.compose.runtime.Composable

/**
 * Remembers a way to open Bageecha's own camera (full screen, with "Pick from gallery"; never the
 * phone's camera app). Calling the returned function opens it; [onPhoto] then gets the photo as a
 * JPEG no larger than [PhotoSize.MAX_SIDE] pixels a side, or null if the person closed the camera.
 */
@Composable
expect fun rememberTakePhoto(onPhoto: (ByteArray?) -> Unit): () -> Unit
