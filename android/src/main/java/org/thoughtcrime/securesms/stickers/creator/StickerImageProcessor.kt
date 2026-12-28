package org.thoughtcrime.securesms.stickers.creator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.signal.apng.ApngDecoder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ExecutionException
import kotlin.math.max

object StickerImageProcessor {

  const val STICKER_SIZE = 512
  const val MIN_ANIMATED_SIZE = 10
  const val MAX_STICKER_BYTES = 300 * 1024
  private const val MAX_SOURCE_BYTES = 25 * 1024 * 1024
  private val WEBP_QUALITIES = intArrayOf(90, 80, 70, 60, 50)

  suspend fun process(context: Context, uri: Uri, preferFps: Boolean = false): CreatorSticker = withContext(Dispatchers.IO) {
    val sourceBytes = readSourceBytes(context, uri)
    processBytesInternal(context, sourceBytes, uri, preferFps)
  }

  suspend fun processBytes(context: Context, bytes: ByteArray, preferFps: Boolean = false): CreatorSticker = withContext(Dispatchers.IO) {
    if (bytes.size > MAX_SOURCE_BYTES) {
      throw StickerProcessingException.TooLarge
    }
    processBytesInternal(context, bytes, null, preferFps)
  }

  private fun processBytesInternal(context: Context, bytes: ByteArray, uri: Uri?, preferFps: Boolean): CreatorSticker {
    if (ApngDecoder.isApng(ByteArrayInputStream(bytes))) {
      return processAnimatedPng(bytes)
    }

    if (StickerAnimatedSources.isGif(bytes)) {
      if (StickerAnimatedSources.gifFrameCount(bytes) <= 1) {
        return processStaticImage(context, bytes, uri)
      }
      StickerAnimatedSources.openGif(bytes).use { source ->
        return processAnimatedSource(source, preferFps)
      }
    }

    if (StickerAnimatedSources.isWebm(bytes)) {
      StickerAnimatedSources.openWebm(context, bytes).use { source ->
        return processAnimatedSource(source, preferFps)
      }
    }

    if (StickerAnimatedSources.isMp4(bytes)) {
      StickerAnimatedSources.openVideoBytes(context, bytes, ".mp4").use { source ->
        return processAnimatedSource(source, preferFps)
      }
    }

    if (StickerAnimatedSources.isGzip(bytes) || StickerAnimatedSources.isLottieJson(bytes)) {
      StickerAnimatedSources.openTgs(bytes).use { source ->
        return processAnimatedSource(source, preferFps)
      }
    }

    return processStaticImage(context, bytes, uri)
  }

  private fun readSourceBytes(context: Context, uri: Uri): ByteArray {
    val output = ByteArrayOutputStream()
    val input = try {
      context.contentResolver.openInputStream(uri)
    } catch (e: IOException) {
      null
    } ?: throw StickerProcessingException.Unreadable

    input.use { stream ->
      val buffer = ByteArray(32 * 1024)
      var total = 0
      while (true) {
        val read = try {
          stream.read(buffer)
        } catch (e: IOException) {
          throw StickerProcessingException.Unreadable
        }
        if (read == -1) {
          break
        }
        total += read
        if (total > MAX_SOURCE_BYTES) {
          throw StickerProcessingException.TooLarge
        }
        output.write(buffer, 0, read)
      }
    }

    return output.toByteArray()
  }

  private fun processAnimatedPng(bytes: ByteArray): CreatorSticker {
    val metadata = try {
      ApngDecoder.create(bytes.size.toLong()) { ByteArrayInputStream(bytes) }.use { decoder ->
        decoder.metadata
      }
    } catch (e: IOException) {
      throw StickerProcessingException.Unreadable
    }

    if (metadata.width != metadata.height) {
      throw StickerProcessingException.AnimatedNotSquare
    }
    if (metadata.width !in MIN_ANIMATED_SIZE..STICKER_SIZE) {
      throw StickerProcessingException.AnimatedDimensions
    }
    if (metadata.numPlays != Int.MAX_VALUE) {
      throw StickerProcessingException.AnimatedMustLoop
    }
    if (bytes.size > MAX_STICKER_BYTES) {
      throw StickerProcessingException.TooLarge
    }

    return CreatorSticker(
      id = UUID.randomUUID().toString(),
      bytes = bytes,
      contentType = "image/png"
    )
  }

