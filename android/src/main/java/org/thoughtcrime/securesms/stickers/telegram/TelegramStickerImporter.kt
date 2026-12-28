package org.thoughtcrime.securesms.stickers.telegram

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.stickers.creator.CreatorSticker
import org.thoughtcrime.securesms.stickers.creator.ImportedStickerPack
import org.thoughtcrime.securesms.stickers.creator.StickerCreatorViewModel
import org.thoughtcrime.securesms.stickers.creator.StickerImageProcessor
import org.thoughtcrime.securesms.stickers.creator.StickerImportError
import org.thoughtcrime.securesms.stickers.creator.StickerImportException
import org.thoughtcrime.securesms.stickers.creator.StickerImportPhase
import org.thoughtcrime.securesms.stickers.creator.StickerImportProgress
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

/**
 * Downloads a public Telegram sticker/emoji set from a third-party service that proxies the
 * Telegram Bot API without requiring a Telegram login, then converts each item to a Signal
 * sticker.
 */
object TelegramStickerImporter {

  const val THIRD_PARTY_HOST = "stickerapi.sbs"
  private const val BASE_URL = "https://$THIRD_PARTY_HOST"
  private const val MAX_METADATA_BYTES = 2 * 1024 * 1024
  private const val MAX_FILE_BYTES = 8 * 1024 * 1024
  private const val MAX_CONCURRENT = 2
  private const val TITLE_MAX_LENGTH = 100

  private data class Entry(
    val emoji: String,
    val downloadUrl: String,
    val previewUrl: String?
  )

  suspend fun importPack(
    context: Context,
    link: TelegramStickerLink,
    preferFps: Boolean = false,
    onProgress: (StickerImportProgress) -> Unit
  ): ImportedStickerPack = withContext(Dispatchers.IO) {
    onProgress(StickerImportProgress(StickerImportPhase.LoadingPack))

    val client = AppDependencies.okHttpClient
    val metadataUrl = "$BASE_URL/api/telegram/stickers/${link.setName}"
    val json = fetchString(client, metadataUrl)

    val root = try {
      JSONObject(json)
    } catch (e: JSONException) {
      throw StickerImportException(StickerImportError.InvalidResponse)
    }

    val array: JSONArray = root.optJSONArray("stickers")
      ?: throw StickerImportException(StickerImportError.InvalidResponse)

    if (array.length() == 0) {
      throw StickerImportException(StickerImportError.Empty)
    }

    val title = root.optString("title")
      .ifBlank { root.optString("name") }
      .ifBlank { link.setName }
      .trim()
      .take(TITLE_MAX_LENGTH)

    val limit = min(array.length(), StickerCreatorViewModel.MAX_STICKERS)
    val entries = ArrayList<Entry>(limit)
    for (i in 0 until limit) {
      val item = array.optJSONObject(i) ?: continue
      val downloadUrl = resolveUrl(item.optString("download")) ?: continue
      val previewUrl = resolveUrl(item.optString("preview"))
      val emoji = item.optString("emoji").trim().ifBlank { "\uD83D\uDE42" }
      entries += Entry(emoji, downloadUrl, previewUrl)
    }

    if (entries.isEmpty()) {
      throw StickerImportException(StickerImportError.InvalidResponse)
    }

    onProgress(StickerImportProgress(StickerImportPhase.Converting, 0, entries.size, title))

    val results = arrayOfNulls<CreatorSticker>(entries.size)
    val completed = AtomicInteger(0)
    val semaphore = Semaphore(MAX_CONCURRENT)

    coroutineScope {
      entries.mapIndexed { index, entry ->
        async(Dispatchers.IO) {
          semaphore.withPermit {
            currentCoroutineContext().ensureActive()
            val sticker = try {
              downloadAndConvert(context, client, entry, preferFps)
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              null
            }

            if (sticker != null) {
              results[index] = sticker
            }

            val done = completed.incrementAndGet()
            onProgress(StickerImportProgress(StickerImportPhase.Converting, done, entries.size, title))
          }
        }
      }.awaitAll()
    }

    val stickers = results.filterNotNull()
    if (stickers.isEmpty()) {
      throw StickerImportException(StickerImportError.InvalidResponse)
    }

    ImportedStickerPack(
      title = title,
      stickers = stickers,
      totalCount = array.length()
    )
  }

  private suspend fun downloadAndConvert(context: Context, client: OkHttpClient, entry: Entry, preferFps: Boolean): CreatorSticker {
    val bytes = fetchBytes(client, entry.downloadUrl)

    return try {
      StickerImageProcessor.processBytes(context, bytes, preferFps).copy(emoji = entry.emoji)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val previewUrl = entry.previewUrl
      if (previewUrl != null && previewUrl != entry.downloadUrl) {
        val previewBytes = fetchBytes(client, previewUrl)
        StickerImageProcessor.processBytes(context, previewBytes, preferFps).copy(emoji = entry.emoji)
      } else {
        throw e
      }
    }
  }

  private fun resolveUrl(value: String): String? {
    if (value.isBlank()) {
      return null
    }
    val candidate = if (value.startsWith("/")) {
      "$BASE_URL$value"
    } else {
      value
    }
    val uri = Uri.parse(candidate)
    if (uri.scheme != "https" || uri.host?.lowercase() != THIRD_PARTY_HOST) {
      return null
    }
    return uri.toString()
  }

  private fun fetchString(client: OkHttpClient, url: String): String {
    val bytes = fetch(client, url, MAX_METADATA_BYTES, parseNotFoundAsError = true)
    return String(bytes, Charsets.UTF_8)
  }

  private fun fetchBytes(client: OkHttpClient, url: String): ByteArray {
    return fetch(client, url, MAX_FILE_BYTES, parseNotFoundAsError = false)
  }

  private fun fetch(client: OkHttpClient, url: String, maxBytes: Int, parseNotFoundAsError: Boolean): ByteArray {
    for (attempt in 0 until 2) {
      try {
        return fetchOnce(client, url, maxBytes, parseNotFoundAsError)
      } catch (e: StickerImportException) {
        throw e
      } catch (e: IOException) {
        if (attempt == 0) {
          try {
            Thread.sleep(250)
          } catch (ignored: InterruptedException) {
            Thread.currentThread().interrupt()
            throw StickerImportException(StickerImportError.Network)
          }
        }
      }
    }
    throw StickerImportException(StickerImportError.Network)
  }

  private fun fetchOnce(client: OkHttpClient, url: String, maxBytes: Int, parseNotFoundAsError: Boolean): ByteArray {
    val request = Request.Builder()
      .url(url)
      .header("Accept", "*/*")
      .build()

    try {
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          if (response.code == 404) {
            throw StickerImportException(if (parseNotFoundAsError) StickerImportError.NotFound else StickerImportError.InvalidResponse)
          }
          throw IOException("HTTP ${response.code}")
        }

        val body = response.body ?: throw IOException("Empty response")
        val contentLength = body.contentLength()
        if (contentLength > maxBytes) {
          throw IOException("Response too large")
        }

        body.byteStream().use { input ->
          return readLimited(input, maxBytes)
        }
      }
    } catch (e: StickerImportException) {
      throw e
    } catch (e: IOException) {
      throw e
    } catch (e: Exception) {
      throw IOException(e)
    }
  }

  private fun readLimited(input: InputStream, maxBytes: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(32 * 1024)
    var total = 0
    while (true) {
      val read = input.read(buffer)
      if (read == -1) break
      total += read
      if (total > maxBytes) {
        throw IOException("Response too large")
      }
      output.write(buffer, 0, read)
    }
    return output.toByteArray()
  }
}
