package org.thoughtcrime.securesms.stickers.creator

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * A decoded animated sticker source. Implementations render a frame at a given time into a
 * square, transparent canvas. Rendering is deterministic, so the encoder can make multiple
 * passes while searching for the highest quality encoding that fits Signal's 300 KB limit.
 */
interface AnimatedStickerSource : AutoCloseable {
  val width: Int
  val height: Int
  val durationMs: Long

  /** Highest useful frame rate for this source. */
  val maxFps: Int

  /** Flat/vector animations look great with a shared palette, so try that sooner. */
  val preferPalette: Boolean

  fun renderAt(timeMs: Long, size: Int, canvas: Canvas)

  fun reset()

  override fun close() {}
}

internal class SizeLimitExceeded : Exception()

/**
 * Encodes an [AnimatedStickerSource] as an animated PNG that fits within Signal's sticker limits.
 *
 * Strategy:
 *  1. Keep the full 512 px canvas and as much frame rate as possible.
 *  2. Prefer full 32-bit RGBA when it fits (best color quality).
 *  3. Otherwise use a shared 256-color palette with alpha (median cut), which keeps vector/flat
 *     art essentially lossless and compresses video stickers enough to fit.
 *  4. Only as a last resort, lower the canvas size and frame rate.
 *
 * All frames are full-canvas frames with source blending and no disposal, so decoding is simple
 * and reliable across Android versions.
 */
object StickerAnimationEncoder {

  const val MAX_ANIMATION_DURATION_MS = 10_000L

  private data class Attempt(
    val size: Int,
    val fps: Int,
    val palette: Boolean,
    val colors: Int = 256
  )

  private class FrameData(
    val compressed: ByteArray,
    var repeatCount: Int
  )

  fun encode(
    source: AnimatedStickerSource,
    maxBytes: Int = StickerImageProcessor.MAX_STICKER_BYTES,
    preferFps: Boolean = false
  ): ByteArray {
    require(source.width > 0 && source.height > 0) { "Invalid animation dimensions" }
    require(source.durationMs > 0) { "Invalid animation duration" }

    val attempts = buildAttempts(source, preferFps)
    val palettes = HashMap<Int, QuantizedPalette>()
    val seen = HashSet<String>()

    for (attempt in attempts) {
      val fps = min(attempt.fps, source.maxFps.coerceAtLeast(1)).coerceAtLeast(1)
      val key = "${attempt.size}:$fps:${attempt.palette}:${attempt.colors}"
      if (!seen.add(key)) {
        continue
      }

      source.reset()
      val palette = if (attempt.palette) {
        palettes.getOrPut(attempt.colors) {
          PaletteQuantizer.build(source, 512, attempt.colors)
        }
      } else {
        null
      }

      // Palette construction advances stateful sources (GIF), so rewind before encoding.
      source.reset()

      try {
        val bytes = encodeAttempt(source, attempt.size, fps, palette, maxBytes)
        if (bytes.size <= maxBytes) {
          return bytes
        }
      } catch (e: SizeLimitExceeded) {
        // Try the next quality step.
      }
    }

    throw StickerProcessingException.AnimationEncodingFailed
  }

  private fun buildAttempts(source: AnimatedStickerSource, preferFps: Boolean): List<Attempt> {
    val attempts = mutableListOf<Attempt>()

    if (!source.preferPalette || source.durationMs <= 3500L) {
      attempts += Attempt(512, 30, palette = false)
    }

    if (preferFps) {
      listOf(30, 24, 20, 15, 12, 10).forEach { fps ->
        listOf(512, 448, 384, 320, 256).forEach { size ->
          attempts += Attempt(size, fps, palette = true)
        }
      }
      listOf(192, 128, 96).forEach { size ->
        listOf(24, 15, 10, 8).forEach { fps ->
          attempts += Attempt(size, fps, palette = true)
        }
      }
      return attempts
    }

    if (source.preferPalette) {
      addPaletteAttempts(attempts, 512, listOf(30, 24, 20, 15, 12, 10))
    } else {
      attempts += Attempt(512, 20, palette = false)
      attempts += Attempt(512, 15, palette = false)
      addPaletteAttempts(attempts, 512, listOf(30, 24, 20, 15, 12, 10))
    }

    addPaletteAttempts(attempts, 448, listOf(30, 20, 15, 12, 10))
    addPaletteAttempts(attempts, 384, listOf(30, 20, 15, 12, 10))
    addPaletteAttempts(attempts, 320, listOf(30, 20, 15, 12, 10))
    addPaletteAttempts(attempts, 256, listOf(30, 20, 15, 12, 10))
    addPaletteAttempts(attempts, 192, listOf(24, 15, 10))
    addPaletteAttempts(attempts, 128, listOf(20, 12, 8))
    addPaletteAttempts(attempts, 96, listOf(12, 8))

    return attempts
  }

