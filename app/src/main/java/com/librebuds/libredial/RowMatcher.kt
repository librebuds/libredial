package com.librebuds.libredial

/** A contact data row. [address] is DATA1, a number or "<digits>@s.whatsapp.net". */
data class Row(val id: Long, val address: String)

object RowMatcher {
    private const val SIGNIFICANT = 9

    private fun digits(address: String) = address.substringBefore('@').filter(Char::isDigit)

    /** Returns the row for the same number or null. Never guesses another number. */
    fun pick(rows: List<Row>, address: String): Row? {
        rows.firstOrNull { it.address == address }?.let { return it }
        val wanted = digits(address)
        if (wanted.length < SIGNIFICANT) return null
        rows.firstOrNull { digits(it.address) == wanted }?.let { return it }
        val close = rows.filter {
            val d = digits(it.address)
            d.length >= SIGNIFICANT && d.takeLast(SIGNIFICANT) == wanted.takeLast(SIGNIFICANT)
        }
        return if (close.map { digits(it.address) }.distinct().size == 1) close.first() else null
    }
}
