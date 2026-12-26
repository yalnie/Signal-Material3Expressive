package org.signal.expressive.feature.registration

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RegistrationReducerTest {
    private val config = RegistrationConfig()

    private fun reduce(
        state: RegistrationState,
        event: RegistrationEvent,
        now: Long = 1_000L
    ): RegistrationState = RegistrationReducer.reduce(state, event, config, now)

    private fun atPhoneNumber(number: String = "+1 555 010 1234"): RegistrationState =
        reduce(RegistrationState(), RegistrationEvent.PhoneNumberChanged(number))

    private fun atVerificationCode(now: Long = 2_000L): RegistrationState {
        val captcha = reduce(atPhoneNumber(), RegistrationEvent.SubmitPhoneNumber)
        return reduce(captcha, RegistrationEvent.CaptchaSolved("captcha-token"), now)
    }

    @Test
    fun fullHappyPathReachesComplete() {
        var state = atPhoneNumber()
        assertEquals("+15550101234", RegistrationReducer.normalizedPhoneNumber(state.phoneNumber))

        state = reduce(state, RegistrationEvent.SubmitPhoneNumber)
        assertEquals(RegistrationStage.Captcha, state.stage)

        state = reduce(state, RegistrationEvent.CaptchaSolved("token"), 2_000L)
        assertEquals(RegistrationStage.VerificationCode, state.stage)
        assertTrue(state.codeRequested)

        state = reduce(state, RegistrationEvent.VerificationCodeChanged("123456"))
        state = reduce(state, RegistrationEvent.SubmitVerificationCode)
        assertEquals(RegistrationStage.CreatePin, state.stage)

        state = reduce(state, RegistrationEvent.PinChanged("1234"))
        state = reduce(state, RegistrationEvent.SubmitPin)
        assertEquals(RegistrationStage.ConfirmPin, state.stage)

        state = reduce(state, RegistrationEvent.ConfirmPinChanged("1234"))
        state = reduce(state, RegistrationEvent.SubmitConfirmPin)
        assertEquals(RegistrationStage.ProfileEntry, state.stage)

        state = reduce(state, RegistrationEvent.ProfileNameChanged("  Ada  "))
        state = reduce(state, RegistrationEvent.ProfileAboutChanged("Hello"))
        state = reduce(state, RegistrationEvent.SubmitProfile)
        assertEquals(RegistrationStage.Complete, state.stage)
        assertEquals("Ada", state.profileName)
        assertEquals(6, state.stepNumber)
    }

    @Test
    fun invalidPhoneNumberStaysOnPhoneStageWithError() {
        val state = reduce(atPhoneNumber("555"), RegistrationEvent.SubmitPhoneNumber)
        assertEquals(RegistrationStage.PhoneNumber, state.stage)
        assertTrue(state.error!!.contains("international format"))
    }

    @Test
    fun phoneNumberNormalizationStripsFormatting() {
        assertEquals("+15550101234", RegistrationReducer.normalizedPhoneNumber("+1 (555) 010-1234"))
        assertEquals("", RegistrationReducer.normalizedPhoneNumber("abc"))
    }

    @Test
    fun wrongCodeCountsAttemptsAndLocksAfterThree() {
        var state = atVerificationCode()
        state = reduce(state, RegistrationEvent.VerificationCodeChanged("000000"))

        state = reduce(state, RegistrationEvent.SubmitVerificationCode)
        assertEquals(RegistrationStage.VerificationCode, state.stage)
        assertEquals(1, state.wrongCodeAttempts)
        assertTrue(state.error!!.contains("2 attempts remaining"))

        state = reduce(state, RegistrationEvent.SubmitVerificationCode)
        assertEquals(2, state.wrongCodeAttempts)

        state = reduce(state, RegistrationEvent.SubmitVerificationCode)
        assertEquals(RegistrationStage.AccountLocked, state.stage)
        assertEquals(3, state.wrongCodeAttempts)
        assertTrue(state.accountLockedReason != null)
    }

    @Test
    fun resendRespectsCooldown() {
        var state = atVerificationCode(now = 10_000L)
        assertEquals(30, RegistrationReducer.resendSecondsRemaining(state, 10_000L))

        state = reduce(state, RegistrationEvent.ResendVerificationCode, 11_000L)
        assertTrue(state.error!!.contains("request a new code"))

        state = reduce(state, RegistrationEvent.ResendVerificationCode, 40_000L)
        assertNull(state.error)
        assertTrue(state.notice!!.contains("sent a new code"))
        assertEquals(30, RegistrationReducer.resendSecondsRemaining(state, 40_000L))
    }

    @Test
    fun pinRulesAndMismatchAreReported() {
        var state = reduce(RegistrationState(), RegistrationEvent.CaptchaSolved("x"))
        state = reduce(state, RegistrationEvent.CaptchaSolved("token"), 2_000L)
        state = reduce(state, RegistrationEvent.VerificationCodeChanged("123456"))
        state = reduce(state, RegistrationEvent.SubmitVerificationCode)

        state = reduce(state, RegistrationEvent.PinChanged("12"))
        state = reduce(state, RegistrationEvent.SubmitPin)
        assertEquals(RegistrationStage.CreatePin, state.stage)
        assertTrue(state.error!!.contains("at least 4 digits"))

        state = reduce(state, RegistrationEvent.PinChanged("12ab34"))
        assertEquals("1234", state.pin)
        state = reduce(state, RegistrationEvent.SubmitPin)
        assertEquals(RegistrationStage.ConfirmPin, state.stage)

        state = reduce(state, RegistrationEvent.ConfirmPinChanged("4321"))
        state = reduce(state, RegistrationEvent.SubmitConfirmPin)
        assertEquals(RegistrationStage.ConfirmPin, state.stage)
        assertTrue(state.error!!.contains("don't match"))

        state = reduce(state, RegistrationEvent.ConfirmPinChanged("1234"))
        state = reduce(state, RegistrationEvent.SubmitConfirmPin)
        assertEquals(RegistrationStage.ProfileEntry, state.stage)
    }

    @Test
    fun profileNameIsRequired() {
        val state = reduce(RegistrationState(stage = RegistrationStage.ProfileEntry), RegistrationEvent.SubmitProfile)
        assertEquals(RegistrationStage.ProfileEntry, state.stage)
        assertTrue(state.error!!.contains("profile name"))
    }

    @Test
    fun backNavigationAndReset() {
        var state = atVerificationCode()
        state = reduce(state, RegistrationEvent.Back)
        assertEquals(RegistrationStage.PhoneNumber, state.stage)
        assertEquals("", state.verificationCode)

        state = reduce(state, RegistrationEvent.Back)
        assertEquals(RegistrationStage.PhoneNumber, state.stage)

        state = reduce(RegistrationState(stage = RegistrationStage.Complete), RegistrationEvent.Reset)
        assertEquals(RegistrationStage.PhoneNumber, state.stage)
        assertNull(state.error)
    }
}