  private fun addPaletteAttempts(out: MutableList<Attempt>, size: Int, fps: List<Int>) {
    fps.forEach { out += Attempt(size, it, palette = true) }
  }

  private fun frameCount(durationMs: Long, fps: Int): Int {
    val duration = durationMs.coerceIn(1L, MAX_ANIMATION_DURATION_MS)
    return max(1, ((duration * fps + 999L) / 1000L).toInt())
  }

  private fun encodeAttempt(
    source: AnimatedStickerSource,
    size: Int,
    fps: Int,
    palette: QuantizedPalette?,
    maxBytes: Int
  ): ByteArray {
    val durationMs = source.durationMs.coerceIn(1L, MAX_ANIMATION_DURATION_MS)
    val count = frameCount(durationMs, fps)

    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    var framePixels = IntArray(size * size)
    var previousPixels = IntArray(size * size)
    var havePrevious = false

    val frames = ArrayList<FrameData>()
    val compressor = ZlibCompressor()
    val raw = ByteArray(if (palette != null) size * (size + 1) else size * (size * 4 + 1))
    var compressedTotal = 0
    var hasVisiblePixel = false

    try {
      for (i in 0 until count) {
        val timeMs = i * 1000L / fps
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        source.renderAt(timeMs, size, canvas)
        bitmap.getPixels(framePixels, 0, size, 0, 0, size, size)

        if (havePrevious && framePixels.contentEquals(previousPixels)) {
          frames[frames.size - 1].repeatCount++
          continue
        }

        if (!hasVisiblePixel) {
          for (pixel in framePixels) {
            if ((pixel ushr 24) != 0) {
              hasVisiblePixel = true
              break
            }
          }
        }

        if (palette != null) {
          var pos = 0
          for (y in 0 until size) {
            raw[pos++] = 0
            val rowOffset = y * size
            for (x in 0 until size) {
              raw[pos++] = palette.indexOf(framePixels[rowOffset + x]).toByte()
            }
          }
        } else {
          var pos = 0
          for (y in 0 until size) {
            raw[pos++] = 0
            val rowOffset = y * size
            for (x in 0 until size) {
              val color = framePixels[rowOffset + x]
              raw[pos++] = (color ushr 16).toByte()
              raw[pos++] = (color ushr 8).toByte()
              raw[pos++] = color.toByte()
              raw[pos++] = (color ushr 24).toByte()
            }
          }
        }

        val compressed = compressor.compress(raw)
        compressedTotal += compressed.size

        // Header + per-frame chunk overhead is roughly 100 bytes. Leave some slack so we
        // don't bother assembling something that is definitely too big.
        if (compressedTotal + frames.size * 96 + 512 > maxBytes) {
          throw SizeLimitExceeded()
        }

        frames += FrameData(compressed, 1)

        val swap = framePixels
        framePixels = previousPixels
        previousPixels = swap
        havePrevious = true
      }

      if (!hasVisiblePixel || frames.isEmpty()) {
        throw StickerProcessingException.AnimationDecodeFailed
      }

      val output = ByteArrayOutputStream(compressedTotal + frames.size * 80 + 512)
      writeApng(output, size, palette, frames, fps)
      val bytes = output.toByteArray()
      if (bytes.size > maxBytes) {
        throw SizeLimitExceeded()
      }
      return bytes
    } finally {
      compressor.close()
      bitmap.recycle()
    }
  }

