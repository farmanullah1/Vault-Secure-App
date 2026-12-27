package com.example.ui.screens.pdf

import android.content.Context
import com.example.security.MasterVaultCipher
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SavedStampPreset(
    val id: String,
    val label: String,
    val colorArgb: Long,
    val sizeNorm: Float
)

/**
 * Encrypted local persistence for reusable custom PDF text stamps (up to [MAX_PRESETS]).
 * Sealed with [MasterVaultCipher] so custom stamp labels never sit in plaintext on disk.
 */
class PdfSavedStampPresetStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun savePreset(
        label: String,
        colorArgb: Long,
        sizeNorm: Float
    ): SavedStampPreset? {
        val clean = label.trim().take(80)
        if (clean.isEmpty()) return null
        val existing = loadPresets().filterNot { it.label.equals(clean, ignoreCase = true) }
        val entry = SavedStampPreset(
            id = UUID.randomUUID().toString(),
            label = clean,
            colorArgb = colorArgb,
            sizeNorm = sizeNorm.coerceIn(0.016f, 0.08f)
        )
        val updated = (listOf(entry) + existing).take(MAX_PRESETS)
        persistList(updated)
        return entry
    }

    fun loadPresets(): List<SavedStampPreset> {
        val raw = prefs.getString(KEY_PRESETS_V1, null) ?: return emptyList()
        val unsealed = runCatching { MasterVaultCipher.unsealText(raw) }.getOrNull() ?: return emptyList()
        return runCatching {
            val arr = JSONArray(unsealed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").ifBlank { continue }
                    val label = obj.optString("label", "").trim().ifBlank { continue }
                    val color = obj.optLong("colorArgb", 0xFF111827L)
                    val size = obj.optDouble("sizeNorm", 0.034).toFloat().coerceIn(0.016f, 0.08f)
                    add(SavedStampPreset(id = id, label = label, colorArgb = color, sizeNorm = size))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun deletePreset(id: String) {
        val remaining = loadPresets().filterNot { it.id == id }
        persistList(remaining)
    }

    fun clearAll() {
        prefs.edit().remove(KEY_PRESETS_V1).apply()
    }

    private fun persistList(entries: List<SavedStampPreset>) {
        val arr = JSONArray().apply {
            entries.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("label", e.label)
                    put("colorArgb", e.colorArgb)
                    put("sizeNorm", e.sizeNorm.toDouble())
                })
            }
        }
        val sealed = MasterVaultCipher.sealText(arr.toString())
        prefs.edit().putString(KEY_PRESETS_V1, sealed).apply()
    }

    companion object {
        private const val PREFS_NAME = "vault_pdf_stamp_presets_prefs"
        private const val KEY_PRESETS_V1 = "sealed_stamp_presets_v1"
        const val MAX_PRESETS = 8
    }
}
