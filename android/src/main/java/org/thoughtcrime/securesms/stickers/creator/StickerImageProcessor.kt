package org.thoughtcrime.securesms.stickers.creator

import android.content.Context
import android.graphics.Bitmap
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

  suspend fun process(context: Context, uri: Uri): CreatorSticker = withContext(Dispatchers.IO) {
    val sourceBytes = readSourceBytes(context, uri)

    if (ApngDecoder.isApng(ByteArrayInputStream(sourceBytes))) {
      processAnimatedPng(sourceBytes)
    } else {
      processStaticImage(context, uri)
    }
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

  private fun processStaticImage(context: Context, uri: Uri): CreatorSticker {
    val target = Glide.with(context.applicationContext)
      .asBitmap()
      .load(uri)
      .skipMemoryCache(true)
      .diskCacheStrategy(DiskCacheStrategy.NONE)
      .centerInside()
      .submit(STICKER_SIZE, STICKER_SIZE)

    val source = try {
      target.get()
    } catch (e: ExecutionException) {
      target.cancel(true)
      throw StickerProcessingException.Unreadable
    } catch (e: InterruptedException) {
      target.cancel(true)
      Thread.currentThread().interrupt()
      throw StickerProcessingException.Unreadable
    }

    val outputBitmap = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
    return try {
      val canvas = Canvas(outputBitmap)
      val scale = STICKER_SIZE.toFloat() / max(source.width, source.height)
      val width = source.width * scale
      val height = source.height * scale
      val left = (STICKER_SIZE - width) / 2f
      val top = (STICKER_SIZE - height) / 2f
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(source, null, RectF(left, top, left + width, top + height), paint)

      val output = ByteArrayOutputStream()
      val format = if (Build.VERSION.SDK_INT >= 30) {
        Bitmap.CompressFormat.WEBP_LOSSY
      } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
      }
      if (!outputBitmap.compress(format, 80, output)) {
        throw StickerProcessingException.Unreadable
      }

      val bytes = output.toByteArray()
      if (bytes.size > MAX_STICKER_BYTES) {
        throw StickerProcessingException.TooLarge
      }

      CreatorSticker(
        id = UUID.randomUUID().toString(),
        bytes = bytes,
        contentType = "image/webp"
      )
    } finally {
      outputBitmap.recycle()
      source.recycle()
    }
  }
}
