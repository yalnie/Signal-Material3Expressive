package org.thoughtcrime.securesms.stickers.creator

data class CreatorSticker(
  val id: String,
  val bytes: ByteArray,
  val contentType: String,
  val emoji: String? = null
)

sealed class StickerProcessingException(message: String) : Exception(message) {
  data object Unreadable : StickerProcessingException("Unreadable image")
  data object TooLarge : StickerProcessingException("Image too large")
  data object AnimatedNotSquare : StickerProcessingException("Animated sticker must be square")
  data object AnimatedDimensions : StickerProcessingException("Animated sticker dimensions out of range")
  data object AnimatedMustLoop : StickerProcessingException("Animated sticker must loop forever")
}

class StickerUploadException(message: String) : Exception(message)

data class UploadedStickerPack(
  val packId: String,
  val packKey: String
) {
  val shareLink: String
    get() = "https://signal.art/addstickers/#pack_id=$packId&pack_key=$packKey"
}
