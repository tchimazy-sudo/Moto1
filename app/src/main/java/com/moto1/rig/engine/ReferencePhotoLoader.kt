package com.moto1.rig.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

object ReferencePhotoLoader {

  private const val MAX_DIMENSION = 1280

  fun loadAndCacheReferencePhoto(context: Context, uri: Uri): Pair<String, ImageBitmap>? {
    return try {
      // 1. Read bounds first
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

      var sampleSize = 1
      val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
      while (maxSide / sampleSize > MAX_DIMENSION) {
        sampleSize *= 2
      }

      // 2. Decode downsampled bitmap
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val rawBitmap =
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

      // 3. Apply EXIF rotation if present
      val rotationDeg =
        try {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
              ExifInterface.ORIENTATION_ROTATE_90 -> 90f
              ExifInterface.ORIENTATION_ROTATE_180 -> 180f
              ExifInterface.ORIENTATION_ROTATE_270 -> 270f
              else -> 0f
            }
          } ?: 0f
        } catch (_: Exception) {
          0f
        }

      val finalBitmap =
        if (rotationDeg != 0f) {
          val matrix = Matrix().apply { postRotate(rotationDeg) }
          Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
            if (it != rawBitmap) rawBitmap.recycle()
          }
        } else {
          rawBitmap
        }

      // 4. Persist copy locally inside app filesDir/refs
      val refsDir = File(context.filesDir, "refs").apply { mkdirs() }
      val outFile = File(refsDir, "ref_${UUID.randomUUID().toString().take(8)}.png")
      FileOutputStream(outFile).use { fos ->
        finalBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
      }

      outFile.absolutePath to finalBitmap.asImageBitmap()
    } catch (_: Exception) {
      null
    }
  }

  fun loadCachedImageBitmap(path: String): ImageBitmap? {
    return try {
      val file = File(path)
      if (!file.exists()) return null
      BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Exception) {
      null
    }
  }
}
