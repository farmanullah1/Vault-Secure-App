package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.security.SecretWalletCrypto
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

enum class PersonalRecordType(val id: String, val label: String) {
    JOURNAL("JOURNAL", "Journal"),
    ID_CARD("ID_CARD", "ID Cards"),
    CONTACT("CONTACT", "Contacts");

    companion object {
        fun fromId(id: String?): PersonalRecordType {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: JOURNAL
        }
    }
}

enum class IdCardKind(val id: String, val label: String) {
    NATIONAL_ID("NATIONAL_ID", "National ID"),
    PASSPORT("PASSPORT", "Passport"),
    DRIVERS_LICENSE("DRIVERS_LICENSE", "Driver's License"),
    INSURANCE("INSURANCE", "Insurance"),
    CUSTOM("CUSTOM", "Other ID");

    companion object {
        fun fromId(id: String?): IdCardKind {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: NATIONAL_ID
        }
    }
}

enum class ExpiryStatus {
    NO_EXPIRY,
    VALID,
    EXPIRING_SOON,
    EXPIRED
}

data class JournalChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isDone: Boolean = false
)

data class PersonalRecordExpirySummary(
    val expiredCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val validCount: Int = 0,
    val nextExpiryDays: Long? = null
) {
    val attentionCount: Int get() = expiredCount + expiringSoonCount
}

object PersonalRecordExpiryEvaluator {
    const val DEFAULT_WARNING_WINDOW_DAYS = 60L

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    fun daysUntilExpiry(expiryEpochDay: Long?, todayEpochDay: Long = todayEpochDay()): Long? {
        return expiryEpochDay?.let { it - todayEpochDay }
    }

    fun evaluate(
        expiryEpochDay: Long?,
        todayEpochDay: Long = todayEpochDay(),
        warningWindowDays: Long = DEFAULT_WARNING_WINDOW_DAYS
    ): ExpiryStatus {
        val delta = daysUntilExpiry(expiryEpochDay, todayEpochDay) ?: return ExpiryStatus.NO_EXPIRY
        return when {
            delta < 0L -> ExpiryStatus.EXPIRED
            delta <= warningWindowDays -> ExpiryStatus.EXPIRING_SOON
            else -> ExpiryStatus.VALID
        }
    }

    fun summarize(
        records: List<PersonalRecordEntity>,
        todayEpochDay: Long = todayEpochDay(),
        warningWindowDays: Long = DEFAULT_WARNING_WINDOW_DAYS
    ): PersonalRecordExpirySummary {
        var expired = 0
        var soon = 0
        var valid = 0
        var nearestDelta: Long? = null
        for (record in records) {
            if (record.recordType != PersonalRecordType.ID_CARD.id) continue
            val delta = daysUntilExpiry(record.expiryEpochDay, todayEpochDay)
            if (delta != null) {
                if (nearestDelta == null || delta < nearestDelta) {
                    nearestDelta = delta
                }
            }
            when (evaluate(record.expiryEpochDay, todayEpochDay, warningWindowDays)) {
                ExpiryStatus.EXPIRED -> expired++
                ExpiryStatus.EXPIRING_SOON -> soon++
                ExpiryStatus.VALID -> valid++
                ExpiryStatus.NO_EXPIRY -> Unit
            }
        }
        return PersonalRecordExpirySummary(
            expiredCount = expired,
            expiringSoonCount = soon,
            validCount = valid,
            nextExpiryDays = nearestDelta
        )
    }
}

