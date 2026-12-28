package org.thoughtcrime.securesms.stickers.creator

import org.signal.core.util.Hex
import org.signal.core.util.Util
import org.signal.libsignal.protocol.kdf.HKDF
import org.whispersystems.signalservice.api.crypto.AttachmentCipherOutputStream
import org.whispersystems.signalservice.internal.sticker.Pack
import java.io.ByteArrayOutputStream

object StickerPackCrypto {

  private val STICKER_PACK_INFO = "Sticker Pack".toByteArray(Charsets.UTF_8)

  data class EncryptedPack(
    val packKey: String,
    val encryptedManifest: ByteArray,
    val encryptedStickers: List<ByteArray>
  )

  fun encrypt(
    title: String,
    author: String,
    stickers: List<CreatorSticker>,
    coverIndex: Int
  ): EncryptedPack {
    val packKeyBytes = Util.getSecretBytes(32)
    val keyMaterial = HKDF.deriveSecrets(packKeyBytes, STICKER_PACK_INFO, 64)
    val cover = stickers[coverIndex]
    val manifest = Pack(
      title = title,
      author = author,
      cover = Pack.Sticker(
        id = coverIndex,
        emoji = cover.emoji,
        contentType = cover.contentType
      ),
      stickers = stickers.mapIndexed { index, sticker ->
        Pack.Sticker(
          id = index,
          emoji = sticker.emoji,
          contentType = sticker.contentType
        )
      }
    )

    val encryptedManifest = encryptAttachment(Pack.ADAPTER.encode(manifest), keyMaterial)
    val encryptedStickers = stickers.map { encryptAttachment(it.bytes, keyMaterial) }

    return EncryptedPack(
      packKey = Hex.toStringCondensed(packKeyBytes),
      encryptedManifest = encryptedManifest,
      encryptedStickers = encryptedStickers
    )
  }

  private fun encryptAttachment(plaintext: ByteArray, keyMaterial: ByteArray): ByteArray {
    val output = ByteArrayOutputStream(plaintext.size + 64)
    AttachmentCipherOutputStream(keyMaterial, null, output).use { stream ->
      stream.write(plaintext)
    }
    return output.toByteArray()
  }
}
