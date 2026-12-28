package org.thoughtcrime.securesms.stickers.telegram

import android.net.Uri

data class TelegramStickerLink(
  val sourceUri: Uri,
  val kind: Kind,
  val setName: String
) {
  enum class Kind(val path: String) {
    Stickers("addstickers"),
    Emoji("addemoji")
  }

  val canonicalUri: Uri
    get() = Uri.parse("https://t.me/${kind.path}/$setName")

  companion object {
    private val SET_NAME = Regex("^[A-Za-z0-9_]{1,64}$")
    private val TELEGRAM_HOSTS = setOf("t.me", "www.t.me", "telegram.me", "www.telegram.me")

    fun parse(uri: Uri?): TelegramStickerLink? {
      val raw = uri ?: return null
      val scheme = raw.scheme?.lowercase() ?: return null

      if (scheme == "tg") {
        val kind = when (raw.host?.lowercase()) {
          "addstickers" -> Kind.Stickers
          "addemoji" -> Kind.Emoji
          else -> return null
        }
        val name = raw.getQueryParameter("set") ?: raw.getQueryParameter("name") ?: return null
        if (!SET_NAME.matches(name)) return null
        return TelegramStickerLink(raw, kind, name)
      }

      if (scheme != "https" && scheme != "http") {
        return null
      }

      val host = raw.host?.lowercase() ?: return null
      if (host !in TELEGRAM_HOSTS) {
        return null
      }

      val segments = raw.pathSegments
      if (segments.size < 2) {
        return null
      }

      val kind = when (segments[0].lowercase()) {
        "addstickers" -> Kind.Stickers
        "addemoji" -> Kind.Emoji
        else -> return null
      }
      val name = segments[1]
      if (!SET_NAME.matches(name)) {
        return null
      }

      return TelegramStickerLink(raw, kind, name)
    }
  }
}
