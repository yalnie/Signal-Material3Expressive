package org.signal.expressive.feature.stickertools

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StickerToolsTest {
    private fun run(state: StickerToolsState, vararg events: StickerToolsEvent): StickerToolsState =
        events.fold(state) { current, event -> StickerToolsReducer.reduce(current, event) }

    private fun atReview(): StickerToolsState = run(
        StickerToolsState(),
        StickerToolsEvent.AddSticker,
        StickerToolsEvent.AddSticker,
        StickerToolsEvent.Next,
        StickerToolsEvent.Next,
        StickerToolsEvent.TitleChanged("Road Trip"),
        StickerToolsEvent.AuthorChanged("Ada"),
        StickerToolsEvent.Next
    )

    @Test
    fun fullCreatorFlowReachesShareStage() {
        var state = StickerToolsReducer.reduce(StickerToolsState(), StickerToolsEvent.AddSticker)
        assertEquals(1, state.stickers.size)
        assertTrue(state.stickers.single().hasEmoji)
        assertEquals(StickerToolsStage.Drop, state.stage)
        assertFalse(state.canContinue.not())

        state = StickerToolsReducer.reduce(state, StickerToolsEvent.Next)
        assertEquals(StickerToolsStage.Emojis, state.stage)

        state = StickerToolsReducer.reduce(state, StickerToolsEvent.Next)
        assertEquals(StickerToolsStage.Details, state.stage)

        state = StickerToolsReducer.reduce(state, StickerToolsEvent.TitleChanged("Road Trip"))
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.AuthorChanged("Ada"))
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.Next)
        assertEquals(StickerToolsStage.Review, state.stage)
        assertTrue(state.canContinue)

        state = StickerToolsReducer.reduce(state, StickerToolsEvent.StartUpload)
        assertTrue(state.isUploading)

        state = StickerToolsReducer.reduce(state, StickerToolsEvent.UploadProgress(0.5f))
        assertEquals(0.5f, state.uploadProgress)

        val id = StickerPackIds.packId(state.title, state.author, state.stickers)
        val key = StickerPackIds.packKey(id)
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.UploadCompleted(id, key))
        assertEquals(StickerToolsStage.Share, state.stage)
        assertFalse(state.isUploading)
        assertEquals("https://signal.art/addstickers/#pack_id=$id&pack_key=$key", state.shareUrl)
        assertTrue(StickerPackIds.isValidPackId(id))
        assertTrue(StickerPackIds.isValidPackKey(key))
        assertEquals(5, state.stepNumber)
    }

    @Test
    fun requiresStickerBeforeContinuing() {
        val state = StickerToolsReducer.reduce(StickerToolsState(), StickerToolsEvent.Next)
        assertEquals(StickerToolsStage.Drop, state.stage)
        assertNotNull(state.error)
        assertFalse(state.canContinue)
    }

    @Test
    fun enforcesMaximumStickerCount() {
        var state = StickerToolsState()
        repeat(StickerRules.MAX_STICKERS) {
            state = StickerToolsReducer.reduce(state, StickerToolsEvent.AddSticker)
        }
        assertEquals(StickerRules.MAX_STICKERS, state.stickers.size)
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.AddSticker)
        assertEquals(StickerRules.MAX_STICKERS, state.stickers.size)
        assertNotNull(state.error)
    }

    @Test
    fun stickersCanBeRemovedAndEmojisChanged() {
        var state = run(
            StickerToolsState(),
            StickerToolsEvent.AddSticker,
            StickerToolsEvent.AddSticker,
            StickerToolsEvent.Next
        )
        val second = state.stickers[1]
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.StickerEmojiChanged(second.id, "\uD83D\uDD25"))
        assertEquals("\uD83D\uDD25", state.stickers[1].emoji)

        // Clear an emoji and make sure the emoji stage blocks progress.
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.StickerEmojiChanged(second.id, ""))
        val blocked = StickerToolsReducer.reduce(state, StickerToolsEvent.Next)
        assertEquals(StickerToolsStage.Emojis, blocked.stage)
        assertNotNull(blocked.error)

        val removed = StickerToolsReducer.reduce(state, StickerToolsEvent.RemoveSticker(second.id))
        assertEquals(1, removed.stickers.size)
        assertEquals(StickerToolsStage.Details, StickerToolsReducer.reduce(removed, StickerToolsEvent.Next).stage)
    }

    @Test
    fun titleAndAuthorAreRequiredAndLimited() {
        var state = StickerToolsReducer.reduce(
            run(StickerToolsState(), StickerToolsEvent.AddSticker, StickerToolsEvent.Next, StickerToolsEvent.Next),
            StickerToolsEvent.Next
        )
        assertEquals(StickerToolsStage.Details, state.stage)
        assertNotNull(state.error)

        state = run(state, StickerToolsEvent.TitleChanged("Pack"), StickerToolsEvent.Next)
        assertEquals(StickerToolsStage.Details, state.stage)

        state = run(state, StickerToolsEvent.AuthorChanged("A".repeat(80)))
        assertEquals(StickerRules.MAX_AUTHOR_LENGTH, state.author.length)
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.Next)
        assertEquals(StickerToolsStage.Review, state.stage)
    }

    @Test
    fun backNavigationWalksBackThroughStages() {
        var state = atReview()
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.Back)
        assertEquals(StickerToolsStage.Details, state.stage)
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.Back)
        assertEquals(StickerToolsStage.Emojis, state.stage)
        state = StickerToolsReducer.reduce(state, StickerToolsEvent.Back)
        assertEquals(StickerToolsStage.Drop, state.stage)

        state = StickerToolsReducer.reduce(atReview(), StickerToolsEvent.StartUpload)
        val stayed = StickerToolsReducer.reduce(state, StickerToolsEvent.Back)
        assertEquals(StickerToolsStage.Review, stayed.stage)
        assertTrue(stayed.isUploading)

        val reset = StickerToolsReducer.reduce(state, StickerToolsEvent.Reset)
        assertEquals(StickerToolsState(), reset)
    }

    @Test
    fun packIdsAreDeterministicAndContentAddressed() {
        val stickers = listOf(StickerArt("a", "\uD83D\uDE00", "Smile", 0))
        val first = StickerPackIds.packId("Title", "Author", stickers)
        val second = StickerPackIds.packId("Title", "Author", stickers)
        val other = StickerPackIds.packId("Title", "Author", listOf(StickerArt("a", "\uD83D\uDD25", "Smile", 0)))
        assertEquals(first, second)
        assertTrue(first != other)
        assertEquals(32, first.length)
        assertEquals(64, StickerPackIds.packKey(first).length)
    }

    @Test
    fun storePublishesInstallsHidesAndDeletesPacks() {
        val store = StickerStore()
        val state = atReview()
        val pack = store.publish(state)
        assertNotNull(pack)
        assertEquals("Road Trip", pack.title)
        assertEquals("Ada", pack.author)
        assertEquals(2, pack.stickers.size)
        assertEquals(pack, store.pack(pack.id))
        assertEquals(1, store.packs.value.size)

        // Publishing the same contents again does not duplicate the pack.
        store.publish(state)
        assertEquals(1, store.packs.value.size)

        store.install(pack.id)
        assertEquals(listOf(pack.id), store.installedPacks().map { it.id })
        store.setHidden(pack.id, true)
        assertTrue(store.installedPacks().isEmpty())
        assertEquals(listOf(pack.id), store.hiddenPacks().map { it.id })
        store.install(pack.id)
        assertEquals(listOf(pack.id), store.installedPacks().map { it.id })

        store.uninstall(pack.id)
        assertTrue(store.installedPacks().isEmpty())
        store.delete(pack.id)
        assertNull(store.pack(pack.id))
    }

    @Test
    fun samplePacksAreInstalledAndBlessed() {
        val packs = sampleStickerPacks()
        assertEquals(1, packs.size)
        assertTrue(packs.single().isInstalled)
        assertTrue(packs.single().isBlessed)
        assertTrue(packs.single().shareUrl.startsWith("https://signal.art/addstickers/#pack_id="))
    }
}
