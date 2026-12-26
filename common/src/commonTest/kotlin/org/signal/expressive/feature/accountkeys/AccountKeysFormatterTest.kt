package org.signal.expressive.feature.accountkeys

import kotlin.test.Test
import kotlin.test.assertEquals

class AccountKeysFormatterTest {
    @Test
    fun formatsBackupKeyLikeSignalDesktop() {
        assertEquals(
            "ABCD EFGH IJKL MN#P",
            AccountKeysFormatter.formatBackupKeyForDisplay("abcd efgh ijkl mnop")
        )
    }

    @Test
    fun canKeepAmbiguousCharacters() {
        assertEquals(
            "O0OO 0011",
            AccountKeysFormatter.formatBackupKeyForDisplay("o0oo0011", convertAmbiguousChars = false)
        )
    }

    @Test
    fun groupsPrintRowsByFourBlocks() {
        val display = AccountKeysFormatter.formatBackupKeyForDisplay("abcdefghijklmnopqrstuvwx")
        assertEquals(
            listOf(listOf("ABCD", "EFGH", "IJKL", "MN#P"), listOf("QRST", "UVWX")),
            AccountKeysFormatter.toPrintRows(display)
        )
    }

    @Test
    fun formatsServiceIdsAndMasksPhoneNumbers() {
        assertEquals("8F3C-2B7A", AccountKeysFormatter.formatServiceId("8f3c-2b7a"))
        assertEquals("+1 \u2022\u2022\u2022 \u2022\u2022\u2022 1234", AccountKeysFormatter.maskPhoneNumber("+1 555 010 1234"))
    }
}
