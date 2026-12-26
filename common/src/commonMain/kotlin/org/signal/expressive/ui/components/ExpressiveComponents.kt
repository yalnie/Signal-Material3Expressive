@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package org.signal.expressive.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_shield_24
import org.signal.expressive.resources.ic_outline_arrow_back_24
import org.signal.expressive.resources.ic_outline_chevron_right_24
import org.signal.expressive.resources.ic_outline_group_24
import org.signal.expressive.resources.ic_outline_schedule_24
import org.signal.expressive.ui.theme.AvatarColors

/** Draws one of the bundled Material Symbols (fonts.google.com/icons) vector drawables. */
@Composable
fun SignalIcon(
    image: DrawableResource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Icon(
        painter = painterResource(image),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(' ').filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

/** Expressive avatar: asymmetric rounded shapes, or a verified shield for the official chat. */
@Composable
fun SignalAvatar(
    name: String,
    colorSeed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    isGroup: Boolean = false,
    isOfficial: Boolean = false
) {
    val paletteIndex = ((colorSeed % AvatarColors.size) + AvatarColors.size) % AvatarColors.size
    val (container, content) = AvatarColors[paletteIndex]
    val shape = when {
        isOfficial -> CircleShape
        (colorSeed % 3 + 3) % 3 == 0 -> RoundedCornerShape(
            topStart = size * 0.5f,
            topEnd = size * 0.5f,
            bottomEnd = size * 0.5f,
            bottomStart = size * 0.18f
        )
        (colorSeed % 3 + 3) % 3 == 1 -> RoundedCornerShape(size * 0.4f)
        else -> RoundedCornerShape(
            topStart = size * 0.5f,
            topEnd = size * 0.18f,
            bottomEnd = size * 0.5f,
            bottomStart = size * 0.5f
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        when {
            isOfficial -> SignalIcon(
                image = Res.drawable.ic_baseline_shield_24,
                contentDescription = null,
                modifier = Modifier.size(size * 0.56f),
                tint = content
            )

            isGroup -> SignalIcon(
                image = Res.drawable.ic_outline_group_24,
                contentDescription = null,
                modifier = Modifier.size(size * 0.54f),
                tint = content
            )

            else -> Text(
                text = initialsOf(name),
                color = content,
                style = if (size >= 56.dp) {
                    MaterialTheme.typography.titleLargeEmphasized
                } else {
                    MaterialTheme.typography.titleMediumEmphasized
                },
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** Expressive top app bar with an emphasized title and optional back button. */
@Composable
fun SignalTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_arrow_back_24,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMediumEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp)
    )
}

/** Settings entry styled like Signal's card list, using an expressive squircle icon container. */
@Composable
fun SettingsRow(
    icon: DrawableResource,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    iconContainer: Color = MaterialTheme.colorScheme.primaryContainer
) {
    val shape = MaterialTheme.shapes.large
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            SignalIcon(image = icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (onClick != null) {
            SignalIcon(
                image = Res.drawable.ic_outline_chevron_right_24,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun UnreadBadge(count: Int, modifier: Modifier = Modifier, muted: Boolean = false) {
    if (count <= 0) return
    val container = if (muted) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primary
    val content = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            color = content,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Morphing pill toggle used for folder filters and quick reactions. */
@Composable
fun SignalTogglePill(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null
) {
    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        icon = icon?.let { resource ->
            { SignalIcon(image = resource, contentDescription = null, modifier = Modifier.size(18.dp)) }
        },
        content = {
            Text(text = label, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
        }
    )
}

/** Primary button using the expressive morphing [ButtonDefaults.shapes]. */
@Composable
fun SignalPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: DrawableResource? = null
) {
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        modifier = modifier,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
    ) {
        if (icon != null) {
            SignalIcon(
                image = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLargeEmphasized)
    }
}

/** Split "Send" button: main action plus a trailing schedule action. */
@Composable
fun SignalSendSplitButton(
    onSend: () -> Unit,
    onSchedule: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    SplitButtonLayout(
        modifier = modifier,
        leadingButton = {
            Button(
                onClick = onSend,
                shapes = ButtonDefaults.shapes(),
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(text = "Send", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        },
        trailingButton = {
            FilledTonalIconButton(
                onClick = onSchedule,
                shapes = IconButtonDefaults.shapes(),
                enabled = enabled
            ) {
                SignalIcon(
                    image = Res.drawable.ic_outline_schedule_24,
                    contentDescription = "Send later",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    )
}

@Composable
fun SignalLoadingIndicator(modifier: Modifier = Modifier) {
    LoadingIndicator(modifier = modifier)
}

@Composable
fun SignalContainedLoadingIndicator(modifier: Modifier = Modifier) {
    ContainedLoadingIndicator(modifier = modifier)
}

@Composable
fun SignalWavyProgress(progress: Float, modifier: Modifier = Modifier) {
    LinearWavyProgressIndicator(progress = { progress }, modifier = modifier)
}

@Composable
fun SignalCircularWavyProgress(progress: Float, modifier: Modifier = Modifier) {
    CircularWavyProgressIndicator(progress = { progress }, modifier = modifier.size(48.dp))
}

@Composable
fun SignalSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                SignalIcon(
                    image = icon,
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Outlined text field styled with the expressive rounded shape and container color. */
@Composable
fun SignalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIcon: DrawableResource? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.largeIncreased
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        isError = isError,
        shape = shape,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyLarge) },
        label = label?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { resource ->
            { SignalIcon(image = resource, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        trailingIcon = trailingIcon,
        supportingText = supportingText?.let { { Text(it) } }
    )
}

/** Small info banner tinted by semantic role; used for form errors and notices. */
@Composable
fun SignalNotice(
    text: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val container = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = container,
        contentColor = content
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}
