package org.thoughtcrime.securesms.stickers.creator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import com.airbnb.lottie.AsyncUpdates
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.airbnb.lottie.RenderMode
import com.bumptech.glide.gifdecoder.GifDecoder
import com.bumptech.glide.gifdecoder.GifHeader
import com.bumptech.glide.gifdecoder.GifHeaderParser
import com.bumptech.glide.gifdecoder.StandardGifDecoder
import dev.mediacache.alphavideo.WebMAlphaPlayerNative
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Factories and decoders for animated sticker formats that aren't native Signal APNGs.
 */
object StickerAnimatedSources {

  private const val MAX_SOURCE_BYTES = 25 * 1024 * 1024
  private const val MAX_TGS_DECOMPRESSED_BYTES = 6 * 1024 * 1024
  private const val MAX_DECODE_DIMENSION = 4096

  fun isGif(bytes: ByteArray): Boolean {
    return bytes.size >= 6 &&
      bytes[0] == 'G'.code.toByte() &&
      bytes[1] == 'I'.code.toByte() &&
      bytes[2] == 'F'.code.toByte() &&
      bytes[3] == '8'.code.toByte() &&
      (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
      bytes[5] == 'a'.code.toByte()
  }

  fun isWebm(bytes: ByteArray): Boolean {
    return bytes.size >= 4 &&
      bytes[0] == 0x1A.toByte() &&
      bytes[1] == 0x45.toByte() &&
      bytes[2] == 0xDF.toByte() &&
      bytes[3] == 0xA3.toByte()
  }

  fun isMp4(bytes: ByteArray): Boolean {
    return bytes.size >= 12 &&
      bytes[4] == 'f'.code.toByte() &&
      bytes[5] == 't'.code.toByte() &&
      bytes[6] == 'y'.code.toByte() &&
      bytes[7] == 'p'.code.toByte()
  }

  fun isGzip(bytes: ByteArray): Boolean {
    return bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()
  }

  fun isLottieJson(bytes: ByteArray): Boolean {
    val start = skipWhitespace(bytes)
    if (start >= bytes.size || bytes[start] != '{'.code.toByte()) {
      return false
    }
    val sampleLength = min(bytes.size - start, 64 * 1024)
    val sample = String(bytes, start, sampleLength, Charsets.UTF_8)
    return sample.contains("\"layers\"") && (sample.contains("\"fr\"") || sample.contains("\"ip\""))
  }

  fun gifFrameCount(bytes: ByteArray): Int {
    return try {
      GifHeaderParser().setData(bytes).parseHeader().numFrames
    } catch (e: Exception) {
      0
    }
  }

  fun openGif(bytes: ByteArray): AnimatedStickerSource {
    return GifAnimatedSource(bytes)
  }

  fun openTgs(bytes: ByteArray): AnimatedStickerSource {
    val json = readLottieJson(bytes)
    return TgsAnimatedSource(json)
  }

  fun openWebm(context: Context, bytes: ByteArray): AnimatedStickerSource {
    try {
      return WebmAlphaSource(bytes)
    } catch (e: StickerProcessingException) {
      if (e is StickerProcessingException.TooLarge) {
        throw e
      }
      // Unsupported/corrupt input for the alpha decoder can still be tried with the platform
      // decoder below.
    } catch (e: LinkageError) {
      // Native alpha decoder is not available for this ABI (for example x86).
    } catch (e: Exception) {
      // Fall back to the platform decoder; this preserves the animation, though a transparent
      // WebM may lose its alpha channel if the native decoder couldn't handle it.
    }
    return openVideoBytes(context, bytes, extension = ".webm")
  }

  fun openVideoBytes(context: Context, bytes: ByteArray, extension: String = ".mp4"): AnimatedStickerSource {
    val file = try {
      File.createTempFile("sticker_video_", extension, context.cacheDir)
    } catch (e: IOException) {
      throw StickerProcessingException.Unreadable
    }
    try {
      FileOutputStream(file).use { it.write(bytes) }
    } catch (e: IOException) {
      file.delete()
      throw StickerProcessingException.Unreadable
    }
    return try {
      MediaVideoSource(file)
    } catch (e: StickerProcessingException) {
      file.delete()
      throw e
    } catch (e: Exception) {
      file.delete()
      throw StickerProcessingException.AnimationDecodeFailed
    }
  }

  private fun readLottieJson(bytes: ByteArray): String {
    val raw = if (isGzip(bytes)) {
      val output = ByteArrayOutputStream()
      try {
        GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
          val buffer = ByteArray(16 * 1024)
          var total = 0
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > MAX_TGS_DECOMPRESSED_BYTES) {
              throw StickerProcessingException.TooLarge
            }
            output.write(buffer, 0, read)
          }
        }
      } catch (e: StickerProcessingException) {
        throw e
      } catch (e: IOException) {
        throw StickerProcessingException.Unreadable
      }
      output.toByteArray()
    } else {
      bytes
    }

    if (raw.size > MAX_TGS_DECOMPRESSED_BYTES) {
      throw StickerProcessingException.TooLarge
    }
    val text = String(raw, Charsets.UTF_8).removePrefix("\uFEFF")
    if (!text.trimStart().startsWith("{")) {
      throw StickerProcessingException.Unreadable
    }
    return text
  }

  private fun skipWhitespace(bytes: ByteArray): Int {
    var i = 0
    while (i < bytes.size) {
      val c = bytes[i].toInt() and 0xFF
      if (c == 0x20 || c == 0x09 || c == 0x0A || c == 0x0D) i++ else break
    }
    return i
  }

  private fun drawFit(canvas: Canvas, bitmap: Bitmap, size: Int, paint: Paint) {
    val scale = size.toFloat() / max(bitmap.width, bitmap.height)
    val width = bitmap.width * scale
    val height = bitmap.height * scale
    val left = (size - width) / 2f
    val top = (size - height) / 2f
    canvas.drawBitmap(bitmap, null, RectF(left, top, left + width, top + height), paint)
  }

  private object GifBitmapProvider : GifDecoder.BitmapProvider {
    override fun obtain(width: Int, height: Int, config: Bitmap.Config): Bitmap {
      return Bitmap.createBitmap(width, height, config)
    }

    override fun release(bitmap: Bitmap) {
      if (!bitmap.isRecycled) {
        bitmap.recycle()
      }
    }

    override fun obtainByteArray(size: Int): ByteArray = ByteArray(size)

    override fun release(bytes: ByteArray) = Unit

    override fun obtainIntArray(size: Int): IntArray = IntArray(size)

    override fun release(ints: IntArray) = Unit
  }

  private class GifAnimatedSource(private val bytes: ByteArray) : AnimatedStickerSource {
    private val header: GifHeader
    private val delays: IntArray
    private var decoder: StandardGifDecoder
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override val width: Int
    override val height: Int
    override val durationMs: Long
    override val maxFps: Int
    override val preferPalette: Boolean = true

    private var currentFrame: Bitmap? = null
    private var decodedCount = 0
    private var frameEndMs = 0L

    init {
      if (bytes.size > MAX_SOURCE_BYTES) {
        throw StickerProcessingException.TooLarge
      }

      header = try {
        GifHeaderParser().setData(bytes).parseHeader()
      } catch (e: Exception) {
        throw StickerProcessingException.Unreadable
      }

      width = header.width
      height = header.height
      if (header.status != GifDecoder.STATUS_OK || header.numFrames <= 0 || width <= 0 || height <= 0) {
        throw StickerProcessingException.Unreadable
      }
      if (width > MAX_DECODE_DIMENSION || height > MAX_DECODE_DIMENSION) {
        throw StickerProcessingException.TooLarge
      }

      decoder = StandardGifDecoder(GifBitmapProvider, header, ByteBuffer.wrap(bytes), 1).also {
        it.setDefaultBitmapConfig(Bitmap.Config.ARGB_8888)
      }

      delays = IntArray(header.numFrames) { index ->
        val delay = decoder.getDelay(index)
        if (delay <= 0) 100 else delay.coerceAtLeast(10)
      }
      durationMs = delays.sum().toLong().coerceAtLeast(1L)
      maxFps = (header.numFrames * 1000.0 / durationMs).roundToInt().coerceIn(1, 30)
    }

    override fun reset() {
      currentFrame?.let { if (!it.isRecycled) it.recycle() }
      currentFrame = null
      try {
        decoder.clear()
      } catch (_: Exception) {
      }
      decoder = StandardGifDecoder(GifBitmapProvider, header, ByteBuffer.wrap(bytes), 1).also {
        it.setDefaultBitmapConfig(Bitmap.Config.ARGB_8888)
      }
      decodedCount = 0
      frameEndMs = 0L
    }

    private fun decodeNext() {
      val previous = currentFrame
      decoder.advance()
      val next = decoder.getNextFrame()
      if (previous != null && previous !== next && !previous.isRecycled) {
        previous.recycle()
      }
      if (next == null) {
        throw StickerProcessingException.AnimationDecodeFailed
      }
      currentFrame = next
      decodedCount++
    }

    override fun renderAt(timeMs: Long, size: Int, canvas: Canvas) {
      val target = timeMs.coerceIn(0L, (durationMs - 1).coerceAtLeast(0L))

      if (decodedCount == 0) {
        decodeNext()
        frameEndMs = delays[0].toLong()
      }

      while (target >= frameEndMs && decodedCount < header.numFrames) {
        val start = frameEndMs
        decodeNext()
        frameEndMs = start + delays[decodedCount - 1]
      }

      val frame = currentFrame ?: throw StickerProcessingException.AnimationDecodeFailed
      drawFit(canvas, frame, size, paint)
    }

    override fun close() {
      currentFrame?.let { if (!it.isRecycled) it.recycle() }
      currentFrame = null
      try {
        decoder.clear()
      } catch (_: Exception) {
      }
    }
  }

  private class TgsAnimatedSource(private val json: String) : AnimatedStickerSource {
    private val composition: LottieComposition
    private val drawable: LottieDrawable
    private val startFrame: Float

    override val width: Int
    override val height: Int
    override val durationMs: Long
    override val maxFps: Int = 30
    override val preferPalette: Boolean = true

    init {
      val result = try {
        LottieCompositionFactory.fromJsonStringSync(json, null)
      } catch (e: Exception) {
        throw StickerProcessingException.Unreadable
      }
      val comp = result.value ?: throw StickerProcessingException.Unreadable
      if (comp.unscaledWidth <= 0 || comp.unscaledHeight <= 0 || comp.frameRate <= 0f || comp.durationFrames <= 0f) {
        throw StickerProcessingException.Unreadable
      }
      if (comp.unscaledWidth > MAX_DECODE_DIMENSION || comp.unscaledHeight > MAX_DECODE_DIMENSION) {
        throw StickerProcessingException.TooLarge
      }

      composition = comp
      width = comp.unscaledWidth
      height = comp.unscaledHeight
      startFrame = comp.startFrame
      durationMs = (comp.durationFrames / comp.frameRate * 1000f).roundToLong().coerceAtLeast(1L)

      drawable = LottieDrawable().apply {
        renderMode = RenderMode.SOFTWARE
        asyncUpdates = AsyncUpdates.DISABLED
        setSystemAnimationsAreEnabled(true)
        setClipToCompositionBounds(true)
        setBounds(0, 0, this@TgsAnimatedSource.width, this@TgsAnimatedSource.height)
        setComposition(comp)
      }
    }

    override fun reset() = Unit

    override fun renderAt(timeMs: Long, size: Int, canvas: Canvas) {
      val clampedTime = timeMs.coerceIn(0L, (durationMs - 1).coerceAtLeast(0L))
      val frame = startFrame + (clampedTime / 1000f) * composition.frameRate
      val progress = ((frame - startFrame) / composition.durationFrames).coerceIn(0f, 1f)

      drawable.setProgress(progress)

      val scale = size.toFloat() / max(width, height)
      val left = (size - width * scale) / 2f
      val top = (size - height * scale) / 2f
      canvas.save()
      canvas.translate(left, top)
      canvas.scale(scale, scale)
      drawable.draw(canvas)
      canvas.restore()
    }
  }

  /**
   * Decodes transparent WebM (VP8/VP9/AV1 with alpha) using the alpha-video native core.
   * It preloads all frames into its native cache, which is ideal for short stickers.
   */
  private data class WebmMetadata(
    val width: Int,
    val height: Int,
    val totalFrames: Int,
    val durationMs: Long,
    val maxFps: Int,
    val matrix: FloatArray?
  )

  private class WebmAlphaSource(private val data: ByteArray) : AnimatedStickerSource {
    private var playerId: Long = 0L
    private var sourceBitmap: Bitmap? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override val width: Int
    override val height: Int
    override val durationMs: Long
    override val maxFps: Int
    override val preferPalette: Boolean = false

    private val totalFrames: Int
    private var yBytes = ByteArray(0)
    private var uBytes = ByteArray(0)
    private var vBytes = ByteArray(0)
    private var aBytes = ByteArray(0)
    private var pixels = IntArray(0)
    private var yR = FloatArray(0)
    private var yG = FloatArray(0)
    private var yB = FloatArray(0)
    private var uR = FloatArray(0)
    private var uG = FloatArray(0)
    private var uB = FloatArray(0)
    private var vR = FloatArray(0)
    private var vG = FloatArray(0)
    private var vB = FloatArray(0)

    init {
      if (data.size > MAX_SOURCE_BYTES) {
        throw StickerProcessingException.TooLarge
      }

      val metadata = try {
        loadMetadata()
      } catch (e: Throwable) {
        close()
        throw e
      }

      width = metadata.width
      height = metadata.height
      totalFrames = metadata.totalFrames
      durationMs = metadata.durationMs
      maxFps = metadata.maxFps

      initColorTables(metadata.matrix)
      allocateFrameBuffers(width, height)
    }

    private fun loadMetadata(): WebmMetadata {
      playerId = WebMAlphaPlayerNative.nativeCreate(
        2,
        64,
        true,
        false,
        1.0,
        "preload",
        8
      )
      if (playerId == 0L) {
        throw IllegalStateException("No native WebM player")
      }

      val loaded = WebMAlphaPlayerNative.nativeLoadFromBytes(playerId, data)
      if (!loaded) {
        throw IllegalStateException("Unable to decode WebM")
      }

      val loadedWidth = WebMAlphaPlayerNative.nativeGetWidth(playerId)
      val loadedHeight = WebMAlphaPlayerNative.nativeGetHeight(playerId)
      val loadedFrames = WebMAlphaPlayerNative.nativeGetTotalFrames(playerId)
      if (loadedWidth <= 0 || loadedHeight <= 0 || loadedFrames <= 0) {
        throw IllegalStateException("Invalid WebM metadata")
      }
      if (loadedWidth > MAX_DECODE_DIMENSION || loadedHeight > MAX_DECODE_DIMENSION) {
        throw StickerProcessingException.TooLarge
      }

      val durationSeconds = WebMAlphaPlayerNative.nativeGetDuration(playerId)
      val frameRate = WebMAlphaPlayerNative.nativeGetFrameRate(playerId)
      val duration = if (durationSeconds > 0.0) {
        (durationSeconds * 1000.0).roundToLong().coerceAtLeast(1L)
      } else {
        val fps = if (frameRate > 0.0) frameRate else 30.0
        (loadedFrames * 1000.0 / fps).roundToLong().coerceAtLeast(1L)
      }
      val maxFps = if (frameRate > 0.0) frameRate.roundToInt().coerceIn(1, 30) else 30
      val matrix = WebMAlphaPlayerNative.nativeGetYuvToRgb(playerId)
      return WebmMetadata(loadedWidth, loadedHeight, loadedFrames, duration, maxFps, matrix)
    }

    private fun initColorTables(matrix: FloatArray?) {
      // Column-major mat4: row 0 is R, row 1 is G, row 2 is B.
      val m = matrix ?: floatArrayOf(
        1.164384f, 1.164384f, 1.164384f, 0f,
        0f, -0.391762f, 2.017232f, 0f,
        1.596027f, -0.812968f, 0f, 0f,
        -0.874202f, 0.531668f, -1.085631f, 1f
      )
      if (m.size < 15) {
        throw IllegalArgumentException("Invalid YUV matrix")
      }

      yR = FloatArray(256) { m[0] * it }
      yG = FloatArray(256) { m[1] * it }
      yB = FloatArray(256) { m[2] * it }
      uR = FloatArray(256) { m[4] * it + 255f * m[12] }
      uG = FloatArray(256) { m[5] * it + 255f * m[13] }
      uB = FloatArray(256) { m[6] * it + 255f * m[14] }
      vR = FloatArray(256) { m[8] * it }
      vG = FloatArray(256) { m[9] * it }
      vB = FloatArray(256) { m[10] * it }
    }

    private fun allocateFrameBuffers(w: Int, h: Int) {
      val uvW = (w + 1) / 2
      val uvH = (h + 1) / 2
      yBytes = ByteArray(w * h)
      uBytes = ByteArray(uvW * uvH)
      vBytes = ByteArray(uvW * uvH)
      aBytes = ByteArray(w * h)
      pixels = IntArray(w * h)
      sourceBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    }

    override fun reset() = Unit

    override fun renderAt(timeMs: Long, size: Int, canvas: Canvas) {
      val clamped = timeMs.coerceIn(0L, (durationMs - 1).coerceAtLeast(0L))
      val frameIndex = ((clamped * totalFrames) / durationMs).toInt().coerceIn(0, totalFrames - 1)
      val frame = WebMAlphaPlayerNative.nativeGetFrame(playerId, frameIndex)
        ?: throw StickerProcessingException.AnimationDecodeFailed

      val frameWidth = frame.width
      val frameHeight = frame.height
      if (frameWidth != width || frameHeight != height || sourceBitmap == null) {
        throw StickerProcessingException.AnimationDecodeFailed
      }

      copyPlane(frame.yPlane, yBytes, frame.ySize)
      copyPlane(frame.uPlane, uBytes, frame.uvSize)
      copyPlane(frame.vPlane, vBytes, frame.uvSize)
      copyPlane(frame.aPlane, aBytes, frame.aSize)

      val uvWidth = (frameWidth + 1) / 2
      var outIndex = 0
      var yRow = 0
      while (yRow < frameHeight) {
        val uvRowBase = (yRow / 2) * uvWidth
        var x = 0
        while (x < frameWidth) {
          val yy = yBytes[outIndex].toInt() and 0xFF
          val uvIndex = uvRowBase + (x / 2)
          val uu = uBytes[uvIndex].toInt() and 0xFF
          val vv = vBytes[uvIndex].toInt() and 0xFF

          val r = (yR[yy] + uR[uu] + vR[vv]).toInt().coerceIn(0, 255)
          val g = (yG[yy] + uG[uu] + vG[vv]).toInt().coerceIn(0, 255)
          val b = (yB[yy] + uB[uu] + vB[vv]).toInt().coerceIn(0, 255)
          val a = aBytes[outIndex].toInt() and 0xFF
          pixels[outIndex] = (a shl 24) or (r shl 16) or (g shl 8) or b

          outIndex++
          x++
        }
        yRow++
      }

      val bitmap = sourceBitmap!!
      bitmap.setPixels(pixels, 0, frameWidth, 0, 0, frameWidth, frameHeight)
      drawFit(canvas, bitmap, size, paint)
    }

    private fun copyPlane(buffer: ByteBuffer, target: ByteArray, size: Int) {
      val duplicate = buffer.duplicate()
      duplicate.position(0)
      if (duplicate.remaining() < size) {
        throw StickerProcessingException.AnimationDecodeFailed
      }
      duplicate.get(target, 0, size)
    }

    override fun close() {
      if (playerId != 0L) {
        try {
          WebMAlphaPlayerNative.nativeDestroy(playerId)
        } catch (_: Throwable) {
        }
        playerId = 0L
      }
      sourceBitmap?.let { if (!it.isRecycled) it.recycle() }
      sourceBitmap = null
    }
  }

  /**
   * Platform video fallback (and MP4 decoder). MediaMetadataRetriever returns frames in the
   * stored orientation; we apply rotation metadata ourselves for display.
   */
  private data class VideoMetadata(
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val rotation: Int
  )

  private class MediaVideoSource(private val file: File) : AnimatedStickerSource {
    private val retriever = MediaMetadataRetriever()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rotation: Int

    override val width: Int
    override val height: Int
    override val durationMs: Long
    override val maxFps: Int = 30
    override val preferPalette: Boolean = false

    init {
      val metadata = try {
        retriever.setDataSource(file.absolutePath)
        val rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val parsedRotation = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0).let {
          ((it % 360) + 360) % 360
        }
        if (rawWidth <= 0 || rawHeight <= 0 || duration <= 0L) {
          throw StickerProcessingException.Unreadable
        }
        if (rawWidth > MAX_DECODE_DIMENSION || rawHeight > MAX_DECODE_DIMENSION) {
          throw StickerProcessingException.TooLarge
        }
        val orientedWidth = if (parsedRotation == 90 || parsedRotation == 270) rawHeight else rawWidth
        val orientedHeight = if (parsedRotation == 90 || parsedRotation == 270) rawWidth else rawHeight
        VideoMetadata(orientedWidth, orientedHeight, duration, parsedRotation)
      } catch (e: StickerProcessingException) {
        retriever.release()
        throw e
      } catch (e: Exception) {
        retriever.release()
        throw StickerProcessingException.AnimationDecodeFailed
      }

      rotation = metadata.rotation
      width = metadata.width
      height = metadata.height
      durationMs = metadata.durationMs
    }

    override fun reset() = Unit

    override fun renderAt(timeMs: Long, size: Int, canvas: Canvas) {
      val clamped = timeMs.coerceIn(0L, (durationMs - 1).coerceAtLeast(0L))
      val frame = try {
        retriever.getFrameAtTime(clamped * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
          ?: retriever.getFrameAtTime(clamped * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      } catch (e: Exception) {
        null
      } ?: return

      try {
        val scale = size.toFloat() / max(frame.width, frame.height)
        val frameWidth = frame.width * scale
        val frameHeight = frame.height * scale
        val center = size / 2f

        if (rotation != 0) {
          canvas.save()
          canvas.rotate(rotation.toFloat(), center, center)
        }
        val rect = RectF(
          center - frameWidth / 2f,
          center - frameHeight / 2f,
          center + frameWidth / 2f,
          center + frameHeight / 2f
        )
        canvas.drawBitmap(frame, null, rect, paint)
        if (rotation != 0) {
          canvas.restore()
        }
      } finally {
        if (!frame.isRecycled) {
          frame.recycle()
        }
      }
    }

    override fun close() {
      try {
        retriever.release()
      } catch (_: Exception) {
      }
      file.delete()
    }
  }
}
