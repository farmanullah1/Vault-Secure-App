package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.security.SecretWalletCrypto
import org.json.JSONObject

enum class WalletCategory(val id: String, val label: String) {
    LOGIN("LOGIN", "Logins"),
    CARD("CARD", "Cards & IDs"),
    WIFI("WIFI", "Wi-Fi Keys"),
    SECRET_NOTE("SECRET_NOTE", "Recovery Keys");

    companion object {
        fun fromId(id: String?): WalletCategory {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: LOGIN
        }
    }
}

data class SecretWalletPayload(
    val primarySecret: String = "",   // Password, Card Number, Wi-Fi Passphrase, or Seed/Recovery Phrase
    val secondarySecret: String = "", // CVV / PIN / Bank Code
    val expiryOrMeta: String = "",    // MM/YY, Wi-Fi Security, or 2FA Backup
    val websiteOrIssuer: String = "", // URL or Bank/Network Name
    val notes: String = "",
    val totpSecret: String = ""       // Base32 secret or otpauth:// URI for live 2FA codes
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            put("primarySecret", primarySecret)
            put("secondarySecret", secondarySecret)
            put("expiryOrMeta", expiryOrMeta)
            put("websiteOrIssuer", websiteOrIssuer)
            put("notes", notes)
            if (totpSecret.isNotBlank()) {
                put("totpSecret", totpSecret)
            }
        }.toString()
    }

    companion object {
        fun fromJsonString(json: String): SecretWalletPayload {
            if (json.isBlank()) return SecretWalletPayload()
            return try {
                val obj = JSONObject(json)
                SecretWalletPayload(
                    primarySecret = obj.optString("primarySecret", ""),
                    secondarySecret = obj.optString("secondarySecret", ""),
                    expiryOrMeta = obj.optString("expiryOrMeta", ""),
                    websiteOrIssuer = obj.optString("websiteOrIssuer", ""),
                    notes = obj.optString("notes", ""),
                    totpSecret = obj.optString("totpSecret", "")
                )
            } catch (_: Exception) {
                SecretWalletPayload(notes = json)
            }
        }
    }
}

@Entity(tableName = "secret_wallet")
data class SecretWalletEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val category: String = WalletCategory.LOGIN.id,
    val usernameOrHint: String = "",
    val encryptedPayload: String = "",
    val isFavorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun unsealPayload(): SecretWalletPayload {
        val rawJson = SecretWalletCrypto.unseal(encryptedPayload)
        return SecretWalletPayload.fromJsonString(rawJson)
    }

    companion object {
        fun createSealed(
            id: Long = 0,
            title: String,
            category: WalletCategory,
            usernameOrHint: String,
            payload: SecretWalletPayload,
            isFavorite: Boolean = false
        ): SecretWalletEntry {
            return SecretWalletEntry(
                id = id,
                title = title.trim(),
                category = category.id,
                usernameOrHint = usernameOrHint.trim(),
                encryptedPayload = SecretWalletCrypto.seal(payload.toJsonString()),
                isFavorite = isFavorite,
                updatedAt = System.currentTimeMillis()
            )
        }
    }
}
