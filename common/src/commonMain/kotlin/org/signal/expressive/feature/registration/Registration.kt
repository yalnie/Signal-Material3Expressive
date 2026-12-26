package org.signal.expressive.feature.registration

/**
 * Standalone registration flow ported from Signal Desktop
 * (`ts/components/standaloneRegistration`). On desktop/iOS a new account can be created without
 * linking to a phone, going through phone number -> captcha -> verification code -> PIN ->
 * profile -> done.
 */
enum class RegistrationStage {
    PhoneNumber,
    Captcha,
    VerificationCode,
    CreatePin,
    ConfirmPin,
    ProfileEntry,
    Complete,
    AccountLocked
}

data class RegistrationState(
    val stage: RegistrationStage = RegistrationStage.PhoneNumber,
    val phoneNumber: String = "",
    val regionCode: String = "US",
    val captchaToken: String? = null,
    val verificationCode: String = "",
    val codeRequested: Boolean = false,
    val resendAvailableAtMillis: Long? = null,
    val pin: String = "",
    val confirmPin: String = "",
    val profileName: String = "",
    val profileAbout: String = "",
    val error: String? = null,
    val notice: String? = null,
    val busy: Boolean = false,
    val wrongCodeAttempts: Int = 0,
    val accountLockedReason: String? = null
) {
    val stepNumber: Int
        get() = when (stage) {
            RegistrationStage.PhoneNumber -> 1
            RegistrationStage.Captcha -> 2
            RegistrationStage.VerificationCode -> 3
            RegistrationStage.CreatePin, RegistrationStage.ConfirmPin -> 4
            RegistrationStage.ProfileEntry -> 5
            RegistrationStage.Complete -> 6
            RegistrationStage.AccountLocked -> 0
        }

    val totalSteps: Int get() = 6
}

data class RegistrationConfig(
    val expectedVerificationCode: String = "123456",
    val pinMinLength: Int = 4,
    val pinMaxLength: Int = 64,
    val maxVerificationAttempts: Int = 3,
    val resendCooldownMillis: Long = 30_000L,
    val maxProfileNameLength: Int = 50,
    val maxProfileAboutLength: Int = 500,
    val maxPhoneNumberDigits: Int = 15
)

sealed interface RegistrationEvent {
    data class PhoneNumberChanged(val value: String) : RegistrationEvent
    data class RegionChanged(val code: String) : RegistrationEvent
    data object SubmitPhoneNumber : RegistrationEvent
    data class CaptchaSolved(val token: String) : RegistrationEvent
    data class VerificationCodeChanged(val value: String) : RegistrationEvent
    data object SubmitVerificationCode : RegistrationEvent
    data object ResendVerificationCode : RegistrationEvent
    data class PinChanged(val value: String) : RegistrationEvent
    data object SubmitPin : RegistrationEvent
    data class ConfirmPinChanged(val value: String) : RegistrationEvent
    data object SubmitConfirmPin : RegistrationEvent
    data class ProfileNameChanged(val value: String) : RegistrationEvent
    data class ProfileAboutChanged(val value: String) : RegistrationEvent
    data object SubmitProfile : RegistrationEvent
    data object Back : RegistrationEvent
    data object Reset : RegistrationEvent
}

/** Pure state machine for standalone registration. Easy to test and reuse on every target. */
object RegistrationReducer {
    val PHONE_REGEX: Regex = Regex("^\\+[1-9]\\d{6,14}$")

    fun normalizedPhoneNumber(input: String): String =
        input.filter { it == '+' || it.isDigit() }.let { raw ->
            val digits = raw.filter { it.isDigit() }.take(15)
            if (digits.isEmpty()) "" else "+$digits"
        }

