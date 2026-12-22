package com.bageecha.ui.photo

import androidx.compose.runtime.Composable

/**
 * Remembers a way to open the phone's camera. Calling the returned function opens it; [onPhoto]
 * then gets the photo as a JPEG no larger than about 1,000 pixels a side, or null if the person
 * backed out or the phone has no camera app.
 */
@Composable
expect fun rememberTakePhoto(onPhoto: (ByteArray?) -> Unit): () -> Unit
