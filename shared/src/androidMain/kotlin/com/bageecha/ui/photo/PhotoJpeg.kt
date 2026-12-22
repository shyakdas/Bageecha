package com.bageecha.ui.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.graphics.decodeBitmap
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream

/** Turns a camera shot or a gallery photo into the small upright JPEG the AI gets (see [PhotoSize]). */
internal object PhotoJpeg {
    private const val FULL_TURN = 360

    /** A JPEG straight from the camera, turned upright by [rotationDegrees]. */
    fun fromCamera(jpeg: ByteArray, rotationDegrees: Int): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = PhotoSize.sampleSize(bounds.outWidth, bounds.outHeight)
        }
        val bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options) ?: return null
        return encode(bitmap, rotationDegrees)
    }

    /** A photo picked from the gallery. Android 9 and later also stand it upright from its EXIF data. */
    fun fromUri(context: Context, uri: Uri): ByteArray? {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeUpright(context, uri)
        } else {
            decodeSampled(context, uri)
        }
        return bitmap?.let { encode(it, 0) }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeUpright(context: Context, uri: Uri): Bitmap =
        ImageDecoder.createSource(context.contentResolver, uri).decodeBitmap { info, _ ->
            setTargetSampleSize(PhotoSize.sampleSize(info.size.width, info.size.height))
            allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }

    private fun decodeSampled(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = PhotoSize.sampleSize(bounds.outWidth, bounds.outHeight)
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun encode(decoded: Bitmap, rotationDegrees: Int): ByteArray {
        val size = PhotoSize.fit(decoded.width, decoded.height)
        val scaled = if (size.width == decoded.width && size.height == decoded.height) {
            decoded
        } else {
            decoded.scale(size.width, size.height).also { if (it !== decoded) decoded.recycle() }
        }
        val upright = if (rotationDegrees % FULL_TURN == 0) scaled else rotate(scaled, rotationDegrees)
        return ByteArrayOutputStream().use { out ->
            upright.compress(Bitmap.CompressFormat.JPEG, PhotoSize.JPEG_QUALITY, out)
            upright.recycle()
            out.toByteArray()
        }
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val turned = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (turned !== bitmap) bitmap.recycle()
        return turned
    }
}
