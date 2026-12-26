@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    kotlin.time.ExperimentalTime::class
)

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.signal.expressive.feature.registration.RegistrationConfig
import org.signal.expressive.feature.registration.RegistrationEvent
import org.signal.expressive.feature.registration.RegistrationReducer
import org.signal.expressive.feature.registration.RegistrationStage
import org.signal.expressive.feature.registration.RegistrationState
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_verified_user_24
import org.signal.expressive.resources.ic_outline_arrow_back_24
import org.signal.expressive.resources.ic_outline_arrow_forward_24
import org.signal.expressive.resources.ic_outline_auto_awesome_24
import org.signal.expressive.resources.ic_outline_check_24
import org.signal.expressive.resources.ic_outline_celebration_24
import org.signal.expressive.resources.ic_outline_lock_24
import org.signal.expressive.resources.ic_outline_lock_reset_24
import org.signal.expressive.resources.ic_outline_password_24
import org.signal.expressive.resources.ic_outline_person_24
import org.signal.expressive.resources.ic_outline_security_24
import org.signal.expressive.resources.ic_outline_sms_24
import org.signal.expressive.ui.components.SignalAvatar
import org.signal.expressive.ui.components.SignalCircularWavyProgress
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalLoadingIndicator
import org.signal.expressive.ui.components.SignalNotice
import org.signal.expressive.ui.components.SignalPrimaryButton
import org.signal.expressive.ui.components.SignalTextField
import org.signal.expressive.ui.components.SignalTopBar
import org.signal.expressive.ui.components.SignalWavyProgress
import kotlin.time.Clock

