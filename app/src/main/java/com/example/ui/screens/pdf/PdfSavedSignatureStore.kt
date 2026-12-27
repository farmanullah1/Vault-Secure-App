package com.example.ui.screens.pdf

import android.content.Context
import com.example.security.MasterVaultCipher
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SavedSignatureEntry(
    val id: String,
    val label: String,
    val points: List<Pair<Float, Float>>
)

/**
 * Encrypted local persistence for reusable freehand PDF signatures (up to [MAX_SAVED_SLOTS]).
 * Coordinates are normalized in pad space (0..1) and sealed with [MasterVaultCipher]
 * before writing to SharedPreferences (zero plaintext stroke data on disk).
 */
class PdfSavedSignatureStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSignature(points: List<Pair<Float, Float>>) {
        if (points.size < 2) return
        val json = encodePoints(points).toString()
        val sealed = MasterVaultCipher.sealText(json)
        prefs.edit().putString(KEY_SAVED_SIGNATURE, sealed).apply()
    }

    fun loadSignature(): List<Pair<Float, Float>> {
        val raw = prefs.getString(KEY_SAVED_SIGNATURE, null) ?: return emptyList()
        val unsealed = runCatching { MasterVaultCipher.unsealText(raw) }.getOrNull() ?: return emptyList()
        return runCatching { decodePoints(JSONArray(unsealed)) }.getOrDefault(emptyList())
    }

    fun hasSavedSignature(): Boolean = loadSignature().size >= 2 || loadSignatures().isNotEmpty()

    fun clearSignature() {
        prefs.edit()
            .remove(KEY_SAVED_SIGNATURE)
            .remove(KEY_SAVED_SIGNATURES_V2)
            .apply()
    }

    fun saveNamedSignature(
        label: String,
        points: List<Pair<Float, Float>>
    ): SavedSignatureEntry? {
        if (points.size < 2) return null
        val cleanLabel = label.trim().ifBlank { "Signature ${loadSignatures().size + 1}" }.take(28)
        val entry = SavedSignatureEntry(
            id = UUID.randomUUID().toString(),
            label = cleanLabel,
            points = points.take(MAX_SAVED_POINTS).map { (x, y) ->
                x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f)
            }
        )
        val updated = (listOf(entry) + loadSignatures()).take(MAX_SAVED_SLOTS)
        persistNamedList(updated)
        saveSignature(entry.points)
        return entry
    }

    fun loadSignatures(): List<SavedSignatureEntry> {
        val raw = prefs.getString(KEY_SAVED_SIGNATURES_V2, null)
        if (!raw.isNullOrBlank()) {
            val unsealed = runCatching { MasterVaultCipher.unsealText(raw) }.getOrNull() ?: return emptyList()
            return runCatching {
                val arr = JSONArray(unsealed)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id", "").ifBlank { continue }
                        val label = obj.optString("label", "Signature")
                        val pts = decodePoints(obj.optJSONArray("points"))
                        if (pts.size >= 2) {
                            add(SavedSignatureEntry(id = id, label = label, points = pts))
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }
        val legacy = loadSignature()
        return if (legacy.size >= 2) {
            listOf(SavedSignatureEntry(id = "legacy", label = "Saved", points = legacy))
        } else {
            emptyList()
        }
    }

    fun deleteSignature(id: String) {
        if (id == "legacy") {
            prefs.edit().remove(KEY_SAVED_SIGNATURE).apply()
            return
        }
        val remaining = loadSignatures().filterNot { it.id == id }
        persistNamedList(remaining)
        if (remaining.isEmpty()) {
            prefs.edit().remove(KEY_SAVED_SIGNATURE).apply()
        }
    }

    private fun persistNamedList(entries: List<SavedSignatureEntry>) {
        val arr = JSONArray().apply {
            entries.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("label", e.label)
                    put("points", encodePoints(e.points))
                })
            }
        }
        val sealed = MasterVaultCipher.sealText(arr.toString())
        prefs.edit().putString(KEY_SAVED_SIGNATURES_V2, sealed).apply()
    }

    private fun encodePoints(points: List<Pair<Float, Float>>): JSONArray = JSONArray().apply {
        points.take(MAX_SAVED_POINTS).forEach { (x, y) ->
            put(JSONObject().apply {
                put("x", x.coerceIn(0f, 1f).toDouble())
                put("y", y.coerceIn(0f, 1f).toDouble())
            })
        }
    }

    private fun decodePoints(arr: JSONArray?): List<Pair<Float, Float>> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val x = obj.optDouble("x", Double.NaN)
                val y = obj.optDouble("y", Double.NaN)
                if (!x.isNaN() && !y.isNaN()) {
                    add(x.toFloat().coerceIn(0f, 1f) to y.toFloat().coerceIn(0f, 1f))
                }
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "vault_pdf_signature_prefs"
        private const val KEY_SAVED_SIGNATURE = "sealed_saved_sig_v1"
        private const val KEY_SAVED_SIGNATURES_V2 = "sealed_saved_sigs_v2"
        private const val MAX_SAVED_POINTS = 600
        const val MAX_SAVED_SLOTS = 5
    }
}