data class PersonalRecordPayload(
    val notes: String = "",
    val journalBody: String = "",
    val mood: String = "",
    val checklist: List<JournalChecklistItem> = emptyList(),
    val idKind: String = IdCardKind.NATIONAL_ID.id,
    val documentNumber: String = "",
    val holderName: String = "",
    val issuer: String = "",
    val issueEpochDay: Long? = null,
    val phones: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val address: String = "",
    val organization: String = "",
    val backMediaId: Long? = null
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            if (notes.isNotEmpty()) put("notes", notes)
            if (journalBody.isNotEmpty()) put("journalBody", journalBody)
            if (mood.isNotEmpty()) put("mood", mood)
            if (checklist.isNotEmpty()) {
                put("checklist", JSONArray().apply {
                    checklist.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("isDone", item.isDone)
                        })
                    }
                })
            }
            if (idKind.isNotEmpty()) put("idKind", idKind)
            if (documentNumber.isNotEmpty()) put("documentNumber", documentNumber)
            if (holderName.isNotEmpty()) put("holderName", holderName)
            if (issuer.isNotEmpty()) put("issuer", issuer)
            if (issueEpochDay != null) put("issueEpochDay", issueEpochDay)
            if (phones.isNotEmpty()) put("phones", JSONArray().apply { phones.forEach { put(it) } })
            if (emails.isNotEmpty()) put("emails", JSONArray().apply { emails.forEach { put(it) } })
            if (address.isNotEmpty()) put("address", address)
            if (organization.isNotEmpty()) put("organization", organization)
            if (backMediaId != null) put("backMediaId", backMediaId)
        }.toString()
    }

    companion object {
        fun fromJsonString(json: String): PersonalRecordPayload {
            if (json.isBlank()) return PersonalRecordPayload()
            return try {
                val obj = JSONObject(json)
                val checklistArr = obj.optJSONArray("checklist")
                val checklist = buildList {
                    if (checklistArr != null) {
                        for (i in 0 until checklistArr.length()) {
                            val item = checklistArr.optJSONObject(i) ?: continue
                            val txt = item.optString("text", "")
                            if (txt.isNotBlank()) {
                                add(
                                    JournalChecklistItem(
                                        id = item.optString("id", UUID.randomUUID().toString()),
                                        text = txt,
                                        isDone = item.optBoolean("isDone", false)
                                    )
                                )
                            }
                        }
                    }
                }
                val phones = obj.optStringList("phones")
                val emails = obj.optStringList("emails")
                val issueDay = if (obj.has("issueEpochDay") && !obj.isNull("issueEpochDay")) {
                    obj.optLong("issueEpochDay")
                } else {
                    null
                }
                val backId = if (obj.has("backMediaId") && !obj.isNull("backMediaId")) {
                    obj.optLong("backMediaId").takeIf { it > 0L }
                } else {
                    null
                }
                PersonalRecordPayload(
                    notes = obj.optString("notes", ""),
                    journalBody = obj.optString("journalBody", ""),
                    mood = obj.optString("mood", ""),
                    checklist = checklist,
                    idKind = obj.optString("idKind", IdCardKind.NATIONAL_ID.id),
                    documentNumber = obj.optString("documentNumber", ""),
                    holderName = obj.optString("holderName", ""),
                    issuer = obj.optString("issuer", ""),
                    issueEpochDay = issueDay,
                    phones = phones,
                    emails = emails,
                    address = obj.optString("address", ""),
                    organization = obj.optString("organization", ""),
                    backMediaId = backId
                )
            } catch (_: Exception) {
                PersonalRecordPayload(notes = json)
            }
        }

        private fun JSONObject.optStringList(key: String): List<String> {
            val arr = optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }
    }
}

@Entity(
    tableName = "personal_records",
    indices = [
        Index(value = ["recordType"]),
        Index(value = ["expiryEpochDay"]),
        Index(value = ["updatedAt"])
    ]
)
data class PersonalRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recordType: String = PersonalRecordType.JOURNAL.id,
    val title: String,
    val subtitleOrHint: String = "",
    val tagsCsv: String = "",
    val expiryEpochDay: Long? = null,
    val linkedMediaId: Long? = null,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val sealedPayload: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun unsealPayload(): PersonalRecordPayload {
        if (sealedPayload.isBlank()) return PersonalRecordPayload()
        val rawJson = SecretWalletCrypto.unseal(sealedPayload)
        return PersonalRecordPayload.fromJsonString(rawJson)
    }

    companion object {
        fun createSealed(
            id: Long = 0,
            recordType: PersonalRecordType,
            title: String,
            subtitleOrHint: String = "",
            tagsCsv: String = "",
            expiryEpochDay: Long? = null,
            linkedMediaId: Long? = null,
            isPinned: Boolean = false,
            isFavorite: Boolean = false,
            payload: PersonalRecordPayload,
            createdAt: Long = System.currentTimeMillis(),
            updatedAt: Long = System.currentTimeMillis()
        ): PersonalRecordEntity {
            return PersonalRecordEntity(
                id = id,
                recordType = recordType.id,
                title = title.trim(),
                subtitleOrHint = subtitleOrHint.trim(),
                tagsCsv = tagsCsv.trim(),
                expiryEpochDay = expiryEpochDay,
                linkedMediaId = linkedMediaId,
                isPinned = isPinned,
                isFavorite = isFavorite,
                sealedPayload = SecretWalletCrypto.seal(payload.toJsonString()),
                createdAt = createdAt,
                updatedAt = updatedAt
            )
        }
    }
}
