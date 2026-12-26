@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package org.signal.expressive.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_outline_auto_awesome_24
import org.signal.expressive.resources.ic_outline_bookmark_24
import org.signal.expressive.resources.ic_outline_content_copy_24
import org.signal.expressive.resources.ic_outline_delete_24
import org.signal.expressive.resources.ic_outline_favorite_24
import org.signal.expressive.resources.ic_outline_forward_24
import org.signal.expressive.resources.ic_outline_notifications_24
import org.signal.expressive.resources.ic_outline_reply_24
import org.signal.expressive.resources.ic_outline_star_24
import org.signal.expressive.ui.components.SectionHeader
import org.signal.expressive.ui.components.SignalCircularWavyProgress
import org.signal.expressive.ui.components.SignalContainedLoadingIndicator
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalLoadingIndicator
import org.signal.expressive.ui.components.SignalSendSplitButton
import org.signal.expressive.ui.components.SignalTogglePill
import org.signal.expressive.ui.components.SignalTopBar

@Composable
fun ExpressiveShowcaseScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(0) }
    var favorite by remember { mutableStateOf(true) }
    var bookmark by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(true) }
    var sentCount by remember { mutableStateOf(0) }
    var progressTarget by remember { mutableStateOf(0.25f) }
    var toolbarSelected by remember { mutableStateOf(0) }
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>(),
        label = "wavy-progress"
    )

    val shapes = remember {
        listOf(
            Triple("Cookie 9", MaterialShapes.Cookie9Sided, Res.drawable.ic_outline_auto_awesome_24),
            Triple("Cookie 12", MaterialShapes.Cookie12Sided, Res.drawable.ic_outline_star_24),
            Triple("Clover", MaterialShapes.Clover4Leaf, Res.drawable.ic_outline_favorite_24),
            Triple("Heart", MaterialShapes.Heart, Res.drawable.ic_outline_favorite_24),
            Triple("Burst", MaterialShapes.Burst, Res.drawable.ic_outline_notifications_24),
            Triple("Sunny", MaterialShapes.Sunny, Res.drawable.ic_outline_auto_awesome_24)
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = "Components",
            subtitle = "Buttons, toggles, progress and shapes",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Built-in components", style = MaterialTheme.typography.headlineSmallEmphasized)
                        Text(
                            text = "Button groups, split buttons, wavy progress, loading indicators and Material Shapes, all styled with the app theme.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            item { SectionHeader("Button group") }
            item {
                ButtonGroup(
                    overflowIndicator = {},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("Chats", "Unread", "Groups").forEachIndexed { index, label ->
                        customItem(
                            buttonGroupContent = {
                                ToggleButton(
                                    checked = selectedFilter == index,
                                    onCheckedChange = { selectedFilter = index },
                                    modifier = Modifier.weight(1f),
                                    content = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLargeEmphasized,
                                            maxLines = 1
                                        )
                                    }
                                )
                            },
                            menuContent = {
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = { selectedFilter = index }
                                )
                            }
                        )
                    }
                }
            }

            item { SectionHeader("Split button") }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SignalSendSplitButton(
                        onSend = { sentCount += 1 },
                        onSchedule = { sentCount += 10 }
                    )
                    Text(
                        text = if (sentCount == 0) {
                            "Tap send"
                        } else {
                            "Sent $sentCount time${if (sentCount == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { SectionHeader("Toggle buttons") }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToggleButton(
                        checked = favorite,
                        onCheckedChange = { favorite = it },
                        icon = { SignalIcon(Res.drawable.ic_outline_favorite_24, null, Modifier.size(18.dp)) },
                        content = { Text("Favorite") }
                    )
                    ToggleButton(
                        checked = bookmark,
                        onCheckedChange = { bookmark = it },
                        icon = { SignalIcon(Res.drawable.ic_outline_bookmark_24, null, Modifier.size(18.dp)) },
                        content = { Text("Save") }
                    )
                    FilledTonalToggleButton(
                        checked = notifications,
                        onCheckedChange = { notifications = it },
                        icon = { SignalIcon(Res.drawable.ic_outline_notifications_24, null, Modifier.size(18.dp)) },
                        content = { Text("Alerts") }
                    )
                }
            }

            item { SectionHeader("Loading & wavy progress") }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            LoadingIndicator(modifier = Modifier.size(48.dp))
                            ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
                            CircularWavyProgressIndicator(progress = { progress }, modifier = Modifier.size(48.dp))
                        }
                        LinearWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    progressTarget = if (progressTarget > 0.9f) 0.25f else 1f
                                }
                            ) {
                                Text(
                                    text = if (progressTarget > 0.9f) "Reset progress" else "Animate to 100%",
                                    style = MaterialTheme.typography.labelLargeEmphasized
                                )
                            }
                            Text(
                                text = "Tap to animate the wavy indicator.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { SectionHeader("Material shapes") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(shapes) { (name, polygon, icon) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(polygon.toShape())
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                SignalIcon(
                                    image = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { SectionHeader("Floating toolbar") }
            item {
                HorizontalFloatingToolbar(
                    expanded = true,
                    modifier = Modifier.fillMaxWidth(),
                    content = {
                        listOf(
                            Res.drawable.ic_outline_reply_24,
                            Res.drawable.ic_outline_forward_24,
                            Res.drawable.ic_outline_content_copy_24,
                            Res.drawable.ic_outline_delete_24
                        ).forEachIndexed { index, icon ->
                            IconButton(onClick = { toolbarSelected = index }) {
                                SignalIcon(
                                    image = icon,
                                    contentDescription = null,
                                    tint = if (toolbarSelected == index) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                )
            }

            item { SectionHeader("Typography") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Headline", style = MaterialTheme.typography.headlineSmallEmphasized)
                    Text("Title large", style = MaterialTheme.typography.titleLargeEmphasized)
                    Text("Title medium", style = MaterialTheme.typography.titleMediumEmphasized)
                    Text("Body large", style = MaterialTheme.typography.bodyLarge)
                    Text("Label large", style = MaterialTheme.typography.labelLargeEmphasized)
                    Spacer(Modifier.height(4.dp))
                    SignalTogglePill(checked = true, onCheckedChange = {}, label = "Filter chip")
                    SignalCircularWavyProgress(progress = 0.6f)
                    SignalLoadingIndicator()
                    SignalContainedLoadingIndicator()
                }
            }
        }
    }
}