/** Registration flow that lets people create a Signal account directly on a new device. */
@Composable
fun StandaloneRegistrationScreen(
    onBack: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    config: RegistrationConfig = RegistrationConfig()
) {
    var state by remember { mutableStateOf(RegistrationState()) }
    var nowMillis by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }

    fun dispatch(event: RegistrationEvent) {
        state = RegistrationReducer.reduce(
            state = state,
            event = event,
            config = config,
            nowMillis = Clock.System.now().toEpochMilliseconds()
        )
    }

    LaunchedEffect(state.stage, state.resendAvailableAtMillis) {
        while (state.stage == RegistrationStage.VerificationCode) {
            nowMillis = Clock.System.now().toEpochMilliseconds()
            delay(500)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = "Create your account",
            subtitle = when (state.stage) {
                RegistrationStage.AccountLocked -> "Registration paused"
                RegistrationStage.Complete -> "You're all set"
                else -> "Step ${state.stepNumber} of ${state.totalSteps}"
            },
            onBack = {
                if (state.stage == RegistrationStage.PhoneNumber || state.stage == RegistrationStage.Complete) {
                    onBack()
                } else {
                    dispatch(RegistrationEvent.Back)
                }
            }
        )

        if (state.stage != RegistrationStage.AccountLocked && state.stage != RegistrationStage.Complete) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                SignalWavyProgress(
                    progress = state.stepNumber.toFloat() / state.totalSteps.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (state.stage) {
                RegistrationStage.PhoneNumber -> PhoneNumberStep(state, ::dispatch)
                RegistrationStage.Captcha -> CaptchaStep(::dispatch)
                RegistrationStage.VerificationCode -> VerificationCodeStep(
                    state = state,
                    config = config,
                    remainingSeconds = RegistrationReducer.resendSecondsRemaining(state, nowMillis),
                    dispatch = ::dispatch
                )
                RegistrationStage.CreatePin -> PinStep(
                    state = state,
                    config = config,
                    isConfirm = false,
                    dispatch = ::dispatch
                )
                RegistrationStage.ConfirmPin -> PinStep(
                    state = state,
                    config = config,
                    isConfirm = true,
                    dispatch = ::dispatch
                )
                RegistrationStage.ProfileEntry -> ProfileEntryStep(state, ::dispatch)
                RegistrationStage.Complete -> RegistrationCompleteStep(state, onComplete)
                RegistrationStage.AccountLocked -> AccountLockedStep(state, ::dispatch, onBack)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StageHeader(
    icon: org.jetbrains.compose.resources.DrawableResource,
    title: String,
    description: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            SignalIcon(
                image = icon,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(text = title, style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusMessages(state: RegistrationState) {
    if (state.notice != null) {
        SignalNotice(text = state.notice)
    }
    if (state.error != null) {
        SignalNotice(text = state.error, isError = true)
    }
}

@Composable
private fun PhoneNumberStep(state: RegistrationState, dispatch: (RegistrationEvent) -> Unit) {
    StageHeader(
        icon = Res.drawable.ic_outline_sms_24,
        title = "Enter your phone number",
        description = "We'll send a verification code by SMS. Standard message rates may apply."
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SignalTextField(
            value = state.regionCode,
            onValueChange = { value -> dispatch(RegistrationEvent.RegionChanged(value.filter { it.isLetter() })) },
            placeholder = "US",
            label = "Region",
            modifier = Modifier.width(104.dp)
        )
        SignalTextField(
            value = state.phoneNumber,
            onValueChange = { dispatch(RegistrationEvent.PhoneNumberChanged(it)) },
            placeholder = "+1 555 010 1234",
            label = "Phone number",
            modifier = Modifier.weight(1f)
        )
    }
    StatusMessages(state)
    SignalPrimaryButton(
        text = "Continue",
        onClick = { dispatch(RegistrationEvent.SubmitPhoneNumber) },
        icon = Res.drawable.ic_outline_arrow_forward_24,
        modifier = Modifier.fillMaxWidth()
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SignalIcon(
            image = Res.drawable.ic_outline_lock_24,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Your number is only used to verify your account and connect with people you know.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CaptchaStep(dispatch: (RegistrationEvent) -> Unit) {
    var verifying by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    StageHeader(
        icon = Res.drawable.ic_outline_security_24,
        title = "Verify you're human",
        description = "Signal uses a CAPTCHA to keep automated accounts out. Nothing you type here is shared with advertisers."
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (verifying) {
                SignalLoadingIndicator(modifier = Modifier.size(64.dp))
                Text("Checking your answers\u2026", style = MaterialTheme.typography.bodyMedium)
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    SignalIcon(
                        image = Res.drawable.ic_baseline_verified_user_24,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text("Ready when you are", style = MaterialTheme.typography.titleMediumEmphasized)
            }
            SignalPrimaryButton(
                text = if (verifying) "Verifying\u2026" else "I'm human",
                onClick = {
                    if (!verifying) {
                        verifying = true
                        scope.launch {
                            delay(1500)
                            verifying = false
                            dispatch(RegistrationEvent.CaptchaSolved("captcha-demo-token"))
                        }
                    }
                },
                enabled = !verifying,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun VerificationCodeStep(
    state: RegistrationState,
    config: RegistrationConfig,
    remainingSeconds: Int,
    dispatch: (RegistrationEvent) -> Unit
) {
    val attemptsLeft = (config.maxVerificationAttempts - state.wrongCodeAttempts).coerceAtLeast(0)

    StageHeader(
        icon = Res.drawable.ic_outline_sms_24,
        title = "Enter your 6-digit code",
        description = "We sent a code to ${state.phoneNumber}. Demo code: ${config.expectedVerificationCode}."
    )
    SignalTextField(
        value = state.verificationCode,
        onValueChange = { dispatch(RegistrationEvent.VerificationCodeChanged(it)) },
        placeholder = "000000",
        label = "Verification code",
        modifier = Modifier.fillMaxWidth(),
        isError = state.error != null,
        supportingText = "$attemptsLeft attempts remaining"
    )
    StatusMessages(state)
    SignalPrimaryButton(
        text = "Verify",
        onClick = { dispatch(RegistrationEvent.SubmitVerificationCode) },
        enabled = state.verificationCode.length == 6,
        modifier = Modifier.fillMaxWidth()
    )
    TextButton(
        onClick = { dispatch(RegistrationEvent.ResendVerificationCode) },
        enabled = remainingSeconds == 0
    ) {
        Text(
            text = if (remainingSeconds > 0) "Resend code in ${remainingSeconds}s" else "Resend code",
            style = MaterialTheme.typography.labelLargeEmphasized
        )
    }
}

@Composable
private fun PinStep(
    state: RegistrationState,
    config: RegistrationConfig,
    isConfirm: Boolean,
    dispatch: (RegistrationEvent) -> Unit
) {
    val value = if (isConfirm) state.confirmPin else state.pin
    val matches = isConfirm && state.confirmPin.isNotEmpty() && state.confirmPin == state.pin

    StageHeader(
        icon = Res.drawable.ic_outline_password_24,
        title = if (isConfirm) "Confirm your PIN" else "Create a Signal PIN",
        description = if (isConfirm) {
            "Enter the same PIN again so we know it's right."
        } else {
            "Your PIN restores your profile, settings and contacts if you change phones. Use at least ${config.pinMinLength} digits."
        }
    )
    OutlinedTextField(
        value = value,
        onValueChange = { newValue ->
            if (isConfirm) {
                dispatch(RegistrationEvent.ConfirmPinChanged(newValue))
            } else {
                dispatch(RegistrationEvent.PinChanged(newValue))
            }
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(if (isConfirm) "Confirm PIN" else "PIN") },
        placeholder = { Text("\u2022\u2022\u2022\u2022") },
        visualTransformation = PasswordVisualTransformation(),
        shape = MaterialTheme.shapes.largeIncreased,
        isError = state.error != null,
        leadingIcon = {
            SignalIcon(
                image = Res.drawable.ic_outline_lock_24,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        supportingText = {
            Text(
                if (isConfirm && matches) "PINs match" else "${value.length} / ${config.pinMaxLength} digits"
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
    StatusMessages(state)
    SignalPrimaryButton(
        text = if (isConfirm) "Continue" else "Next",
        onClick = {
            if (isConfirm) {
                dispatch(RegistrationEvent.SubmitConfirmPin)
            } else {
                dispatch(RegistrationEvent.SubmitPin)
            }
        },
        enabled = if (isConfirm) matches else value.length >= config.pinMinLength,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ProfileEntryStep(state: RegistrationState, dispatch: (RegistrationEvent) -> Unit) {
    StageHeader(
        icon = Res.drawable.ic_outline_person_24,
        title = "Set up your profile",
        description = "Choose the name and about text people see when you message them."
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SignalAvatar(
                name = state.profileName.ifBlank { "New user" },
                colorSeed = 2,
                size = 60.dp
            )
            Column {
                Text(
                    text = state.profileName.ifBlank { "Your name" },
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                Text(
                    text = state.profileAbout.ifBlank { "About" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    SignalTextField(
        value = state.profileName,
        onValueChange = { dispatch(RegistrationEvent.ProfileNameChanged(it)) },
        placeholder = "Your name",
        label = "Profile name",
        isError = state.error != null,
        supportingText = "${state.profileName.length}/50",
        modifier = Modifier.fillMaxWidth()
    )
    SignalTextField(
        value = state.profileAbout,
        onValueChange = { dispatch(RegistrationEvent.ProfileAboutChanged(it)) },
        placeholder = "About (optional)",
        label = "About",
        singleLine = false,
        modifier = Modifier.fillMaxWidth()
    )
    StatusMessages(state)
    SignalPrimaryButton(
        text = "Create account",
        onClick = { dispatch(RegistrationEvent.SubmitProfile) },
        enabled = state.profileName.trim().isNotEmpty(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun RegistrationCompleteStep(state: RegistrationState, onComplete: () -> Unit) {
    val handle = state.profileName.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "signal" } +
        "." + state.phoneNumber.filter { it.isDigit() }.takeLast(4).ifBlank { "0000" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(MaterialShapes.Burst.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            SignalIcon(
                image = Res.drawable.ic_outline_celebration_24,
                contentDescription = null,
                modifier = Modifier.size(54.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = "Welcome to Signal, ${state.profileName}!",
            style = MaterialTheme.typography.headlineSmallEmphasized,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Your account is ready. A PIN protects your profile, and your messages stay end-to-end encrypted.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryRow(label = "Phone number", value = state.phoneNumber)
                SummaryRow(label = "Username", value = "@$handle")
                SummaryRow(label = "PIN", value = "\u2022".repeat(state.pin.length.coerceAtMost(12)))
                SummaryRow(label = "Profile", value = state.profileName)
            }
        }
        SignalPrimaryButton(
            text = "Open Signal",
            onClick = onComplete,
            icon = Res.drawable.ic_outline_auto_awesome_24,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AccountLockedStep(
    state: RegistrationState,
    dispatch: (RegistrationEvent) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center
        ) {
            SignalIcon(
                image = Res.drawable.ic_outline_lock_reset_24,
                contentDescription = null,
                modifier = Modifier.size(46.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        Text("We couldn't create your account", style = MaterialTheme.typography.headlineSmallEmphasized, textAlign = TextAlign.Center)
        Text(
            text = state.accountLockedReason ?: "Something went wrong while verifying your code.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        SignalCircularWavyProgress(progress = 0.35f)
        SignalPrimaryButton(
            text = "Start over",
            onClick = { dispatch(RegistrationEvent.Reset) },
            modifier = Modifier.fillMaxWidth()
        )
        TextButton(onClick = onBack) {
            Text("Back to settings", style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}
