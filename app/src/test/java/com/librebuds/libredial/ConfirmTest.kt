package com.librebuds.libredial

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmTest {
    private fun ask(name: String) = Dialog(listOf("Call $name?", "Start voice call?"), "Rozmowa głos.", "Anuluj")
    private fun arm(name: String = "Anna Nowak") = Confirm.arm(name, "48500000001@s.whatsapp.net", 1000)

    @Test fun pressesOnce() { arm(); assertTrue(Confirm.take(ask("Anna Nowak"), 1500)); assertFalse(Confirm.take(ask("Anna Nowak"), 1600)) }
    @Test fun expires() { arm(); assertFalse(Confirm.take(ask("Anna Nowak"), 1001 + Confirm.WINDOW_MS)) }
    @Test fun otherPerson() { arm(); assertFalse(Confirm.take(ask("Jan Nowak"), 1500)) }
    @Test fun namePrefix() { arm("Jan"); assertFalse(Confirm.take(ask("Janina"), 1500)) }
    @Test fun nameInsideMessage() {
        arm(); assertFalse(Confirm.take(Dialog(listOf("Usunąć cały czat z kontaktem Anna Nowak i wszystkie multimedia?"), "Usuń", "Anuluj"), 1500))
    }
    @Test fun noCancelButton() { arm(); assertFalse(Confirm.take(ask("Anna Nowak").copy(negative = null), 1500)) }
    private fun askNumber(n: String) = Dialog(listOf("Połączyć z: $n?", "Rozpocząć połączenie głosowe?"), "Rozmowa głos.", "Anuluj")
    @Test fun realPolishDialogWithNumber() { arm(); assertTrue(Confirm.take(askNumber("+48 500 000 001"), 1500)) }
    @Test fun numberWithHiddenMarks() { arm(); assertTrue(Confirm.take(askNumber("\u202A+48\u00A0500\u00A0000\u00A0001\u202C"), 1500)) }
    @Test fun otherNumber() { arm(); assertFalse(Confirm.take(askNumber("+48 500 000 009"), 1500)) }
    @Test fun sameEndingOtherCountry() { arm(); assertFalse(Confirm.take(askNumber("+49 500 000 001"), 1500)) }
}
