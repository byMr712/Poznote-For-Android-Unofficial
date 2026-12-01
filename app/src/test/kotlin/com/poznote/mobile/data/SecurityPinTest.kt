package com.poznote.mobile.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityPinTest {
    @Test
    fun acceptsFourToEightDigits() {
        assertTrue(SecurityPin.isValid("1234"))
        assertTrue(SecurityPin.isValid("12345678"))
    }

    @Test
    fun rejectsShortLongAndNonDigitPins() {
        assertFalse(SecurityPin.isValid("123"))
        assertFalse(SecurityPin.isValid("123456789"))
        assertFalse(SecurityPin.isValid("12a4"))
        assertFalse(SecurityPin.isValid(""))
        assertFalse(SecurityPin.isValid("１２３４"))
    }

    @Test
    fun hashVerifiesOnlyTheOriginalPin() {
        val salt = SecurityPin.newSalt()
        val hash = SecurityPin.hash("2468", salt)
        assertTrue(SecurityPin.verify("2468", salt, hash))
        assertFalse(SecurityPin.verify("1357", salt, hash))
        assertFalse(SecurityPin.verify("2468", SecurityPin.newSalt(), hash))
    }

    @Test
    fun saltAndHashAreStableAndSalted() {
        val first = SecurityPin.newSalt()
        val second = SecurityPin.newSalt()
        assertNotEquals(first, second)
        assertNotEquals(
            SecurityPin.hash("1234", first),
            SecurityPin.hash("1234", second),
        )
        assertTrue(SecurityPin.verify("1234", first, SecurityPin.hash("1234", first)))
    }
}