  private fun writeApng(
    out: ByteArrayOutputStream,
    size: Int,
    palette: QuantizedPalette?,
    frames: List<FrameData>,
    fps: Int
  ) {
    val dataOut = java.io.DataOutputStream(out)

    out.write(PNG_SIGNATURE)

    val ihdr = ByteArrayOutputStream(13).also { b ->
      val d = java.io.DataOutputStream(b)
      d.writeInt(size)
      d.writeInt(size)
      d.write(8)
      d.write(if (palette != null) 3 else 6)
      d.write(0)
      d.write(0)
      d.write(0)
      d.flush()
    }.toByteArray()
    writeChunk(dataOut, "IHDR", ihdr)

    val actl = ByteArrayOutputStream(8).also { b ->
      val d = java.io.DataOutputStream(b)
      d.writeInt(frames.size)
      d.writeInt(0) // loop forever
      d.flush()
    }.toByteArray()
    writeChunk(dataOut, "acTL", actl)

    if (palette != null) {
      val plte = ByteArray(palette.size * 3)
      val trns = ByteArray(palette.size)
      var lastTransparentIndex = -1
      for (i in 0 until palette.size) {
        val color = palette.colors[i]
        plte[i * 3] = (color ushr 16).toByte()
        plte[i * 3 + 1] = (color ushr 8).toByte()
        plte[i * 3 + 2] = color.toByte()
        val alpha = color ushr 24
        trns[i] = alpha.toByte()
        if (alpha != 255) {
          lastTransparentIndex = i
        }
      }
      writeChunk(dataOut, "PLTE", plte)
      if (lastTransparentIndex >= 0) {
        writeChunk(dataOut, "tRNS", trns.copyOfRange(0, lastTransparentIndex + 1))
      }
    }

    var sequence = 0
    frames.forEachIndexed { index, frame ->
      val fctlData = ByteArray(26)
      val b = java.nio.ByteBuffer.wrap(fctlData).order(java.nio.ByteOrder.BIG_ENDIAN)
      b.putInt(sequence++)
      b.putInt(size)
      b.putInt(size)
      b.putInt(0)
      b.putInt(0)
      b.putShort(frame.repeatCount.coerceAtMost(0xFFFF).toShort())
      b.putShort(fps.toShort())
      b.put(0) // dispose: none
      b.put(0) // blend: source
      writeChunk(dataOut, "fcTL", fctlData)

      if (index == 0) {
        writeChunk(dataOut, "IDAT", frame.compressed)
      } else {
        val fdat = ByteArray(4 + frame.compressed.size)
        java.nio.ByteBuffer.wrap(fdat).order(java.nio.ByteOrder.BIG_ENDIAN).putInt(sequence++)
        System.arraycopy(frame.compressed, 0, fdat, 4, frame.compressed.size)
        writeChunk(dataOut, "fdAT", fdat)
      }
    }

    writeChunk(dataOut, "IEND", ByteArray(0))
    dataOut.flush()
  }

  private fun writeChunk(out: OutputStream, type: String, data: ByteArray) {
    val typeBytes = type.toByteArray(Charsets.US_ASCII)
    out.write(intToBigEndian(data.size))
    out.write(typeBytes)
    out.write(data)

    val crc = CRC32()
    crc.update(typeBytes)
    crc.update(data)
    out.write(intToBigEndian(crc.value.toInt()))
  }

  private fun intToBigEndian(value: Int): ByteArray {
    return byteArrayOf(
      (value ushr 24).toByte(),
      (value ushr 16).toByte(),
      (value ushr 8).toByte(),
      value.toByte()
    )
  }

  private class ZlibCompressor {
    private val deflater = Deflater(Deflater.BEST_COMPRESSION)
    private val buffer = ByteArray(16 * 1024)

    fun compress(data: ByteArray): ByteArray {
      deflater.reset()
      deflater.setInput(data)
      deflater.finish()

      val out = ByteArrayOutputStream(max(64, data.size / 8))
      while (!deflater.finished()) {
        val count = deflater.deflate(buffer)
        if (count > 0) {
          out.write(buffer, 0, count)
        } else if (!deflater.finished()) {
          // Deflater should not stall after finish(), but guard against a hang.
          break
        }
      }
      return out.toByteArray()
    }

    fun close() {
      deflater.end()
    }
  }

