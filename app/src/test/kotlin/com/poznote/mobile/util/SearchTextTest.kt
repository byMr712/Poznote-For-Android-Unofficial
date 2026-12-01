package com.poznote.mobile.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun splitsQuotedPhrasesAndWords() {
        assertEquals(listOf("buy milk", "bread"), SearchText.terms("\"buy milk\" bread"))
        assertEquals(listOf("one", "two", "three"), SearchText.terms("  one   two three  "))
        assertEquals(emptyList<String>(), SearchText.terms("   "))
    }

    @Test
    fun foldsAccentsAndCase() {
        assertEquals("cafe", SearchText.fold("Café"))
        assertEquals("cafe", SearchText.fold("CAFE"))
        assertEquals("cafe", SearchText.fold("Cafe\u0301"))
        assertEquals("", SearchText.fold(""))
    }

    @Test
    fun matchesAllTermsRegardlessOfOrder() {
        assertTrue(SearchText.matches("Buy milk and bread", "bread milk"))
        assertTrue(SearchText.matches("Buy milk and bread", "\"milk and\""))
        assertFalse(SearchText.matches("Buy milk and bread", "\"bread and\""))
        assertFalse(SearchText.matches("Buy milk and bread", "cheese"))
    }
}
