package com.bymr712.poznote.util

/**
 * A small three-way line merge. It is deliberately conservative: when the two
 * sides touched the same base line, it reports a conflict and leaves the choice
 * to the user instead of guessing.
 */
object ThreeWayMerge {
    private const val MAX_LINES = 1600

    data class Result(val text: String?, val conflicts: Int)

    private data class Hunk(val start: Int, val end: Int, val lines: List<String>)

    fun merge(base: String, local: String, server: String): Result {
        if (local == base) return Result(server, 0)
        if (server == base) return Result(local, 0)
        if (local == server) return Result(local, 0)

        val baseLines = lines(base)
        val localLines = lines(local)
        val serverLines = lines(server)

        val localHunks = diff(baseLines, localLines)
        val serverHunks = diff(baseLines, serverLines)
        val hunks = mutableListOf<Hunk>()
        var conflicts = 0

        (localHunks + serverHunks).forEach { hunk ->
            val duplicate = hunks.firstOrNull {
                it.start == hunk.start && it.end == hunk.end && it.lines == hunk.lines
            }
            if (duplicate != null) return@forEach
            val overlaps = hunks.any { other -> overlaps(it = other, other = hunk) }
            if (overlaps) {
                conflicts++
            } else {
                hunks += hunk
            }
        }

        if (conflicts > 0) return Result(null, conflicts)

        val sorted = hunks.sortedWith(compareBy({ it.start }, { it.end }))
        val merged = mutableListOf<String>()
        var position = 0
        sorted.forEach { hunk ->
            if (hunk.start < position) {
                return Result(null, 1)
            }
            merged += baseLines.subList(position, hunk.start)
            merged += hunk.lines
            position = hunk.end
        }
        merged += baseLines.subList(position, baseLines.size)
        return Result(merged.joinToString("\n"), 0)
    }

    private fun overlaps(it: Hunk, other: Hunk): Boolean {
        if (it.start == it.end && other.start == other.end) {
            return it.start == other.start
        }
        return it.start < other.end && other.start < it.end
    }

    private fun lines(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        return text.split("\n")
    }

    /**
     * Lines of [other] that are not in the common subsequence with [base],
     * grouped as replacements of a base range.
     */
    private fun diff(base: List<String>, other: List<String>): List<Hunk> {
        if (base == other) return emptyList()
        if (base.size > MAX_LINES || other.size > MAX_LINES) {
            return listOf(Hunk(0, base.size, other))
        }

        val n = base.size
        val m = other.size
        val table = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            val row = table[i]
            val next = table[i + 1]
            for (j in m - 1 downTo 0) {
                row[j] = if (base[i] == other[j]) {
                    next[j + 1] + 1
                } else {
                    maxOf(next[j], row[j + 1])
                }
            }
        }

        val hunks = mutableListOf<Hunk>()
        var i = 0
        var j = 0
        var lastBase = 0
        var lastOther = 0
        while (i < n && j < m) {
            if (base[i] == other[j]) {
                if (i > lastBase || j > lastOther) {
                    hunks += Hunk(lastBase, i, other.subList(lastOther, j))
                }
                lastBase = i + 1
                lastOther = j + 1
                i++
                j++
            } else if (table[i + 1][j] >= table[i][j + 1]) {
                i++
            } else {
                j++
            }
        }
        if (lastBase < n || lastOther < m) {
            hunks += Hunk(lastBase, n, other.subList(lastOther, m))
        }
        return hunks
    }
}