  private class QuantizedPalette(
    colors: IntArray,
    private val transparentIndex: Int
  ) {
    val colors: IntArray = colors
    val size: Int = colors.size

    private val reds = IntArray(size) { (colors[it] ushr 16) and 0xFF }
    private val greens = IntArray(size) { (colors[it] ushr 8) and 0xFF }
    private val blues = IntArray(size) { colors[it] and 0xFF }
    private val alphas = IntArray(size) { (colors[it] ushr 24) and 0xFF }

    private val exact = HashMap<Int, Int>(size * 2)
    private val lookup = ShortArray(1 shl 19)

    init {
      for (i in colors.indices) {
        exact.putIfAbsent(colors[i], i)
      }
    }

    fun indexOf(argb: Int): Int {
      val alpha = argb ushr 24
      if (alpha < 8) {
        return transparentIndex
      }

      exact[argb]?.let { return it }

      val r5 = (argb ushr 19) and 0x1F
      val g5 = (argb ushr 11) and 0x1F
      val b5 = (argb ushr 3) and 0x1F
      val a4 = (argb ushr 28) and 0x0F
      val key = (r5 shl 14) or (g5 shl 9) or (b5 shl 4) or a4

      val cached = lookup[key].toInt()
      if (cached != 0) {
        return cached - 1
      }

      val r = ((key ushr 14) and 0x1F) * 8 + 4
      val g = ((key ushr 9) and 0x1F) * 8 + 4
      val b = ((key ushr 4) and 0x1F) * 8 + 4
      val a = (key and 0x0F) * 17

      var best = 0
      var bestDistance = Long.MAX_VALUE
      for (i in 0 until size) {
        val dr = r - reds[i]
        val dg = g - greens[i]
        val db = b - blues[i]
        val da = a - alphas[i]
        val distance = dr.toLong() * dr + dg.toLong() * dg + db.toLong() * db + 2L * da * da
        if (distance < bestDistance) {
          bestDistance = distance
          best = i
          if (distance == 0L) break
        }
      }

      lookup[key] = (best + 1).toShort()
      return best
    }
  }

  private object PaletteQuantizer {

    private data class ColorPoint(val argb: Int, val weight: Int)

    private class Box(val points: MutableList<ColorPoint>) {
      val averageArgb: Int
      val maxRange: Int
      val channel: Int

      init {
        var minR = 255
        var maxR = 0
        var minG = 255
        var maxG = 0
        var minB = 255
        var maxB = 0
        var minA = 255
        var maxA = 0
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var sumA = 0L
        var sumW = 0L

        for (p in points) {
          val c = p.argb
          val r = (c ushr 16) and 0xFF
          val g = (c ushr 8) and 0xFF
          val b = c and 0xFF
          val a = (c ushr 24) and 0xFF
          if (r < minR) minR = r
          if (r > maxR) maxR = r
          if (g < minG) minG = g
          if (g > maxG) maxG = g
          if (b < minB) minB = b
          if (b > maxB) maxB = b
          if (a < minA) minA = a
          if (a > maxA) maxA = a
          sumR += r.toLong() * p.weight
          sumG += g.toLong() * p.weight
          sumB += b.toLong() * p.weight
          sumA += a.toLong() * p.weight
          sumW += p.weight
        }

        val rangeR = maxR - minR
        val rangeG = maxG - minG
        val rangeB = maxB - minB
        val rangeA = maxA - minA
        maxRange = maxOf(rangeR, rangeG, rangeB, rangeA)
        channel = when {
          rangeR >= rangeG && rangeR >= rangeB && rangeR >= rangeA -> 0
          rangeG >= rangeR && rangeG >= rangeB && rangeG >= rangeA -> 1
          rangeB >= rangeR && rangeB >= rangeG && rangeB >= rangeA -> 2
          else -> 3
        }

        val w = if (sumW == 0L) 1 else sumW
        val r = (sumR / w).toInt().coerceIn(0, 255)
        val g = (sumG / w).toInt().coerceIn(0, 255)
        val b = (sumB / w).toInt().coerceIn(0, 255)
        val a = (sumA / w).toInt().coerceIn(0, 255)
        averageArgb = (a shl 24) or (r shl 16) or (g shl 8) or b
      }
    }

