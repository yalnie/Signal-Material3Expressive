package org.signal.expressive.feature.accountkeys

/**
 * Port of Signal Desktop's `formatBackupKeyForDisplay` (`ts/util/formatBackupKeyForDisplay.std.ts`).
 *
 * Uppercases the key, strips whitespace, groups it in four character blocks and - when
 * [convertAmbiguousChars] is set - swaps the visually ambiguous `O` and `0` so the recovery key
 * can be read out loud safely.
 */
object AccountKeysFormatter {
    fun formatBackupKeyForDisplay(backupKey: String, convertAmbiguousChars: Boolean = true): String {
        val compact = backupKey.uppercase().filterNot { it.isWhitespace() }
        val grouped = compact.chunked(4).joinToString(" ")
        return if (convertAmbiguousChars) {
            grouped.replace('O', '#').replace('0', '=')
        } else {
            grouped
        }
    }

    /** Groups formatted keys in rows of four blocks, like the printed account keys sheet. */
    fun toPrintRows(displayKey: String): List<List<String>> =
        displayKey.split(' ').filter { it.isNotEmpty() }.chunked(4)

    /** Formats a Signal account identifier (ACI/PNI) for display, matching the Desktop screen. */
    fun formatServiceId(serviceId: String): String = serviceId.uppercase()

    /** Masked representation of a phone number, e.g. `+1 555 010 1234` -> `+1 ••• ••• 1234`. */
    fun maskPhoneNumber(phoneNumber: String): String {
        val digits = phoneNumber.filter { it.isDigit() }
        if (digits.length <= 4) return "+$digits"
        val prefix = "+${digits.first()}"
        val visibleTail = digits.takeLast(4)
        return "$prefix \u2022\u2022\u2022 \u2022\u2022\u2022 $visibleTail"
    }
}
