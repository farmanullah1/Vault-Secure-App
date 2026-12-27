package com.example.data.backup

import org.json.JSONArray
import org.json.JSONObject

internal object BackupPersonalRecordsSerializer {

    fun encode(records: List<BackupPersonalRecord>): JSONArray {
        return JSONArray().apply {
            records.forEach { rec ->
                put(JSONObject().apply {
                    put("recordType", rec.recordType)
                    put("title", rec.title)
                    put("subtitleOrHint", rec.subtitleOrHint)
                    put("tagsCsv", rec.tagsCsv)
                    if (rec.expiryEpochDay != null) put("expiryEpochDay", rec.expiryEpochDay)
                    put("isPinned", rec.isPinned)
                    put("isFavorite", rec.isFavorite)
                    put("payloadJson", rec.payloadJson)
                    if (!rec.linkedMediaUri.isNullOrBlank()) put("linkedMediaUri", rec.linkedMediaUri)
                    if (!rec.backLinkedMediaUri.isNullOrBlank()) put("backLinkedMediaUri", rec.backLinkedMediaUri)
                    put("createdAt", rec.createdAt)
                    put("updatedAt", rec.updatedAt)
                })
            }
        }
    }

    fun decode(array: JSONArray?): List<BackupPersonalRecord> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val expiryDay = if (obj.has("expiryEpochDay") && !obj.isNull("expiryEpochDay")) {
                    obj.optLong("expiryEpochDay")
                } else {
                    null
                }
                add(
                    BackupPersonalRecord(
                        recordType = obj.optString("recordType", "JOURNAL"),
                        title = obj.optString("title", ""),
                        subtitleOrHint = obj.optString("subtitleOrHint", ""),
                        tagsCsv = obj.optString("tagsCsv", ""),
                        expiryEpochDay = expiryDay,
                        isPinned = obj.optBoolean("isPinned", false),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        payloadJson = obj.optString("payloadJson", ""),
                        linkedMediaUri = obj.optString("linkedMediaUri", "").takeIf { it.isNotBlank() },
                        backLinkedMediaUri = obj.optString("backLinkedMediaUri", "").takeIf { it.isNotBlank() },
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }
}