    fun build(source: AnimatedStickerSource, size: Int, maxColors: Int): QuantizedPalette {
      source.reset()

      val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
      val canvas = android.graphics.Canvas(bitmap)
      val pixels = IntArray(size * size)
      val fps = min(30, source.maxFps.coerceAtLeast(1)).coerceAtLeast(1)
      val duration = source.durationMs.coerceIn(1L, MAX_ANIMATION_DURATION_MS)
      val frames = frameCount(duration, fps)

      val sampleFrames = min(frames, 12)
      val step = max(1, sqrt(size.toDouble() * size * sampleFrames / 20000.0).toInt())
      val counts = HashMap<Int, Int>(4096)

      fun sample(stepSize: Int) {
        source.reset()
        for (sampleIndex in 0 until sampleFrames) {
          val frameIndex = if (sampleFrames == 1) 0 else sampleIndex * (frames - 1) / (sampleFrames - 1)
          val timeMs = frameIndex * 1000L / fps
          canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
          source.renderAt(timeMs, size, canvas)
          bitmap.getPixels(pixels, 0, size, 0, 0, size, size)

          var y = 0
          while (y < size) {
            val row = y * size
            var x = 0
            while (x < size) {
              val argb = pixels[row + x]
              val key = if ((argb ushr 24) < 8) 0 else argb
              counts[key] = (counts[key] ?: 0) + 1
              x += stepSize
            }
            y += stepSize
          }
        }
      }

      try {
        sample(step)
        // Guard against sparse content falling entirely between sample points.
        if (counts.keys.none { it != 0 }) {
          counts.clear()
          sample(1)
        }
      } finally {
        bitmap.recycle()
      }

      counts.remove(0)
      val points = ArrayList<ColorPoint>(counts.size)
      for ((argb, weight) in counts) {
        points += ColorPoint(argb, weight)
      }

      // Always reserve index 0 for fully transparent pixels.
      val colorBudget = (maxColors - 1).coerceAtLeast(1)
      val reduced = medianCut(points, colorBudget)

      val palette = IntArray(reduced.size + 1)
      palette[0] = 0x00000000
      for (i in reduced.indices) {
        palette[i + 1] = reduced[i]
      }

      return QuantizedPalette(palette, 0)
    }

    private fun medianCut(points: List<ColorPoint>, maxColors: Int): IntArray {
      if (points.isEmpty() || maxColors <= 0) {
        return IntArray(0)
      }

      if (points.size <= maxColors) {
        return points.map { it.argb }.toIntArray()
      }

      val boxes = ArrayList<Box>()
      boxes += Box(ArrayList(points))

      while (boxes.size < maxColors) {
        var bestBoxIndex = -1
        var bestScore = -1
        for (i in boxes.indices) {
          val box = boxes[i]
          if (box.points.size > 1 && box.maxRange > 0) {
            val score = box.maxRange * box.points.size
            if (score > bestScore) {
              bestScore = score
              bestBoxIndex = i
            }
          }
        }

        if (bestBoxIndex < 0) {
          break
        }

        val box = boxes.removeAt(bestBoxIndex)
        val channel = box.channel
        box.points.sortBy { channelValue(it.argb, channel) }

        var totalWeight = 0L
        for (p in box.points) totalWeight += p.weight
        val halfway = totalWeight / 2

        var running = 0L
        var split = 1
        for (i in 0 until box.points.size - 1) {
          running += box.points[i].weight
          split = i + 1
          if (running >= halfway) {
            break
          }
        }
        split = split.coerceIn(1, box.points.size - 1)

        val left = ArrayList<ColorPoint>(split)
        val right = ArrayList<ColorPoint>(box.points.size - split)
        for (i in box.points.indices) {
          if (i < split) left += box.points[i] else right += box.points[i]
        }

        boxes += Box(left)
        boxes += Box(right)
      }

      return boxes.map { it.averageArgb }.toIntArray()
    }

    private fun channelValue(argb: Int, channel: Int): Int {
      return when (channel) {
        0 -> (argb ushr 16) and 0xFF
        1 -> (argb ushr 8) and 0xFF
        2 -> argb and 0xFF
        else -> (argb ushr 24) and 0xFF
      }
    }
  }

  private val PNG_SIGNATURE = byteArrayOf(
    0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
  )
}
