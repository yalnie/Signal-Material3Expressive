package org.signal.expressive.feature.stickertools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Sticker Tools: a small sticker pack creator.
 *
 * Stages: Add stickers -> Add emojis -> Pack details -> Review/upload -> Share.
 */
object StickerRules {
    /** Mirrors `sticker-creator/src/constants.ts`. */
    const val STICKER_SIZE: Int = 512
    const val MIN_IMAGE_SIZE: Int = 10
    const val MIN_STICKERS: Int = 1
    const val MAX_STICKERS: Int = 200
    const val MAX_STICKER_BYTE_SIZE: Int = 300 * 1024
    const val MAX_TITLE_LENGTH: Int = 50
    const val MAX_AUTHOR_LENGTH: Int = 50

    const val ADD_STICKERS_URL: String = "https://signal.art/addstickers/"

    /** Emoji palette offered by the emoji stage. */
    val STICKER_EMOJIS: List<String> = listOf(
        "\uD83D\uDE00", "\uD83D\uDE02", "\uD83E\uDD70", "\uD83D\uDE0D", "\uD83D\uDE0E", "\uD83E\uDD14",
        "\uD83D\uDE4C", "\uD83D\uDC4D", "\uD83D\uDC4F", "\uD83D\uDE4F", "\uD83D\uDCAA", "\uD83E\uDD1D",
        "\u2764\uFE0F", "\uD83D\uDD25", "\u2728", "\uD83C\uDF89", "\uD83C\uDF1F", "\uD83E\uDD73",
        "\uD83D\uDE0F", "\uD83D\uDE22", "\uD83D\uDE21", "\uD83E\uDD2F", "\uD83E\uDD29", "\uD83D\uDE34",
        "\uD83C\uDF55", "\u2615", "\uD83C\uDF1F", "\uD83D\uDC3B", "\uD83D\uDC31", "\uD83D\uDC36"
    ).distinct()

    const val DEFAULT_PACK_TITLE: String = "My first pack"
    const val DEFAULT_PACK_AUTHOR: String = "Your name"
}

data class StickerArt(
    val id: String,
    val emoji: String = "",
    val label: String = "Sticker",
    val shapeSeed: Int = 0,
    val sizeBytes: Int = 48 * 1024
) {
    val isValidSize: Boolean get() = sizeBytes in (StickerRules.MIN_IMAGE_SIZE * 32)..StickerRules.MAX_STICKER_BYTE_SIZE
    val hasEmoji: Boolean get() = emoji.isNotBlank()
}

data class StickerPack(
    val id: String,
    val title: String,
    val author: String,
    val stickers: List<StickerArt>,
    val packKey: String,
    val isInstalled: Boolean = false,
    val isHidden: Boolean = false,
    val isBlessed: Boolean = false
) {
    val shareUrl: String
        get() = "${StickerRules.ADD_STICKERS_URL}#pack_id=$id&pack_key=$packKey"

    val coverSticker: StickerArt?
        get() = stickers.firstOrNull { it.hasEmoji } ?: stickers.firstOrNull()
}

enum class StickerToolsStage(val label: String) {
    Drop("Add stickers"),
    Emojis("Add emojis"),
    Details("Pack details"),
    Review("Review & upload"),
    Share("Share pack")
}

data class StickerToolsState(
    val stage: StickerToolsStage = StickerToolsStage.Drop,
    val stickers: List<StickerArt> = emptyList(),
    val title: String = "",
    val author: String = "",
    val isUploading: Boolean = false,
    val uploadProgress: Float = 0f,
    val error: String? = null,
    val packId: String? = null,
    val packKey: String? = null
) {
    val stepNumber: Int get() = stage.ordinal + 1
    val totalSteps: Int get() = StickerToolsStage.entries.size
    val hasStickers: Boolean get() = stickers.size >= StickerRules.MIN_STICKERS
    val allStickersHaveEmoji: Boolean get() = stickers.isNotEmpty() && stickers.all { it.hasEmoji }
    val titleValid: Boolean get() = title.trim().isNotEmpty() && title.trim().length <= StickerRules.MAX_TITLE_LENGTH
    val authorValid: Boolean get() = author.trim().isNotEmpty() && author.trim().length <= StickerRules.MAX_AUTHOR_LENGTH

    val canContinue: Boolean
        get() = when (stage) {
            StickerToolsStage.Drop -> hasStickers
            StickerToolsStage.Emojis -> allStickersHaveEmoji
            StickerToolsStage.Details -> titleValid && authorValid
            StickerToolsStage.Review -> titleValid && authorValid && allStickersHaveEmoji && !isUploading
            StickerToolsStage.Share -> packId != null && packKey != null
        }

    val shareUrl: String?
        get() {
            val id = packId ?: return null
            val key = packKey ?: return null
            return "${StickerRules.ADD_STICKERS_URL}#pack_id=$id&pack_key=$key"
        }
}

