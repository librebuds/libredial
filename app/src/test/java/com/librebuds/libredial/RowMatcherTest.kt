package com.librebuds.libredial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RowMatcherTest {
    private val wa = Row(1, "48500000001@s.whatsapp.net")
    private val other = Row(2, "48600000002@s.whatsapp.net")

    @Test fun exactAddress() = assertEquals(other, RowMatcher.pick(listOf(wa, other), other.address))
    @Test fun formattedNumber() = assertEquals(wa, RowMatcher.pick(listOf(other, wa), "+48 500 000 001"))
    @Test fun nationalNumber() = assertEquals(wa, RowMatcher.pick(listOf(other, wa), "500-000-001"))
    @Test fun neverAnotherNumber() = assertNull(RowMatcher.pick(listOf(other), "+48500000001"))
    @Test fun ambiguousCountry() =
        assertNull(RowMatcher.pick(listOf(wa, Row(3, "49500000001@s.whatsapp.net")), "500000001"))
    @Test fun shortNumber() = assertNull(RowMatcher.pick(listOf(wa), "001"))
    @Test fun sameNumberTwice() = assertEquals(wa, RowMatcher.pick(listOf(wa, wa.copy(id = 9)), "500000001"))
}
