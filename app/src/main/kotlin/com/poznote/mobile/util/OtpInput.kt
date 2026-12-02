package com.poznote.mobile.util

/** Keeps only digits and limits a one-time code to the expected length. */
fun sanitizeTotpInput(raw: String, length: Int = 6): String =
    raw.filter { it.isDigit() }.take(length)

/**
 * A six-digit one-time code is submitted automatically when the field becomes
 * complete or its whole value is replaced. Re-entering the same complete code
 * (for example after a rejected attempt) does not submit until the user edits
 * the field again.
 */
fun shouldSubmitTotp(previous: String, next: String, length: Int = 6): Boolean {
    if (next.length != length) return false
    return previous.length != length || next != previous
}
