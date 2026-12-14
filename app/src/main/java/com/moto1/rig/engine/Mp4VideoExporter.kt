package com.moto1.rig.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.moto1.rig.model.ResolvedBone
import com.moto1.rig.model.RigProject
import com.moto1.rig.model.VectorShapeLayer
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import kotlin.math.min
import kotlin.math.roundToInt

data class Mp4ExportResult(
  val cacheFile: File,
  val downloadsDisplayPath: String,
  val mediaStoreUri: Uri?,
)

object Mp4VideoExporter {

  private const val WIDTH = 1280
  private const val HEIGHT = 720
  private const val FPS = 24
  private const val BIT_RATE = 4_000_000
  private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC

  fun exportToMp4(
    context: Context,
    project: RigProject,
    onProgress: (Float) -> Unit,
    isCancelled: () -> Boolean = { false },
  ): Mp4ExportResult {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "toonzity_animation" }
    val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
    val cacheFile = File(exportDir, fileName)

    val durationMs = project.durationMs.coerceAtLeast(100)
    val totalFrames = ((durationMs / 1000.0) * FPS).roundToInt().coerceAtLeast(FPS)

    onProgress(0.02f)

    var usedSurface = false
    try {
      encodeWithSurface(cacheFile, project, totalFrames, durationMs, onProgress, isCancelled)
      usedSurface = true
    } catch (cancelEx: CancelledException) {
      if (cacheFile.exists()) cacheFile.delete()
      throw cancelEx
    } catch (_: Exception) {
      if (cacheFile.exists()) cacheFile.delete()
    }

    if (!usedSurface) {
      encodeWithByteBuffers(cacheFile, project, totalFrames, durationMs, onProgress, isCancelled)
    }

    onProgress(0.96f)
    val persistentDir = File(context.filesDir, "exports").apply { mkdirs() }
    val persistentFile = File(persistentDir, fileName)
    runCatching { cacheFile.copyTo(persistentFile, overwrite = true) }
    val (downloadsPath, mediaUri) = saveToDownloadsMoto1(context, cacheFile, fileName)
    onProgress(1.0f)

