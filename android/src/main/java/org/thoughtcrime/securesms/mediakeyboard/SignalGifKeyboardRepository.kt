/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.mediakeyboard

import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.signal.core.util.JsonUtils
import org.signal.core.util.Result
import org.signal.core.util.logging.Log
import org.signal.mediakeyboard.data.GifFetchError
import org.signal.mediakeyboard.data.GifKeyboardRepository
import org.signal.mediakeyboard.data.GifPage
import org.signal.mediakeyboard.data.KeyboardGif
import org.thoughtcrime.securesms.BuildConfig
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.giph.model.ChunkedImageUrl
import org.thoughtcrime.securesms.giph.model.GiphyImage
import org.thoughtcrime.securesms.giph.model.GiphyResponse
import org.thoughtcrime.securesms.net.ContentProxySelector
import java.io.File
import java.io.IOException

private data class RecentGifRecord(
  val id: String,
  val stillUrl: String,
  val mp4PreviewUri: String,
  val width: Int,
  val height: Int,
  val isSticker: Boolean
)

/**
 * [GifKeyboardRepository] backed by the Giphy API, fetched through the content proxy.
 *
 * Fetched [GiphyImage]s are cached by id so that the host can recover the full image metadata
 * (e.g. the full-size mp4 url) for a selected [KeyboardGif] via [getGiphyImage].
 */
class SignalGifKeyboardRepository : GifKeyboardRepository {

  companion object {
    private val BASE_GIPHY_URI: Uri = Uri.parse("https://api.giphy.com/v1/gifs/")
      .buildUpon()
      .appendQueryParameter("api_key", BuildConfig.GIPHY_API_KEY)
      .build()

    private val TRENDING_URI: Uri = BASE_GIPHY_URI.buildUpon().appendPath("trending").build()
    private val SEARCH_URI: Uri = BASE_GIPHY_URI.buildUpon().appendPath("search").build()

    private const val IMAGE_CACHE_SIZE = 300
    private const val RECENTS_FILENAME = "recent_gifs.json"
    private val TAG = Log.tag(SignalGifKeyboardRepository::class)

    private val recentLock = Any()
    private var recentRecords: List<RecentGifRecord>? = null
    private val recentImagesById = HashMap<String, GiphyImage>()

    private fun ensureRecentLoadedLocked() {
      if (recentRecords != null) {
        return
      }

      val file = File(AppDependencies.application.filesDir, RECENTS_FILENAME)
      val loaded = if (file.exists()) {
        try {
          val array = JSONArray(file.readText())
          buildList {
            for (i in 0 until array.length()) {
              val item = array.optJSONObject(i) ?: continue
              val record = RecentGifRecord(
                id = item.optString("id"),
                stillUrl = item.optString("stillUrl"),
                mp4PreviewUri = item.optString("mp4PreviewUri"),
                width = item.optInt("width"),
                height = item.optInt("height"),
                isSticker = item.optBoolean("isSticker")
              )
              if (record.id.isNotEmpty() && record.stillUrl.isNotEmpty() && record.mp4PreviewUri.isNotEmpty() && record.width > 0 && record.height > 0) {
                add(record)
              }
            }
          }
        } catch (e: Exception) {
          Log.w(TAG, "Failed to read recent gifs.", e)
          emptyList()
        }
      } else {
        emptyList()
      }

      recentRecords = loaded
      recentImagesById.clear()
      loaded.forEach { recentImagesById[it.id] = it.toGiphyImage() }
    }

    private fun persistRecentLocked(records: List<RecentGifRecord>) {
      recentRecords = records
      recentImagesById.clear()
      records.forEach { recentImagesById[it.id] = it.toGiphyImage() }

      try {
        val array = JSONArray()
        records.forEach { record ->
          array.put(JSONObject().apply {
            put("id", record.id)
            put("stillUrl", record.stillUrl)
            put("mp4PreviewUri", record.mp4PreviewUri)
            put("width", record.width)
            put("height", record.height)
            put("isSticker", record.isSticker)
          })
        }
        File(AppDependencies.application.filesDir, RECENTS_FILENAME).writeText(array.toString())
      } catch (e: Exception) {
        Log.w(TAG, "Failed to save recent gifs.", e)
      }
    }

    private fun RecentGifRecord.toKeyboardGif(): KeyboardGif {
      return KeyboardGif(
        id = id,
        still = ChunkedImageUrl(stillUrl),
        mp4PreviewUri = Uri.parse(mp4PreviewUri),
        width = width,
        height = height
      )
    }

    private fun RecentGifRecord.toGiphyImage(): GiphyImage {
      return GiphyImage(id, stillUrl, mp4PreviewUri, width, height, isSticker)
    }
  }

