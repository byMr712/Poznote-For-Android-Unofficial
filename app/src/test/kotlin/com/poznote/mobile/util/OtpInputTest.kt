package com.poznote.mobile.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpInputTest {
    @Test
    fun keepsOnlySixDigits() {
        assertEquals("123456", sanitizeTotpInput("123456"))
        assertEquals("123456", sanitizeTotpInput("12a34-56"))
        assertEquals("123456", sanitizeTotpInput("1234567"))
        assertEquals("123", sanitizeTotpInput("1 2 3"))
    }

    @Test
    fun submitsWhenTheCodeBecomesComplete() {
        assertTrue(shouldSubmitTotp("", "123456"))
        assertTrue(shouldSubmitTotp("12345", "123456"))
        assertTrue(shouldSubmitTotp("1234", "123456"))
    }

    @Test
    fun submitsWhenTheWholeCodeIsReplaced() {
        assertTrue(shouldSubmitTotp("123456", "654321"))
    }

    @Test
    fun doesNotRepeatAfterAFailedAttempt() {
        assertFalse(shouldSubmitTotp("123456", "123456"))
        assertFalse(shouldSubmitTotp("123456", "12345"))
        assertFalse(shouldSubmitTotp("", "12345"))
    }
}
