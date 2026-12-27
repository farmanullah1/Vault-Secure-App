package com.example.data.personal

import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType

data class ParsedVCardContact(
    val fullName: String,
    val organization: String = "",
    val relationship: String = "",
    val phones: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val address: String = "",
    val notes: String = ""
)

/**
 * Pure-Kotlin offline vCard (3.0 / 4.0) parser and exporter for Private Contacts.
 * Operates solely on in-memory text or SAF-selected streams with zero READ_CONTACTS permission.
 */
object PersonalVCardCodec {

    fun parseVCards(rawText: String): List<ParsedVCardContact> {
        if (rawText.isBlank()) return emptyList()
        val unfoldedLines = unfoldLines(rawText)
        val results = mutableListOf<ParsedVCardContact>()

        var inCard = false
        var fn = ""
        var structuredName = ""
        var org = ""
        var role = ""
        val phones = mutableListOf<String>()
        val emails = mutableListOf<String>()
        var address = ""
        var note = ""

        fun resetCard() {
            fn = ""
            structuredName = ""
            org = ""
            role = ""
            phones.clear()
            emails.clear()
            address = ""
            note = ""
        }

        for (rawLine in unfoldedLines) {
            val line = rawLine.trim()
            if (line.equals("BEGIN:VCARD", ignoreCase = true)) {
                inCard = true
                resetCard()
                continue
            }
            if (line.equals("END:VCARD", ignoreCase = true)) {
                if (inCard) {
                    val resolvedName = fn.ifBlank { structuredName }.trim()
                    if (resolvedName.isNotEmpty() || phones.isNotEmpty() || emails.isNotEmpty()) {
                        results.add(
                            ParsedVCardContact(
                                fullName = resolvedName.ifBlank { phones.firstOrNull() ?: emails.first() },
                                organization = org.trim(),
                                relationship = role.trim(),
                                phones = phones.distinct(),
                                emails = emails.distinct(),
                                address = address.trim(),
                                notes = note.trim()
                            )
                        )
                    }
                }
                inCard = false
                continue
            }
            if (!inCard) continue

            val colonIdx = line.indexOf(':')
            if (colonIdx <= 0) continue
            val keyPart = line.substring(0, colonIdx).substringBefore(';').uppercase()
            val value = unescapeValue(line.substring(colonIdx + 1))

            when (keyPart) {
                "FN" -> if (value.isNotBlank()) fn = value
                "N" -> {
                    val parts = value.split(';').map { it.trim() }
                    val last = parts.getOrNull(0).orEmpty()
                    val first = parts.getOrNull(1).orEmpty()
                    val combined = listOf(first, last).filter { it.isNotEmpty() }.joinToString(" ")
                    if (combined.isNotBlank()) structuredName = combined
                }
                "ORG" -> if (value.isNotBlank()) org = value.substringBefore(';').trim()
                "TITLE", "ROLE" -> if (value.isNotBlank() && role.isBlank()) role = value
                "TEL" -> {
                    val clean = value.trim()
                    if (clean.isNotEmpty()) phones.add(clean)
                }
                "EMAIL" -> {
                    val clean = value.trim()
                    if (clean.isNotEmpty()) emails.add(clean)
                }
                "ADR" -> {
                    val joined = value.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
                    if (joined.isNotBlank()) address = joined
                }
                "NOTE" -> if (value.isNotBlank()) note = value
            }
        }
        return results
    }

    fun exportVCards(records: List<PersonalRecordEntity>): String {
        val sb = StringBuilder()
        for (record in records) {
            if (record.recordType != PersonalRecordType.CONTACT.id) continue
            val payload = runCatching { record.unsealPayload() }.getOrDefault(PersonalRecordPayload())
            sb.append(formatSingleVCard(record.title, record.subtitleOrHint, payload))
        }
        return sb.toString()
    }

    fun formatSingleVCard(
        fullName: String,
        relationship: String,
        payload: PersonalRecordPayload
    ): String {
        val cleanName = fullName.trim().ifBlank { "Private Contact" }
        val parts = cleanName.split(" ").filter { it.isNotBlank() }
        val first = parts.firstOrNull().orEmpty()
        val last = if (parts.size > 1) parts.drop(1).joinToString(" ") else ""
        return buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${escapeValue(cleanName)}")
            appendLine("N:${escapeValue(last)};${escapeValue(first)};;;")
            if (payload.organization.isNotBlank()) {
                appendLine("ORG:${escapeValue(payload.organization.trim())}")
            }
            if (relationship.isNotBlank()) {
                appendLine("TITLE:${escapeValue(relationship.trim())}")
            }
            payload.phones.forEach { phone ->
                if (phone.isNotBlank()) appendLine("TEL;TYPE=CELL:${escapeValue(phone.trim())}")
            }
            payload.emails.forEach { email ->
                if (email.isNotBlank()) appendLine("EMAIL;TYPE=INTERNET:${escapeValue(email.trim())}")
            }
            if (payload.address.isNotBlank()) {
                appendLine("ADR;TYPE=HOME:;;${escapeValue(payload.address.trim())};;;;")
            }
            if (payload.notes.isNotBlank()) {
                appendLine("NOTE:${escapeValue(payload.notes.trim())}")
            }
            appendLine("END:VCARD")
        }
    }

    private fun unfoldLines(raw: String): List<String> {
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
        val out = mutableListOf<String>()
        for (line in normalized.split('\n')) {
            if ((line.startsWith(' ') || line.startsWith('\t')) && out.isNotEmpty()) {
                out[out.lastIndex] = out.last() + line.substring(1)
            } else {
                out.add(line)
            }
        }
        return out
    }

    private fun escapeValue(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\n", "\\n")
        .replace(";", "\\;")
        .replace(",", "\\,")

    private fun unescapeValue(value: String): String = value
        .replace("\\n", "\n")
        .replace("\\N", "\n")
        .replace("\\,", ",")
        .replace("\\;", ";")
        .replace("\\\\", "\\")
}