    return Mp4ExportResult(
      cacheFile = if (persistentFile.exists()) persistentFile else cacheFile,
      downloadsDisplayPath = downloadsPath,
      mediaStoreUri = mediaUri,
    )
  }

  fun renderThumbnailBitmap(
    project: RigProject,
    targetWidth: Int = 160,
    targetHeight: Int = 120,
  ): Bitmap {
    val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.save()
    canvas.scale(targetWidth / WIDTH.toFloat(), targetHeight / HEIGHT.toFloat())
    drawProjectFrame(canvas, project, 0)
    canvas.restore()
    return bmp
  }

  private class CancelledException : RuntimeException("MP4 export cancelled")

  private fun encodeWithSurface(
    outputFile: File,
    project: RigProject,
    totalFrames: Int,
    durationMs: Int,
    onProgress: (Float) -> Unit,
    isCancelled: () -> Boolean,
  ) {
    val format =
      MediaFormat.createVideoFormat(MIME_TYPE, WIDTH, HEIGHT).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
        setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
        setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
      }

    val codec = MediaCodec.createEncoderByType(MIME_TYPE)
    var inputSurface: android.view.Surface? = null
    var muxer: MediaMuxer? = null
    var muxerStarted = false
    var trackIndex = -1
    var encodedFrames = 0L

    try {
      codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
      inputSurface = codec.createInputSurface()
      codec.start()

      muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
      val bufferInfo = MediaCodec.BufferInfo()

      fun drain(endOfStream: Boolean) {
        if (endOfStream) codec.signalEndOfInputStream()
        while (true) {
          val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
          if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
            if (!endOfStream) break
          } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            if (!muxerStarted) {
              trackIndex = muxer.addTrack(codec.outputFormat)
              muxer.start()
              muxerStarted = true
            }
          } else if (outIdx >= 0) {
            val encodedData = codec.getOutputBuffer(outIdx)
            if (encodedData != null) {
              if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                bufferInfo.size = 0
              }
              if (bufferInfo.size > 0 && muxerStarted) {
                encodedData.position(bufferInfo.offset)
                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                bufferInfo.presentationTimeUs = encodedFrames * 1_000_000L / FPS
                encodedFrames++
                muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
              }
            }
            codec.releaseOutputBuffer(outIdx, false)
            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
          }
        }
      }

      for (frameIdx in 0 until totalFrames) {
        if (isCancelled()) throw CancelledException()
        val timeMs = if (totalFrames <= 1) 0 else (frameIdx * durationMs) / (totalFrames - 1)
        val canvas = inputSurface.lockCanvas(null)
        try {
          drawProjectFrame(canvas, project, timeMs)
        } finally {
          inputSurface.unlockCanvasAndPost(canvas)
        }
        drain(false)
        onProgress(0.05f + 0.88f * ((frameIdx + 1).toFloat() / totalFrames.toFloat()))
      }

      drain(true)
    } finally {
      runCatching { codec.stop() }
      runCatching { codec.release() }
      runCatching { inputSurface?.release() }
      if (muxerStarted) {
        runCatching { muxer?.stop() }
      }
      runCatching { muxer?.release() }
    }
  }

  private fun encodeWithByteBuffers(
    outputFile: File,
    project: RigProject,
    totalFrames: Int,
    durationMs: Int,
    onProgress: (Float) -> Unit,
    isCancelled: () -> Boolean,
  ) {
    val codec = MediaCodec.createEncoderByType(MIME_TYPE)
    val format =
      MediaFormat.createVideoFormat(MIME_TYPE, WIDTH, HEIGHT).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
        setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
      }

    var muxer: MediaMuxer? = null
    var muxerStarted = false
    var trackIndex = -1
    val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val argbPixels = IntArray(WIDTH * HEIGHT)
    val yuvBytes = ByteArray(WIDTH * HEIGHT * 3 / 2)

    try {
      codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
      codec.start()
      muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
      val bufferInfo = MediaCodec.BufferInfo()
      var inputDone = false
      var outputDone = false
      var frameIdx = 0

      while (!outputDone) {
        if (!inputDone) {
          if (isCancelled()) throw CancelledException()
          val inIdx = codec.dequeueInputBuffer(10_000L)
          if (inIdx >= 0) {
            val inputBuf: ByteBuffer? = codec.getInputBuffer(inIdx)
            if (frameIdx >= totalFrames) {
              codec.queueInputBuffer(
                inIdx,
                0,
                0,
                frameIdx.toLong() * 1_000_000L / FPS,
                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
              )
              inputDone = true
            } else if (inputBuf != null) {
              val timeMs = if (totalFrames <= 1) 0 else (frameIdx * durationMs) / (totalFrames - 1)
              drawProjectFrame(canvas, project, timeMs)
              bitmap.getPixels(argbPixels, 0, WIDTH, 0, 0, WIDTH, HEIGHT)
              encodeArgbToNv12(argbPixels, yuvBytes, WIDTH, HEIGHT)
              inputBuf.clear()
              inputBuf.put(yuvBytes, 0, min(yuvBytes.size, inputBuf.remaining()))
              val ptsUs = frameIdx.toLong() * 1_000_000L / FPS
              codec.queueInputBuffer(inIdx, 0, yuvBytes.size, ptsUs, 0)
              frameIdx++
              onProgress(0.05f + 0.88f * (frameIdx.toFloat() / totalFrames.toFloat()))
            }
          }
        }

        val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
        if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
          if (!muxerStarted) {
            trackIndex = muxer.addTrack(codec.outputFormat)
            muxer.start()
            muxerStarted = true
          }
        } else if (outIdx >= 0) {
          val encodedData = codec.getOutputBuffer(outIdx)
          if (encodedData != null) {
            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
              bufferInfo.size = 0
            }
            if (bufferInfo.size > 0 && muxerStarted) {
              encodedData.position(bufferInfo.offset)
              encodedData.limit(bufferInfo.offset + bufferInfo.size)
              muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
            }
          }
          codec.releaseOutputBuffer(outIdx, false)
          if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
            outputDone = true
          }
        }
      }
    } finally {
      bitmap.recycle()
      runCatching { codec.stop() }
      runCatching { codec.release() }
      if (muxerStarted) {
        runCatching { muxer?.stop() }
      }
      runCatching { muxer?.release() }
    }
  }

  private fun encodeArgbToNv12(argb: IntArray, yuv: ByteArray, width: Int, height: Int) {
    val frameSize = width * height
    var yIndex = 0
    var uvIndex = frameSize
    for (j in 0 until height) {
      for (i in 0 until width) {
        val c = argb[j * width + i]
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
        yuv[yIndex++] = y.coerceIn(0, 255).toByte()
        if (j % 2 == 0 && i % 2 == 0 && uvIndex + 1 < yuv.size) {
          val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
          val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
          yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
          yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
        }
      }
    }
  }

  internal fun drawProjectFrame(
    canvas: Canvas,
    project: RigProject,
    timeMs: Int,
  ) {
    canvas.drawColor(Color.rgb(0x11, 0x11, 0x11))

    val scale = min(WIDTH / project.stageWidth.coerceAtLeast(1f), HEIGHT / project.stageHeight.coerceAtLeast(1f))
    val cx = WIDTH * 0.5f
    val cy = HEIGHT * 0.5f

    val poses = VectorMath.interpolateBonePoses(project.bones, project.keyframes, timeMs)
    val resolved = VectorMath.resolveBones(project.bones, poses)
    val switchStates = VectorMath.resolveSwitchVariantIds(project.switchGroups, project.keyframes, timeMs)

    val fillPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
      }
    val strokePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
      }

    fun drawShape(shape: VectorShapeLayer, effectiveOpacity: Float) {
      if (shape.points.size < 2 || effectiveOpacity <= 0.005f) return
      val pts = VectorMath.evaluatePosedPoints(shape, resolved)
      val path = Path()
      path.moveTo(cx + pts[0].pos.x * scale, cy + pts[0].pos.y * scale)
      val segCount = if (shape.isClosed) pts.size else pts.size - 1
      for (i in 0 until segCount) {
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        val c1 = a.pos + a.handleOut
        val c2 = b.pos + b.handleIn
        path.cubicTo(
          cx + c1.x * scale,
          cy + c1.y * scale,
          cx + c2.x * scale,
          cy + c2.y * scale,
          cx + b.pos.x * scale,
          cy + b.pos.y * scale,
        )
      }
      if (shape.isClosed) path.close()

      shape.fillColorArgb?.let { fillArgb ->
        if (shape.isClosed) {
          val baseAlpha = Color.alpha(fillArgb.toInt())
          val combinedAlpha = (baseAlpha * effectiveOpacity).roundToInt().coerceIn(0, 255)
          if (combinedAlpha > 0) {
            fillPaint.color =
              Color.argb(
                combinedAlpha,
                Color.red(fillArgb.toInt()),
                Color.green(fillArgb.toInt()),
                Color.blue(fillArgb.toInt()),
              )
            canvas.drawPath(path, fillPaint)
          }
        }
      }

      val sColor = shape.strokeColorArgb.toInt()
      val strokeAlpha = (Color.alpha(sColor) * effectiveOpacity).roundToInt().coerceIn(0, 255)
      if (strokeAlpha > 0) {
        strokePaint.color =
          Color.argb(
            strokeAlpha,
            Color.red(sColor),
            Color.green(sColor),
            Color.blue(sColor),
          )
        strokePaint.strokeWidth = (shape.strokeWidth * scale).coerceAtLeast(1.5f)
        canvas.drawPath(path, strokePaint)
      }
    }

    val groupsById = project.layerGroups.associateBy { it.id }
    project.layers.filter { LayerOrderEngine.isLayerEffectivelyVisible(it, groupsById) }.forEach { layer ->
      drawShape(layer, layer.opacity.coerceIn(0f, 1f))
    }

    project.switchGroups.filter { it.isVisible }.forEach { group ->
      val activeVarId = switchStates[group.id] ?: group.activeVariantId
      val variant = group.variants.find { it.id == activeVarId } ?: group.variants.firstOrNull()
      variant?.shapes?.filter { it.isVisible }?.forEach { shape ->
        drawShape(shape, (group.opacity * shape.opacity).coerceIn(0f, 1f))
      }
    }
  }

  fun saveToDownloadsMoto1(
    context: Context,
    sourceFile: File,
    fileName: String,
  ): Pair<String, Uri?> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values =
        ContentValues().apply {
          put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
          put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
          put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Toonzity")
          put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
      val resolver = context.contentResolver
      val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
      if (uri != null) {
        try {
          resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(sourceFile).use { input ->
              input.copyTo(out)
            }
          }
          values.clear()
          values.put(MediaStore.MediaColumns.IS_PENDING, 0)
          resolver.update(uri, values, null, null)
          return "Downloads/Toonzity/$fileName" to uri
        } catch (_: Exception) {
          runCatching { resolver.delete(uri, null, null) }
        }
      }
    }

    val fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Toonzity").apply { mkdirs() }
    val dest = File(fallbackDir, fileName)
    sourceFile.copyTo(dest, overwrite = true)
    return "Downloads/Toonzity/$fileName" to null
  }
}
