package com.librebuds.libredial

/** What the WhatsApp dialog shows. [positive] and [negative] are the button labels or null. */
data class Dialog(val texts: List<String>, val positive: String?, val negative: String?)

/** Single-use permission to press the button, granted by a tile tap. */
object Confirm {
    const val WINDOW_MS = 8000L
    private data class Armed(val name: String, val number: String, val at: Long)
    private var armed: Armed? = null

    @Synchronized fun arm(name: String, address: String, now: Long) {
        armed = Armed(name.trim(), address.substringBefore('@').filter(Char::isDigit), now)
    }

    @Synchronized fun isArmed(now: Long): Boolean {
        if (armed?.let { now - it.at > WINDOW_MS } == true) armed = null
        return armed != null
    }

    /** True at most once per tap and only for a dialog that asks about the chosen person. */
    @Synchronized fun take(dialog: Dialog, now: Long): Boolean {
        if (!isArmed(now)) return false
        val (name, number) = armed!!
        if (dialog.positive.isNullOrBlank() || dialog.negative.isNullOrBlank()) return false
        // The title holds the name ("Call Jane Doe?") or the number ("Call +1 555 010 0123?").
        val whole = Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(name) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
        val asks = dialog.texts.any {
            val t = it.trim()
            val byName = name.isNotEmpty() && t.length <= name.length + 30 && whole.containsMatchIn(t)
            // The whole number with country code, no matching by the last digits.
            val byNumber = number.length >= 9 && t.length <= 50 && t.filter(Char::isDigit) == number
            t.endsWith("?") && (byName || byNumber)
        }
        if (!asks) return false
        armed = null
        return true
    }
}
