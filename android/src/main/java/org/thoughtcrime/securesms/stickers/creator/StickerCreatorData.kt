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
  data object AnimationDecodeFailed : StickerProcessingException("Unable to decode animation")
  data object AnimationEncodingFailed : StickerProcessingException("Unable to encode animation")
}

class StickerUploadException(message: String) : Exception(message)

enum class StickerImportError {
  Network,
  NotFound,
  Empty,
  InvalidResponse,
  InvalidLink
}

class StickerImportException(val error: StickerImportError) : Exception(error.name)

enum class StickerImportPhase {
  LoadingPack,
  Converting
}

data class StickerImportProgress(
  val phase: StickerImportPhase,
  val completed: Int = 0,
  val total: Int = 0,
  val packTitle: String? = null
)

sealed interface StickerImportState {
  data class InProgress(val progress: StickerImportProgress) : StickerImportState
  data class Failed(val error: StickerImportError) : StickerImportState
}

data class ImportedStickerPack(
  val title: String,
  val stickers: List<CreatorSticker>,
  val totalCount: Int
)

data class UploadedStickerPack(
  val packId: String,
  val packKey: String
) {
  val shareLink: String
    get() = "https://signal.art/addstickers/#pack_id=$packId&pack_key=$packKey"
}