    fun reduce(
        state: RegistrationState,
        event: RegistrationEvent,
        config: RegistrationConfig = RegistrationConfig(),
        nowMillis: Long = 0L
    ): RegistrationState {
        return when (event) {
            is RegistrationEvent.PhoneNumberChanged -> state.copy(
                phoneNumber = event.value.take(22),
                error = null,
                notice = null
            )

            is RegistrationEvent.RegionChanged -> state.copy(
                regionCode = event.code.uppercase().take(2),
                error = null
            )

            RegistrationEvent.SubmitPhoneNumber -> {
                val normalized = normalizedPhoneNumber(state.phoneNumber)
                if (!PHONE_REGEX.matches(normalized)) {
                    state.copy(
                        error = "Enter a phone number in international format, e.g. +1 555 010 1234",
                        notice = null
                    )
                } else {
                    state.copy(
                        phoneNumber = normalized,
                        stage = RegistrationStage.Captcha,
                        error = null,
                        notice = null,
                        busy = false
                    )
                }
            }

            is RegistrationEvent.CaptchaSolved -> {
                if (state.stage != RegistrationStage.Captcha || event.token.isBlank()) {
                    state
                } else {
                    state.copy(
                        captchaToken = event.token,
                        stage = RegistrationStage.VerificationCode,
                        codeRequested = true,
                        verificationCode = "",
                        resendAvailableAtMillis = nowMillis + config.resendCooldownMillis,
                        error = null,
                        notice = "We texted a 6-digit code to ${state.phoneNumber}.",
                        busy = false
                    )
                }
            }

            is RegistrationEvent.VerificationCodeChanged -> state.copy(
                verificationCode = event.value.filter { it.isDigit() }.take(6),
                error = null,
                notice = null
            )

            RegistrationEvent.SubmitVerificationCode -> {
                val code = state.verificationCode
                when {
                    code.length != 6 -> state.copy(
                        error = "Enter the 6-digit verification code.",
                        notice = null
                    )

                    code == config.expectedVerificationCode -> state.copy(
                        stage = RegistrationStage.CreatePin,
                        error = null,
                        notice = null
                    )

                    else -> {
                        val attempts = state.wrongCodeAttempts + 1
                        if (attempts >= config.maxVerificationAttempts) {
                            state.copy(
                                stage = RegistrationStage.AccountLocked,
                                wrongCodeAttempts = attempts,
                                accountLockedReason = "Too many incorrect attempts. You can try again later.",
                                error = null,
                                notice = null
                            )
                        } else {
                            state.copy(
                                wrongCodeAttempts = attempts,
                                error = "Incorrect code. ${config.maxVerificationAttempts - attempts} attempts remaining.",
                                notice = null
                            )
                        }
                    }
                }
            }

            RegistrationEvent.ResendVerificationCode -> {
                val due = state.resendAvailableAtMillis
                if (state.stage != RegistrationStage.VerificationCode) {
                    state
                } else if (due != null && nowMillis < due) {
                    state.copy(
                        error = "You can request a new code in ${(due - nowMillis + 999) / 1000}s.",
                        notice = null
                    )
                } else {
                    state.copy(
                        verificationCode = "",
                        codeRequested = true,
                        resendAvailableAtMillis = nowMillis + config.resendCooldownMillis,
                        error = null,
                        notice = "We sent a new code to ${state.phoneNumber}."
                    )
                }
            }

            is RegistrationEvent.PinChanged -> state.copy(
                pin = event.value.filter { it.isDigit() }.take(config.pinMaxLength),
                error = null,
                notice = null
            )

            RegistrationEvent.SubmitPin -> {
                when {
                    state.pin.length < config.pinMinLength -> state.copy(
                        error = "Your PIN must be at least ${config.pinMinLength} digits.",
                        notice = null
                    )

                    else -> state.copy(
                        stage = RegistrationStage.ConfirmPin,
                        confirmPin = "",
                        error = null,
                        notice = null
                    )
                }
            }

            is RegistrationEvent.ConfirmPinChanged -> state.copy(
                confirmPin = event.value.filter { it.isDigit() }.take(config.pinMaxLength),
                error = null,
                notice = null
            )

            RegistrationEvent.SubmitConfirmPin -> when {
                state.confirmPin != state.pin -> state.copy(
                    error = "PINs don't match. Try again.",
                    notice = null
                )

                else -> state.copy(
                    stage = RegistrationStage.ProfileEntry,
                    error = null,
                    notice = null
                )
            }

            is RegistrationEvent.ProfileNameChanged -> state.copy(
                profileName = event.value.take(config.maxProfileNameLength),
                error = null,
                notice = null
            )

            is RegistrationEvent.ProfileAboutChanged -> state.copy(
                profileAbout = event.value.take(config.maxProfileAboutLength),
                error = null
            )

            RegistrationEvent.SubmitProfile -> if (state.profileName.trim().isEmpty()) {
                state.copy(error = "Enter a profile name so people know who you are.", notice = null)
            } else {
                state.copy(
                    profileName = state.profileName.trim(),
                    stage = RegistrationStage.Complete,
                    error = null,
                    notice = null
                )
            }

            RegistrationEvent.Back -> when (state.stage) {
                RegistrationStage.PhoneNumber,
                RegistrationStage.Complete,
                RegistrationStage.AccountLocked -> state
                RegistrationStage.Captcha -> state.copy(stage = RegistrationStage.PhoneNumber, error = null, notice = null)
                RegistrationStage.VerificationCode -> state.copy(
                    stage = RegistrationStage.PhoneNumber,
                    verificationCode = "",
                    error = null,
                    notice = null
                )
                RegistrationStage.CreatePin -> state.copy(
                    stage = RegistrationStage.VerificationCode,
                    pin = "",
                    confirmPin = "",
                    error = null,
                    notice = null
                )
                RegistrationStage.ConfirmPin -> state.copy(
                    stage = RegistrationStage.CreatePin,
                    confirmPin = "",
                    error = null,
                    notice = null
                )
                RegistrationStage.ProfileEntry -> state.copy(
                    stage = RegistrationStage.ConfirmPin,
                    confirmPin = "",
                    error = null,
                    notice = null
                )
            }

            RegistrationEvent.Reset -> RegistrationState(regionCode = state.regionCode)
        }
    }

    fun resendSecondsRemaining(state: RegistrationState, nowMillis: Long): Int {
        val due = state.resendAvailableAtMillis ?: return 0
        if (nowMillis >= due) return 0
        return ((due - nowMillis + 999) / 1000).toInt()
    }
}