  private val client: OkHttpClient by lazy {
    AppDependencies.okHttpClient.newBuilder().proxySelector(ContentProxySelector()).build()
  }

  private val imagesById = object : LinkedHashMap<String, GiphyImage>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, GiphyImage>): Boolean = size > IMAGE_CACHE_SIZE
  }

  override suspend fun getGifs(query: String, offset: Int, limit: Int): Result<GifPage, GifFetchError> {
    return try {
      // Interruptible so that a superseded search aborts its request instead of downloading results nobody will see.
      val response = runInterruptible(Dispatchers.IO) { fetch(query.trim(), offset, limit) }
      val gifs = response.data
        .filter { !it.gifUrl.isNullOrEmpty() && !it.mp4Url.isNullOrEmpty() && !it.mp4PreviewUrl.isNullOrEmpty() && !it.stillUrl.isNullOrEmpty() }
        .map { image ->
          synchronized(imagesById) {
            imagesById[image.mp4Url] = image
          }

          KeyboardGif(
            id = image.mp4Url,
            still = ChunkedImageUrl(image.stillUrl),
            mp4PreviewUri = Uri.parse(image.mp4PreviewUrl),
            width = image.gifWidth,
            height = image.gifHeight
          )
        }

      Result.success(GifPage(gifs = gifs, hasMore = offset + response.data.size < response.pagination.totalCount))
    } catch (e: IOException) {
      Result.failure(GifFetchError.Network)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(GifFetchError.Unknown(e))
    }
  }

  override suspend fun getRecentGifs(): List<KeyboardGif> {
    return withContext(Dispatchers.IO) {
      synchronized(recentLock) {
        ensureRecentLoadedLocked()
        recentRecords.orEmpty().map { it.toKeyboardGif() }
      }
    }
  }

  override suspend fun addRecentGif(gif: KeyboardGif) {
    val stillUrl = (gif.still as? ChunkedImageUrl)?.url ?: return
    val previewUrl = gif.mp4PreviewUri?.toString() ?: return

    if (gif.id.isEmpty() || gif.width <= 0 || gif.height <= 0) {
      return
    }

    val isSticker = synchronized(imagesById) { imagesById[gif.id] }?.isSticker()
      ?: synchronized(recentLock) {
        ensureRecentLoadedLocked()
        recentImagesById[gif.id]
      }?.isSticker()
      ?: false

    withContext(Dispatchers.IO) {
      synchronized(recentLock) {
        ensureRecentLoadedLocked()
        val record = RecentGifRecord(gif.id, stillUrl, previewUrl, gif.width, gif.height, isSticker)
        persistRecentLocked(listOf(record) + recentRecords.orEmpty().filterNot { it.id == gif.id })
      }
    }
  }

  override suspend fun removeRecentGif(gif: KeyboardGif) {
    withContext(Dispatchers.IO) {
      synchronized(recentLock) {
        ensureRecentLoadedLocked()
        val current = recentRecords.orEmpty()
        val updated = current.filterNot { it.id == gif.id }
        if (updated.size != current.size) {
          persistRecentLocked(updated)
        }
      }
    }
  }

  fun getGiphyImage(id: String): GiphyImage? {
    synchronized(imagesById) { imagesById[id] }?.let {
      return it
    }

    return synchronized(recentLock) {
      ensureRecentLoadedLocked()
      recentImagesById[id]
    }
  }

  private fun fetch(query: String, offset: Int, limit: Int): GiphyResponse {
    val url = (if (query.isEmpty()) TRENDING_URI else SEARCH_URI)
      .buildUpon()
      .appendQueryParameter("offset", offset.toString())
      .appendQueryParameter("limit", limit.toString())
      .apply {
        if (query.isNotEmpty()) {
          appendQueryParameter("q", query)
        }
      }
      .build()
      .toString()

    client.newCall(Request.Builder().url(url).build()).execute().use { response ->
      if (!response.isSuccessful) {
        throw IOException("Unexpected code $response")
      }

      return JsonUtils.fromJson(response.body.byteStream(), GiphyResponse::class.java)
    }
  }
}
