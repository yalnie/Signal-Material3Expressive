@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package org.signal.expressive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.signal.expressive.data.AccountKeys
import org.signal.expressive.feature.accountkeys.AccountKeysFormatter
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_check_circle_24
import org.signal.expressive.resources.ic_baseline_shield_24
import org.signal.expressive.resources.ic_outline_alternate_email_24
import org.signal.expressive.resources.ic_outline_check_24
import org.signal.expressive.resources.ic_outline_content_copy_24
import org.signal.expressive.resources.ic_outline_info_24
import org.signal.expressive.resources.ic_outline_key_24
import org.signal.expressive.resources.ic_outline_phone_24
import org.signal.expressive.resources.ic_outline_qr_code_2_24
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalNotice
import org.signal.expressive.ui.components.SignalPrimaryButton
import org.signal.expressive.ui.components.SignalTopBar

/**
 * Port of Signal Desktop's "Signal account keys" screen
 * (`ts/components/preferences/SignalAccountKeys.dom.tsx` plus `formatBackupKeyForDisplay`).
 */
@Composable
fun AccountKeysScreen(
    keys: AccountKeys,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    fun copy(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        copiedLabel = label
        scope.launch {
            delay(1600)
            if (copiedLabel == label) copiedLabel = null
        }
    }

    val recoveryKeyDisplay = AccountKeysFormatter.formatBackupKeyForDisplay(keys.backupKey)
    val printRows = AccountKeysFormatter.toPrintRows(recoveryKeyDisplay)

    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = "Account keys",
            subtitle = "Save these somewhere safe",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                SignalIcon(
                    image = Res.drawable.ic_outline_key_24,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = "Your Signal account keys",
                style = MaterialTheme.typography.headlineSmallEmphasized,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Account IDs and your recovery key identify your account. Keep them private and store a copy where you won't lose it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            KeyCard(
                label = "Account ID (ACI)",
                value = AccountKeysFormatter.formatServiceId(keys.aci),
                copied = copiedLabel == "aci",
                onCopy = { copy("aci", keys.aci) },
                monospace = true
            )
            KeyCard(
                label = "Phone number ID (PNI)",
                value = AccountKeysFormatter.formatServiceId(keys.pni),
                copied = copiedLabel == "pni",
                onCopy = { copy("pni", keys.pni) },
                monospace = true
            )
            KeyCard(
                label = "Username",
                value = "@${keys.username}",
                copied = copiedLabel == "username",
                onCopy = { copy("username", keys.username) }
            )
            KeyCard(
                label = "Phone number",
                value = AccountKeysFormatter.maskPhoneNumber(keys.phoneNumber),
                copied = copiedLabel == "phone",
                onCopy = { copy("phone", keys.phoneNumber) }
            )
            KeyCard(
                label = "Recovery key",
                value = recoveryKeyDisplay,
                copied = copiedLabel == "recovery",
                onCopy = { copy("recovery", recoveryKeyDisplay) },
                monospace = true
            )

            // Printed sheet preview (four blocks per row), mirroring Desktop's print layout.
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Recovery key card",
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    printRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            row.forEach { block ->
                                Text(
                                    text = block,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                )
                            }
                            repeat(4 - row.size) { Spacer(Modifier.size(1.dp)) }
                        }
                    }
                    Text(
                        text = "O is shown as # and 0 is shown as = so the key can be read aloud safely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SignalNotice(
                text = "Signal can't recover your recovery key for you. Without it and your PIN, you could lose access to your account.",
                isError = false
            )

            SignalPrimaryButton(
                text = "Copy recovery key",
                onClick = { copy("recovery", recoveryKeyDisplay) },
                icon = Res.drawable.ic_outline_content_copy_24,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SignalIcon(
                    image = Res.drawable.ic_outline_info_24,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Signal is a nonprofit. No ads. No trackers. No data to sell.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun KeyCard(
    label: String,
    value: String,
    copied: Boolean,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    monospace: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif
                )
            }
            IconButton(onClick = onCopy) {
                SignalIcon(
                    image = if (copied) Res.drawable.ic_outline_check_24 else Res.drawable.ic_outline_content_copy_24,
                    contentDescription = if (copied) "Copied $label" else "Copy $label",
                    tint = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