sealed interface StickerToolsEvent {
    data object AddSticker : StickerToolsEvent
    data class RemoveSticker(val stickerId: String) : StickerToolsEvent
    data class StickerEmojiChanged(val stickerId: String, val emoji: String) : StickerToolsEvent
    data class TitleChanged(val value: String) : StickerToolsEvent
    data class AuthorChanged(val value: String) : StickerToolsEvent
    data object Next : StickerToolsEvent
    data object Back : StickerToolsEvent
    data object StartUpload : StickerToolsEvent
    data class UploadProgress(val progress: Float) : StickerToolsEvent
    data class UploadCompleted(val packId: String, val packKey: String) : StickerToolsEvent
    data object Reset : StickerToolsEvent
}

/** Pure reducer for the sticker pack creator. */
object StickerToolsReducer {
    fun newSticker(index: Int): StickerArt {
        val emoji = StickerRules.STICKER_EMOJIS[(index * 3 + 1) % StickerRules.STICKER_EMOJIS.size]
        return StickerArt(
            id = "sticker-${index + 1}",
            emoji = emoji,
            label = "Sticker ${index + 1}",
            shapeSeed = index
        )
    }

    fun reduce(state: StickerToolsState, event: StickerToolsEvent): StickerToolsState = when (event) {
        StickerToolsEvent.AddSticker -> when {
            state.stickers.size >= StickerRules.MAX_STICKERS -> state.copy(
                error = "A sticker pack can hold at most ${StickerRules.MAX_STICKERS} stickers."
            )

            state.stage != StickerToolsStage.Drop -> state

            else -> state.copy(
                stickers = state.stickers + newSticker(state.stickers.size),
                error = null
            )
        }

        is StickerToolsEvent.RemoveSticker -> state.copy(
            stickers = state.stickers.filterNot { it.id == event.stickerId },
            error = null
        )

        is StickerToolsEvent.StickerEmojiChanged -> state.copy(
            stickers = state.stickers.map { sticker ->
                if (sticker.id == event.stickerId) sticker.copy(emoji = event.emoji.take(8)) else sticker
            },
            error = null
        )

        is StickerToolsEvent.TitleChanged -> state.copy(
            title = event.value.take(StickerRules.MAX_TITLE_LENGTH),
            error = null
        )

        is StickerToolsEvent.AuthorChanged -> state.copy(
            author = event.value.take(StickerRules.MAX_AUTHOR_LENGTH),
            error = null
        )

        StickerToolsEvent.Next -> when (state.stage) {
            StickerToolsStage.Drop -> if (state.hasStickers) {
                state.copy(stage = StickerToolsStage.Emojis, error = null)
            } else {
                state.copy(error = "Add at least ${StickerRules.MIN_STICKERS} sticker to continue.")
            }

            StickerToolsStage.Emojis -> if (state.allStickersHaveEmoji) {
                state.copy(stage = StickerToolsStage.Details, error = null)
            } else {
                state.copy(error = "Give every sticker an emoji so people can find it.")
            }

            StickerToolsStage.Details -> when {
                !state.titleValid -> state.copy(error = "Enter a pack title.")
                !state.authorValid -> state.copy(error = "Enter an author name.")
                else -> state.copy(stage = StickerToolsStage.Review, error = null)
            }

            StickerToolsStage.Review -> state
            StickerToolsStage.Share -> state
        }

        StickerToolsEvent.Back -> when (state.stage) {
            StickerToolsStage.Drop -> state.copy(error = null)
            StickerToolsStage.Emojis -> state.copy(stage = StickerToolsStage.Drop, error = null)
            StickerToolsStage.Details -> state.copy(stage = StickerToolsStage.Emojis, error = null)
            StickerToolsStage.Review -> if (state.isUploading) {
                state
            } else {
                state.copy(stage = StickerToolsStage.Details, error = null, uploadProgress = 0f)
            }
            StickerToolsStage.Share -> state
        }

        StickerToolsEvent.StartUpload -> when {
            state.stage != StickerToolsStage.Review || state.isUploading -> state
            !state.canContinue -> state.copy(error = "Finish the pack before uploading.")
            else -> state.copy(isUploading = true, uploadProgress = 0f, error = null)
        }

        is StickerToolsEvent.UploadProgress -> if (!state.isUploading) {
            state
        } else {
            state.copy(uploadProgress = event.progress.coerceIn(0f, 1f))
        }

        is StickerToolsEvent.UploadCompleted -> if (state.stage != StickerToolsStage.Review) {
            state
        } else {
            state.copy(
                stage = StickerToolsStage.Share,
                isUploading = false,
                uploadProgress = 1f,
                packId = event.packId,
                packKey = event.packKey,
                error = null
            )
        }

        StickerToolsEvent.Reset -> StickerToolsState()
    }
}

