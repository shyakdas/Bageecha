package com.bageecha.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.domain.model.PlantPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * Plant photos ready to draw in lists and cards. Each tile reads only its own plant's photo
 * document, and the last [CACHE_SIZE] decoded photos are kept, so scrolling back through a long
 * list draws them at once instead of decoding them again. Collect [photo] where Compose collects
 * (the main thread): the cache is only touched there, and the decoding itself runs on
 * [Dispatchers.Default].
 */
class PlantPhotos(private val repository: PlantPhotoRepository) {
    private class Decoded(val photo: PlantPhoto, val image: ImageBitmap)

    /** Least recently drawn first. */
    private val recent = LinkedHashMap<String, Decoded>()

    /** The plant's last decoded photo, to draw straight away while its document is read again. */
    fun cached(plantId: String): ImageBitmap? = recent[plantId]?.image

    /** The plant's photo, decoded, again each time it changes; null while it has none or can't be read. */
    fun photo(plantId: String): Flow<ImageBitmap?> = repository.observePhoto(plantId)
        .map { photo -> photo?.let { decoded(plantId, it) } }
        .catch { emit(null) }

    private suspend fun decoded(plantId: String, photo: PlantPhoto): ImageBitmap? {
        val hit = recent.remove(plantId)?.takeIf { it.photo == photo }
        val entry = hit ?: decode(photo)?.let { Decoded(photo, it) }
        if (entry != null) keep(plantId, entry)
        return entry?.image
    }

    private fun keep(plantId: String, entry: Decoded) {
        recent[plantId] = entry
        if (recent.size > CACHE_SIZE) recent.remove(recent.keys.first())
    }

    private suspend fun decode(photo: PlantPhoto): ImageBitmap? = withContext(Dispatchers.Default) {
        runCatching { photo.jpeg.decodeToImageBitmap() }.getOrNull()
    }

    private companion object {
        /** About 400 KB each decoded (320 px a side), so around 20 MB at most. */
        const val CACHE_SIZE = 50
    }
}

/**
 * Where plant tiles get their photos. The app root ([com.bageecha.BageechaApp]) sets it; it is null
 * by default, so previews and screenshot tests draw the plant drawings.
 */
val LocalPlantPhotos = staticCompositionLocalOf<PlantPhotos?> { null }

/** The plant's photo ready to draw, or null when it has none (or there is no [LocalPlantPhotos]). */
@Composable
fun rememberPlantPhoto(plantId: String?): ImageBitmap? {
    val photos = LocalPlantPhotos.current
    if (photos == null || plantId == null) return null
    return key(photos, plantId) {
        val photo = remember { photos.photo(plantId) }
        photo.collectAsStateWithLifecycle(initialValue = remember { photos.cached(plantId) }).value
    }
}

/** A JPEG decoded for drawing, once per photo; null when there is none or it can't be read. */
@Composable
fun rememberJpegBitmap(jpeg: ByteArray?): ImageBitmap? = remember(jpeg) {
    jpeg?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
}

/** [photo] decoded for drawing, once per photo; null when there is none or it can't be read. */
@Composable
fun rememberPhotoBitmap(photo: PlantPhoto?): ImageBitmap? = remember(photo) {
    photo?.let { runCatching { it.jpeg.decodeToImageBitmap() }.getOrNull() }
}
