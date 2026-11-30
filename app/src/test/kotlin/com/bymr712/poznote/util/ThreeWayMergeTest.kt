package com.bymr712.poznote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThreeWayMergeTest {
    @Test
    fun localUnchangedUsesServer() {
        val result = ThreeWayMerge.merge("a\nb", "a\nb", "a\nB")
        assertEquals("a\nB", result.text)
    }

    @Test
    fun serverUnchangedUsesLocal() {
        val result = ThreeWayMerge.merge("a\nb", "a\nB", "a\nb")
        assertEquals("a\nB", result.text)
    }

    @Test
    fun disjointChangesAreCombined() {
        val base = "one\ntwo\nthree\nfour"
        val local = "ONE\ntwo\nthree\nfour"
        val server = "one\ntwo\nthree\nFOUR"
        val result = ThreeWayMerge.merge(base, local, server)
        assertEquals("ONE\ntwo\nthree\nFOUR", result.text)
    }

    @Test
    fun localInsertAndServerChangeAreCombined() {
        val base = "a\nc"
        val local = "a\nb\nc"
        val server = "a\nC"
        val result = ThreeWayMerge.merge(base, local, server)
        assertEquals("a\nb\nC", result.text)
    }

    @Test
    fun localDeleteAndServerChangeAreCombined() {
        val base = "a\nb\nc"
        val local = "a\nc"
        val server = "A\nb\nc"
        val result = ThreeWayMerge.merge(base, local, server)
        assertEquals("A\nc", result.text)
    }

    @Test
    fun sameLineConflictIsReported() {
        val result = ThreeWayMerge.merge("a\nb\nc", "a\nLOCAL\nc", "a\nSERVER\nc")
        assertNull(result.text)
    }

    @Test
    fun identicalInsertionsAreNotDuplicated() {
        val base = "a\nc"
        val local = "a\nb\nc"
        val server = "a\nb\nc"
        assertEquals("a\nb\nc", ThreeWayMerge.merge(base, local, server).text)
    }

    @Test
    fun differentInsertionsAtSamePointConflict() {
        val base = "a\nc"
        val local = "a\nx\nc"
        val server = "a\ny\nc"
        assertNull(ThreeWayMerge.merge(base, local, server).text)
    }

    @Test
    fun trailingNewlineSurvives() {
        val result = ThreeWayMerge.merge("a\n", "A\n", "a\n")
        assertEquals("A\n", result.text)
    }
}
