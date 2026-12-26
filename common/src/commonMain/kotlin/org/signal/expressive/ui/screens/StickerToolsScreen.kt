@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package org.signal.expressive.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.signal.expressive.feature.stickertools.StickerArt
import org.signal.expressive.feature.stickertools.StickerPack
import org.signal.expressive.feature.stickertools.StickerPackIds
import org.signal.expressive.feature.stickertools.StickerRules
import org.signal.expressive.feature.stickertools.StickerStore
import org.signal.expressive.feature.stickertools.StickerToolsEvent
import org.signal.expressive.feature.stickertools.StickerToolsReducer
import org.signal.expressive.feature.stickertools.StickerToolsStage
import org.signal.expressive.feature.stickertools.StickerToolsState
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_check_circle_24
import org.signal.expressive.resources.ic_baseline_star_24
import org.signal.expressive.resources.ic_outline_add_24
import org.signal.expressive.resources.ic_outline_add_photo_alternate_24
import org.signal.expressive.resources.ic_outline_arrow_forward_24
import org.signal.expressive.resources.ic_outline_check_24
import org.signal.expressive.resources.ic_outline_close_24
import org.signal.expressive.resources.ic_outline_cloud_upload_24
import org.signal.expressive.resources.ic_outline_collections_bookmark_24
import org.signal.expressive.resources.ic_outline_content_copy_24
import org.signal.expressive.resources.ic_outline_delete_24
import org.signal.expressive.resources.ic_outline_emoji_emotions_24
import org.signal.expressive.resources.ic_outline_share_24
import org.signal.expressive.resources.ic_outline_sticky_note_2_24
import org.signal.expressive.resources.ic_outline_visibility_24
import org.signal.expressive.resources.ic_outline_visibility_off_24
import org.signal.expressive.resources.ic_outline_widgets_24
import org.signal.expressive.ui.components.SignalAvatar
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalLoadingIndicator
import org.signal.expressive.ui.components.SignalNotice
import org.signal.expressive.ui.components.SignalPrimaryButton
import org.signal.expressive.ui.components.SignalTextField
import org.signal.expressive.ui.components.SignalTogglePill
import org.signal.expressive.ui.components.SignalTopBar
import org.signal.expressive.ui.components.SignalWavyProgress

enum class StickerToolsTab(val label: String) {
    Create("Create pack"),
    Library("My packs")
}

/** "Sticker Tools" — create sticker packs, install them and share them with friends. */
@Composable
fun StickerToolsScreen(
    store: StickerStore,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: StickerToolsTab = StickerToolsTab.Create
) {
    var tab by remember { mutableStateOf(initialTab) }

    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = "Sticker Tools",
            subtitle = "Create and manage sticker packs",
            onBack = onBack
        )
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SignalTogglePill(
                checked = tab == StickerToolsTab.Create,
                onCheckedChange = { tab = StickerToolsTab.Create },
                label = StickerToolsTab.Create.label,
                icon = Res.drawable.ic_outline_add_photo_alternate_24
            )
            SignalTogglePill(
                checked = tab == StickerToolsTab.Library,
                onCheckedChange = { tab = StickerToolsTab.Library },
                label = StickerToolsTab.Library.label,
                icon = Res.drawable.ic_outline_collections_bookmark_24
            )
        }
        when (tab) {
            StickerToolsTab.Create -> StickerCreator(store)
            StickerToolsTab.Library -> StickerLibrary(store, onCreatePack = { tab = StickerToolsTab.Create })
        }
    }
}