/**
 * Generates the Signal sticker pack id (16 bytes / 32 hex chars) and pack key
 * (32 bytes / 64 hex chars) deterministically from the pack contents, so the shared client can
 * produce stable `signal.art/addstickers` links without the real upload service.
 */
object StickerPackIds {
    private const val HEX = "0123456789abcdef"

    private fun fnv1a64(input: String, seed: Long): Long {
        var hash = seed
        for (char in input) {
            hash = hash xor char.code.toLong()
            hash *= 0x100000001b3L
        }
        return hash
    }

    fun packId(title: String, author: String, stickers: List<StickerArt>): String {
        val material = buildString {
            append(title.trim())
            append('|')
            append(author.trim())
            append('|')
            stickers.forEach { append(it.label).append(':').append(it.emoji).append(';') }
        }
        val a = fnv1a64(material, -0x340d631b7bdddcdbL) // 0xcbf29ce484222325
        val b = fnv1a64(material.reversed(), 0x7f4a7c15L)
        return a.toULong().toString(16).padStart(16, '0') + b.toULong().toString(16).padStart(16, '0')
    }

    fun packKey(id: String): String {
        val material = "$id:pack-key"
        val parts = (0 until 4).map { index ->
            fnv1a64(material, 0x9e3779b97f4a7c15UL.toLong() + index * 0x1000193L)
                .toULong()
                .toString(16)
                .padStart(16, '0')
        }
        return parts.joinToString("")
    }

    fun isValidPackId(id: String): Boolean = id.length == 32 && id.all { it in HEX }
    fun isValidPackKey(key: String): Boolean = key.length == 64 && key.all { it in HEX }
}

/** Holds sticker packs created in Sticker Tools and the packs installed in the client. */
class StickerStore(initialPacks: List<StickerPack> = emptyList()) {
    private val _packs = MutableStateFlow(initialPacks)
    val packs: StateFlow<List<StickerPack>> = _packs.asStateFlow()

    private val _installed = MutableStateFlow(initialPacks.filter { it.isInstalled }.map { it.id }.toSet())
    val installedIds: StateFlow<Set<String>> = _installed.asStateFlow()

    fun pack(id: String): StickerPack? = _packs.value.firstOrNull { it.id == id }

    /** Publishes the pack described by [state]; returns the stored pack or `null` when invalid. */
    fun publish(state: StickerToolsState): StickerPack? {
        if (!state.titleValid || !state.authorValid || !state.allStickersHaveEmoji) return null
        val id = state.packId ?: StickerPackIds.packId(state.title, state.author, state.stickers)
        val key = state.packKey ?: StickerPackIds.packKey(id)
        val pack = StickerPack(
            id = id,
            title = state.title.trim(),
            author = state.author.trim(),
            stickers = state.stickers,
            packKey = key
        )
        _packs.update { existing ->
            if (existing.any { it.id == id }) existing else listOf(pack) + existing
        }
        return pack
    }

    fun install(id: String) {
        if (pack(id) == null) return
        _installed.update { it + id }
        _packs.update { list -> list.map { if (it.id == id) it.copy(isHidden = false) else it } }
    }

    fun uninstall(id: String) {
        _installed.update { it - id }
    }

    fun setHidden(id: String, hidden: Boolean) {
        _packs.update { list -> list.map { if (it.id == id) it.copy(isHidden = hidden) else it } }
    }

    fun delete(id: String) {
        _packs.update { list -> list.filterNot { it.id == id } }
        _installed.update { it - id }
    }

    fun installedPacks(): List<StickerPack> = _packs.value.filter { it.id in _installed.value && !it.isHidden }
    fun hiddenPacks(): List<StickerPack> = _packs.value.filter { it.id in _installed.value && it.isHidden }
}

/** Sample sticker packs shown in the "My packs" tab before the user creates one. */
fun sampleStickerPacks(): List<StickerPack> {
    val stickers = listOf(
        StickerArt(id = "sample-1", emoji = "\uD83D\uDE00", label = "Smile", shapeSeed = 0),
        StickerArt(id = "sample-2", emoji = "\uD83D\uDE02", label = "Laugh", shapeSeed = 1),
        StickerArt(id = "sample-3", emoji = "\u2764\uFE0F", label = "Love", shapeSeed = 2),
        StickerArt(id = "sample-4", emoji = "\uD83D\uDD25", label = "Fire", shapeSeed = 3)
    )
    val id = StickerPackIds.packId("Reactions", "Signal", stickers)
    return listOf(
        StickerPack(
            id = id,
            title = "Reactions",
            author = "Signal",
            stickers = stickers,
            packKey = StickerPackIds.packKey(id),
            isInstalled = true,
            isBlessed = true
        )
    )
}