  private fun processAnimatedSource(source: AnimatedStickerSource, preferFps: Boolean): CreatorSticker {
    return try {
      val bytes = StickerAnimationEncoder.encode(source, preferFps = preferFps)
      CreatorSticker(
        id = UUID.randomUUID().toString(),
        bytes = bytes,
        contentType = "image/png"
      )
    } catch (e: StickerProcessingException) {
      throw e
    } catch (e: Exception) {
      throw StickerProcessingException.AnimationDecodeFailed
    }
  }

  private fun processStaticImage(context: Context, bytes: ByteArray, uri: Uri?): CreatorSticker {
    passThroughWebp(bytes)?.let { return it }

    val source = if (uri != null) {
      decodeUriWithGlide(context, uri)
    } else {
      decodeBytes(context, bytes)
    }

    return encodeStaticSticker(source)
  }

  private fun decodeUriWithGlide(context: Context, uri: Uri): Bitmap {
    val target = Glide.with(context.applicationContext)
      .asBitmap()
      .load(uri)
      .skipMemoryCache(true)
      .diskCacheStrategy(DiskCacheStrategy.NONE)
      .centerInside()
      .submit(STICKER_SIZE, STICKER_SIZE)

    return try {
      target.get()
    } catch (e: ExecutionException) {
      target.cancel(true)
      throw StickerProcessingException.Unreadable
    } catch (e: InterruptedException) {
      target.cancel(true)
      Thread.currentThread().interrupt()
      throw StickerProcessingException.Unreadable
    }
  }

  private fun decodeBytes(context: Context, bytes: ByteArray): Bitmap {
    val options = BitmapFactory.Options().apply {
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return try {
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } catch (e: Exception) {
      null
    } ?: throw StickerProcessingException.Unreadable
  }

  private fun encodeStaticSticker(source: Bitmap): CreatorSticker {
    val outputBitmap = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
    try {
      val canvas = Canvas(outputBitmap)
      val scale = STICKER_SIZE.toFloat() / max(source.width, source.height)
      val width = source.width * scale
      val height = source.height * scale
      val left = (STICKER_SIZE - width) / 2f
      val top = (STICKER_SIZE - height) / 2f
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(source, null, RectF(left, top, left + width, top + height), paint)

      val format = if (Build.VERSION.SDK_INT >= 30) {
        Bitmap.CompressFormat.WEBP_LOSSY
      } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
      }

      var best: ByteArray? = null
      for (quality in WEBP_QUALITIES) {
        val output = ByteArrayOutputStream()
        if (!outputBitmap.compress(format, quality, output)) {
          throw StickerProcessingException.Unreadable
        }
        val bytes = output.toByteArray()
        if (bytes.size <= MAX_STICKER_BYTES) {
          best = bytes
          break
        }
      }

      val bytes = best ?: throw StickerProcessingException.TooLarge
      return CreatorSticker(
        id = UUID.randomUUID().toString(),
        bytes = bytes,
        contentType = "image/webp"
      )
    } finally {
      outputBitmap.recycle()
      source.recycle()
    }
  }

  private fun passThroughWebp(bytes: ByteArray): CreatorSticker? {
    if (bytes.size < 16 || bytes.size > MAX_STICKER_BYTES) {
      return null
    }
    if (!(bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte())
    ) {
      return null
    }

    // Don't pass through animated WebP; Signal stickers use WebP only for static images.
    if (bytes.size >= 21 &&
      bytes[12] == 'V'.code.toByte() && bytes[13] == 'P'.code.toByte() &&
      bytes[14] == '8'.code.toByte() && bytes[15] == 'X'.code.toByte() &&
      (bytes[20].toInt() and 0x02) != 0
    ) {
      return null
    }

    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    if (options.outWidth != STICKER_SIZE || options.outHeight != STICKER_SIZE) {
      return null
    }

    return CreatorSticker(
      id = UUID.randomUUID().toString(),
      bytes = bytes,
      contentType = "image/webp"
    )
  }
}