@Composable
private fun StickerCreator(store: StickerStore) {
    var state by remember { mutableStateOf(StickerToolsState()) }
    val scope = rememberCoroutineScope()

    fun dispatch(event: StickerToolsEvent) {
        state = StickerToolsReducer.reduce(state, event)
    }

    // Simulates the art creator's upload stage and publishes the pack locally when finished.
    LaunchedEffect(state.isUploading, state.stage) {
        if (state.isUploading && state.stage == StickerToolsStage.Review) {
            val packId = StickerPackIds.packId(state.title, state.author, state.stickers)
            val packKey = StickerPackIds.packKey(packId)
            for (step in listOf(0.18f, 0.42f, 0.67f, 0.88f, 1f)) {
                delay(240)
                state = StickerToolsReducer.reduce(state, StickerToolsEvent.UploadProgress(step))
            }
            delay(200)
            val completed = StickerToolsReducer.reduce(state, StickerToolsEvent.UploadCompleted(packId, packKey))
            state = completed
            store.publish(completed)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step ${state.stepNumber} of ${state.totalSteps} \u2022 ${state.stage.label}",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${state.stickers.size} sticker${if (state.stickers.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            SignalWavyProgress(
                progress = state.stepNumber.toFloat() / state.totalSteps.toFloat(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.stage) {
                StickerToolsStage.Drop -> {
                    item {
                        StageIntro(
                            icon = Res.drawable.ic_outline_add_photo_alternate_24,
                            title = "Add stickers to your pack",
                            description = "A pack can hold ${StickerRules.MIN_STICKERS}\u2013${StickerRules.MAX_STICKERS} stickers. Signal stickers are ${StickerRules.STICKER_SIZE}\u00D7${StickerRules.STICKER_SIZE} APNG or WebP files no larger than ${StickerRules.MAX_STICKER_BYTE_SIZE / 1024} KB."
                        )
                    }
                    item {
                        StickerGrid(
                            stickers = state.stickers,
                            onAdd = { dispatch(StickerToolsEvent.AddSticker) },
                            onRemove = { dispatch(StickerToolsEvent.RemoveSticker(it)) }
                        )
                    }
                }

                StickerToolsStage.Emojis -> {
                    item {
                        StageIntro(
                            icon = Res.drawable.ic_outline_emoji_emotions_24,
                            title = "Add emojis",
                            description = "Pick an emoji for each sticker. People can type these emojis to suggest your stickers while composing a message."
                        )
                    }
                    items(state.stickers, key = { it.id }) { sticker ->
                        StickerEmojiEditor(
                            sticker = sticker,
                            onEmojiSelected = { emoji ->
                                dispatch(StickerToolsEvent.StickerEmojiChanged(sticker.id, emoji))
                            }
                        )
                    }
                }

                StickerToolsStage.Details -> {
                    item {
                        StageIntro(
                            icon = Res.drawable.ic_outline_sticky_note_2_24,
                            title = "Give your pack a name",
                            description = "This is what people see when they preview or install your stickers."
                        )
                    }
                    item {
                        PackDetailsForm(state = state, dispatch = ::dispatch)
                    }
                }

                StickerToolsStage.Review -> {
                    item {
                        StageIntro(
                            icon = Res.drawable.ic_outline_cloud_upload_24,
                            title = if (state.isUploading) "Uploading your pack\u2026" else "Review your sticker pack",
                            description = "Everything looks good? Upload the pack to get a shareable signal.art link."
                        )
                    }
                    item { PackReviewCard(state) }
                    if (state.isUploading) {
                        item { UploadProgressCard(state.uploadProgress) }
                    }
                }

                StickerToolsStage.Share -> {
                    item {
                        ShareStage(
                            state = state,
                            store = store,
                            onCreateAnother = { dispatch(StickerToolsEvent.Reset) }
                        )
                    }
                }
            }

            state.error?.let { errorMessage ->
                item { SignalNotice(text = errorMessage, isError = true) }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }

        if (state.stage != StickerToolsStage.Share) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.stage != StickerToolsStage.Drop) {
                        FilledTonalButton(
                            onClick = { dispatch(StickerToolsEvent.Back) },
                            enabled = !state.isUploading,
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text("Back")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    when (state.stage) {
                        StickerToolsStage.Review -> SignalPrimaryButton(
                            text = if (state.isUploading) "Uploading\u2026" else "Upload pack",
                            onClick = { dispatch(StickerToolsEvent.StartUpload) },
                            enabled = state.canContinue,
                            icon = Res.drawable.ic_outline_cloud_upload_24
                        )

                        else -> SignalPrimaryButton(
                            text = "Next",
                            onClick = { dispatch(StickerToolsEvent.Next) },
                            enabled = state.canContinue,
                            icon = Res.drawable.ic_outline_arrow_forward_24
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageIntro(icon: DrawableResource, title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            SignalIcon(
                image = icon,
                contentDescription = null,
                modifier = Modifier.size(25.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(text = title, style = MaterialTheme.typography.titleLargeEmphasized)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Grid of added stickers plus an "add" tile, laid out three per row. */
@Composable
private fun StickerGrid(
    stickers: List<StickerArt>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    val cells: List<StickerArt?> = stickers + listOf(null)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cells.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { sticker ->
                    if (sticker == null) {
                        AddStickerTile(
                            modifier = Modifier.weight(1f),
                            onClick = onAdd
                        )
                    } else {
                        StickerTile(
                            sticker = sticker,
                            modifier = Modifier.weight(1f),
                            onRemove = { onRemove(sticker.id) }
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun stickerShape(seed: Int): androidx.compose.ui.graphics.Shape = when ((seed % 8 + 8) % 8) {
    0 -> MaterialShapes.Cookie9Sided.toShape()
    1 -> MaterialShapes.Cookie12Sided.toShape()
    2 -> MaterialShapes.Clover4Leaf.toShape()
    3 -> MaterialShapes.Heart.toShape()
    4 -> MaterialShapes.Burst.toShape()
    5 -> MaterialShapes.Sunny.toShape()
    6 -> MaterialShapes.Flower.toShape()
    else -> MaterialShapes.PuffyDiamond.toShape()
}

@Composable
private fun StickerTile(
    sticker: StickerArt,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = if (sticker.shapeSeed % 2 == 0) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val onContainer = if (sticker.shapeSeed % 2 == 0) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .clip(stickerShape(sticker.shapeSeed))
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = sticker.emoji.ifBlank { "\u2728" }, fontSize = 36.sp)
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                ) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_close_24,
                        contentDescription = "Remove ${sticker.label}",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = sticker.label,
                style = MaterialTheme.typography.labelMedium,
                color = onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddStickerTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = border,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                SignalIcon(
                    image = Res.drawable.ic_outline_add_24,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Add sticker",
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StickerEmojiEditor(
    sticker: StickerArt,
    onEmojiSelected: (String) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(stickerShape(sticker.shapeSeed))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = sticker.emoji.ifBlank { "\u2728" }, fontSize = 22.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = sticker.label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (sticker.hasEmoji) "Emoji: ${sticker.emoji}" else "Choose an emoji",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sticker.hasEmoji) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(StickerRules.STICKER_EMOJIS, key = { it }) { emoji ->
                    val selected = sticker.emoji == emoji
                    Surface(
                        onClick = { onEmojiSelected(emoji) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 19.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackDetailsForm(state: StickerToolsState, dispatch: (StickerToolsEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Preview of the pack as it will appear in a chat.
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SignalAvatar(
                    name = state.author.ifBlank { "You" },
                    colorSeed = 3,
                    size = 44.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.title.isBlank()) "Pack title" else state.title,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.author.isBlank()) "Author" else state.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.stickers.firstOrNull { it.hasEmoji }?.emoji ?: "\u2728",
                            fontSize = 30.sp
                        )
                    }
                }
            }
        }

        SignalTextField(
            value = state.title,
            onValueChange = { dispatch(StickerToolsEvent.TitleChanged(it)) },
            placeholder = StickerRules.DEFAULT_PACK_TITLE,
            label = "Pack title",
            isError = state.title.length > StickerRules.MAX_TITLE_LENGTH,
            supportingText = "${state.title.length}/${StickerRules.MAX_TITLE_LENGTH}",
            modifier = Modifier.fillMaxWidth()
        )
        SignalTextField(
            value = state.author,
            onValueChange = { dispatch(StickerToolsEvent.AuthorChanged(it)) },
            placeholder = StickerRules.DEFAULT_PACK_AUTHOR,
            label = "Author",
            isError = state.author.length > StickerRules.MAX_AUTHOR_LENGTH,
            supportingText = "${state.author.length}/${StickerRules.MAX_AUTHOR_LENGTH}",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PackReviewCard(state: StickerToolsState) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignalAvatar(name = state.author, colorSeed = 3, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.title, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        text = "by ${state.author} \u2022 ${state.stickers.size} sticker${if (state.stickers.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.stickers.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { sticker ->
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(stickerShape(sticker.shapeSeed))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = sticker.emoji, fontSize = 19.sp)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            ChecklistRow("${state.stickers.size} of ${StickerRules.MAX_STICKERS} stickers (minimum ${StickerRules.MIN_STICKERS})", ok = state.hasStickers)
            ChecklistRow("Every sticker has an emoji", ok = state.allStickersHaveEmoji)
            ChecklistRow("Pack title and author are set", ok = state.titleValid && state.authorValid)
            ChecklistRow(
                text = "Artwork fits ${StickerRules.STICKER_SIZE}\u00D7${StickerRules.STICKER_SIZE} and ${StickerRules.MAX_STICKER_BYTE_SIZE / 1024} KB",
                ok = state.stickers.all { it.isValidSize }
            )
        }
    }
}

@Composable
private fun ChecklistRow(text: String, ok: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SignalIcon(
            image = if (ok) Res.drawable.ic_baseline_check_circle_24 else Res.drawable.ic_outline_close_24,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun UploadProgressCard(progress: Float) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignalLoadingIndicator(modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Uploading sticker pack\u2026",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearWavyProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ShareStage(
    state: StickerToolsState,
    store: StickerStore,
    onCreateAnother: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    val shareUrl = state.shareUrl ?: ""
    val pack = state.packId?.let { store.pack(it) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(MaterialShapes.Burst.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(text = pack?.coverSticker?.emoji ?: "\uD83C\uDF89", fontSize = 52.sp)
        }
        Text(
            text = "Your sticker pack is ready!",
            style = MaterialTheme.typography.headlineSmallEmphasized,
            textAlign = TextAlign.Center
        )
        Text(
            text = "${state.title} by ${state.author} \u2022 ${state.stickers.size} sticker${if (state.stickers.size == 1) "" else "s"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "SHARE THIS LINK",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = shareUrl,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(shareUrl))
                            copied = true
                            scope.launch {
                                delay(1600)
                                copied = false
                            }
                        }
                    ) {
                        SignalIcon(
                            image = if (copied) Res.drawable.ic_outline_check_24 else Res.drawable.ic_outline_content_copy_24,
                            contentDescription = if (copied) "Link copied" else "Copy link",
                            tint = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "Anyone with this link can install your pack in Signal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SignalPrimaryButton(
            text = if (pack?.isInstalled == true) "Installed \u2713" else "Install pack",
            onClick = {
                state.packId?.let { store.install(it) }
            },
            icon = Res.drawable.ic_baseline_star_24,
            enabled = state.packId != null && pack?.isInstalled != true,
            modifier = Modifier.fillMaxWidth()
        )
        FilledTonalButton(
            onClick = onCreateAnother,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create another pack")
        }
    }
}

@Composable
private fun StickerLibrary(store: StickerStore, onCreatePack: () -> Unit) {
    val packs by store.packs.collectAsState()
    val installedIds by store.installedIds.collectAsState()
    val clipboard = LocalClipboardManager.current

    if (packs.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                SignalIcon(
                    image = Res.drawable.ic_outline_widgets_24,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("No sticker packs yet", style = MaterialTheme.typography.titleLargeEmphasized)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Create a pack in Sticker Tools and it will show up here, ready to install and share.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            SignalPrimaryButton(
                text = "Create a pack",
                onClick = onCreatePack,
                icon = Res.drawable.ic_outline_add_24
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(packs, key = { it.id }) { pack ->
                StickerPackRow(
                    pack = pack,
                    installed = pack.id in installedIds,
                    onInstallToggle = {
                        if (pack.id in installedIds) store.uninstall(pack.id) else store.install(pack.id)
                    },
                    onHiddenToggle = { store.setHidden(pack.id, !pack.isHidden) },
                    onCopy = { clipboard.setText(AnnotatedString(pack.shareUrl)) },
                    onDelete = { store.delete(pack.id) }
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StickerPackRow(
    pack: StickerPack,
    installed: Boolean,
    onInstallToggle: () -> Unit,
    onHiddenToggle: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(
                            if (pack.isBlessed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = pack.coverSticker?.emoji ?: "\u2728", fontSize = 24.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pack.title,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (pack.isBlessed) {
                            Spacer(Modifier.width(4.dp))
                            SignalIcon(
                                image = Res.drawable.ic_baseline_star_24,
                                contentDescription = "Featured pack",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "by ${pack.author} \u2022 ${pack.stickers.size} stickers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onInstallToggle,
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(text = if (installed) "Remove" else "Install", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onHiddenToggle) {
                    SignalIcon(
                        image = if (pack.isHidden) Res.drawable.ic_outline_visibility_24 else Res.drawable.ic_outline_visibility_off_24,
                        contentDescription = if (pack.isHidden) "Unhide pack" else "Hide pack",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onCopy) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_share_24,
                        contentDescription = "Copy share link",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_delete_24,
                        contentDescription = "Delete pack",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
