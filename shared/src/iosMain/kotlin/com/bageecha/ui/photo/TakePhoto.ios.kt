package com.bageecha.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.bageecha.platform.PlantPhotoBridge
import org.koin.compose.koinInject
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
@Composable
actual fun rememberTakePhoto(onPhoto: (ByteArray?) -> Unit): () -> Unit {
    val bridge = koinInject<PlantPhotoBridge>()
    val latestOnPhoto by rememberUpdatedState(onPhoto)
    return {
        bridge.takePhoto { base64 ->
            latestOnPhoto(base64?.let { runCatching { Base64.decode(it) }.getOrNull() })
        }
    }
}
