package com.example.integration

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/**
 * Shared Far-Gallery <-> Vault-Secure-App integration protocol contract (version 1).
 *
 * Both repositories must declare identical values. This file lives in Vault-Secure-App
 * (receiver side). Far-Gallery maintains a mirror copy with the same values.
 *
 * Contract rules:
 * - Protocol version 1. Unknown major versions fail closed.
 * - Destination folder is exactly "Far-Gallery" (hyphen).
 * - All intent values/extras treated as untrusted; validated on receipt.
 * - content:// URIs only; never file://.
 */
object FarGalleryIntegrationContract {

    const val PROTOCOL_VERSION: Int = 1

    // Intent extra keys (sent by Far-Gallery, read by Vault)
    const val EXTRA_PROTOCOL_VERSION = "com.aistudio.fargallery.extra.PROTOCOL_VERSION"
    const val EXTRA_TRANSFER_ID = "com.aistudio.fargallery.extra.TRANSFER_ID"
    const val EXTRA_SOURCE_APP = "com.aistudio.fargallery.extra.SOURCE_APP"
    const val EXTRA_DESTINATION_FOLDER = "com.aistudio.fargallery.extra.DESTINATION_FOLDER"
    const val EXTRA_IMPORT_MODE = "com.aistudio.fargallery.extra.IMPORT_MODE"
    const val EXTRA_SOURCE_ACTION = "com.aistudio.fargallery.extra.SOURCE_ACTION"
    const val EXTRA_ITEM_IDS = "com.aistudio.fargallery.extra.ITEM_IDS"

    // Expected extra values
    const val SOURCE_APP_VALUE = "com.aistudio.fargallery.mnpxqv"
    const val DESTINATION_FOLDER_VALUE = "Far-Gallery"
    const val IMPORT_MODE_VALUE = "MOVE_TO_VAULT"
    const val SOURCE_ACTION_VALUE = "DELETE_AFTER_VERIFIED_IMPORT"

    // Result extra keys (returned by Vault to Far-Gallery via setResult)
    const val RESULT_TRANSFER_ID = "com.aistudio.fargallery.result.TRANSFER_ID"
    const val RESULT_PROTOCOL_VERSION = "com.aistudio.fargallery.result.PROTOCOL_VERSION"
    const val RESULT_ITEM_RESULTS = "com.aistudio.fargallery.result.ITEM_RESULTS"

    // Per-item result bundle keys
    const val RESULT_ITEM_ID = "com.aistudio.fargallery.result.ITEM_ID"
    const val RESULT_ITEM_STATUS = "com.aistudio.fargallery.result.ITEM_STATUS"
    const val RESULT_ITEM_SHA256 = "com.aistudio.fargallery.result.SHA256"
    const val RESULT_ITEM_SIZE_BYTES = "com.aistudio.fargallery.result.SIZE_BYTES"
    const val RESULT_ITEM_ERROR_CODE = "com.aistudio.fargallery.result.ERROR_CODE"

    // Item statuses
    const val STATUS_VERIFIED = "VERIFIED"
    const val STATUS_DUPLICATE_REUSED = "DUPLICATE_REUSED"
    const val STATUS_AUTH_REQUIRED = "AUTH_REQUIRED"
    const val STATUS_DECOY_BLOCKED = "DECOY_BLOCKED"
    const val STATUS_INVALID_URI = "INVALID_URI"
    const val STATUS_READ_FAILED = "READ_FAILED"
    const val STATUS_ENCRYPTION_FAILED = "ENCRYPTION_FAILED"
    const val STATUS_VERIFY_FAILED = "VERIFY_FAILED"
    const val STATUS_DATABASE_FAILED = "DATABASE_FAILED"
    const val STATUS_UNSUPPORTED = "UNSUPPORTED"
    const val STATUS_RETRY_REQUIRED = "RETRY_REQUIRED"

    // Canonical error codes
    const val ERROR_UNSUPPORTED_PROTOCOL_VERSION = "UNSUPPORTED_PROTOCOL_VERSION"
    const val ERROR_UNEXPECTED_SOURCE_APP = "UNEXPECTED_SOURCE_APP"
    const val ERROR_INVALID_DESTINATION = "INVALID_DESTINATION"
    const val ERROR_INVALID_IMPORT_MODE = "INVALID_IMPORT_MODE"
    const val ERROR_INVALID_SOURCE_ACTION = "INVALID_SOURCE_ACTION"
    const val ERROR_EMPTY_TRANSFER = "EMPTY_TRANSFER"
    const val ERROR_DECOY_SESSION = "DECOY_SESSION_ACTIVE"
    const val ERROR_USER_CANCELLED = "USER_CANCELLED"
    const val ERROR_NON_CONTENT_URI = "NON_CONTENT_URI"

    data class ParsedProtocolIntent(
        val isProtocolIntent: Boolean,
        val isValid: Boolean,
        val protocolVersion: Int,
        val transferId: String,
        val destinationFolder: String,
        val uris: List<Uri>,
        val itemIds: List<String>,
        val mimeType: String,
        val errorStatus: String? = null,
        val errorCode: String? = null
    )

    /**
     * Parses and validates an incoming Intent against Far-Gallery protocol v1 rules.
     * Unknown major protocol versions and mismatched contract extras fail closed.
     */
    fun parseIncomingIntent(intent: Intent): ParsedProtocolIntent {
        val hasProtocolExtra = intent.hasExtra(EXTRA_PROTOCOL_VERSION) ||
            intent.hasExtra(EXTRA_TRANSFER_ID) ||
            intent.hasExtra(EXTRA_ITEM_IDS) ||
            intent.getStringExtra(EXTRA_SOURCE_APP) == SOURCE_APP_VALUE

        val uris: List<Uri> = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            )
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(
                intent,
                Intent.EXTRA_STREAM,
                Uri::class.java
            ).orEmpty()
            else -> emptyList()
        }

        val rawItemIds = intent.getStringArrayListExtra(EXTRA_ITEM_IDS).orEmpty()
        val resolvedItemIds = if (uris.isNotEmpty()) {
            uris.indices.map { idx ->
                rawItemIds.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "item_$idx"
            }
        } else {
            rawItemIds.filter { it.isNotBlank() }
        }

        val transferId = intent.getStringExtra(EXTRA_TRANSFER_ID).orEmpty().trim()
        val protocolVersion = intent.getIntExtra(EXTRA_PROTOCOL_VERSION, 0)
        val mimeType = intent.type ?: "*/*"

        if (!hasProtocolExtra) {
            return ParsedProtocolIntent(
                isProtocolIntent = false,
                isValid = false,
                protocolVersion = 0,
                transferId = "",
                destinationFolder = DESTINATION_FOLDER_VALUE,
                uris = uris,
                itemIds = emptyList(),
                mimeType = mimeType
            )
        }

        if (protocolVersion != PROTOCOL_VERSION) {
            return ParsedProtocolIntent(
                isProtocolIntent = true,
                isValid = false,
                protocolVersion = protocolVersion,
                transferId = transferId,
                destinationFolder = DESTINATION_FOLDER_VALUE,
                uris = uris,
                itemIds = resolvedItemIds,
                mimeType = mimeType,
                errorStatus = STATUS_UNSUPPORTED,
                errorCode = ERROR_UNSUPPORTED_PROTOCOL_VERSION
            )
        }

        val sourceApp = intent.getStringExtra(EXTRA_SOURCE_APP).orEmpty().trim()
        if (sourceApp != SOURCE_APP_VALUE) {
            return ParsedProtocolIntent(
                isProtocolIntent = true,
                isValid = false,
                protocolVersion = protocolVersion,
                transferId = transferId,
                destinationFolder = DESTINATION_FOLDER_VALUE,
                uris = uris,
                itemIds = resolvedItemIds,
                mimeType = mimeType,
                errorStatus = STATUS_UNSUPPORTED,
                errorCode = ERROR_UNEXPECTED_SOURCE_APP
            )
        }

        val destFolder = intent.getStringExtra(EXTRA_DESTINATION_FOLDER)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: DESTINATION_FOLDER_VALUE
        if (destFolder != DESTINATION_FOLDER_VALUE) {
            return ParsedProtocolIntent(
                isProtocolIntent = true,
                isValid = false,
                protocolVersion = protocolVersion,
                transferId = transferId,
                destinationFolder = destFolder,
                uris = uris,
                itemIds = resolvedItemIds,
                mimeType = mimeType,
                errorStatus = STATUS_UNSUPPORTED,
                errorCode = ERROR_INVALID_DESTINATION
            )
        }

        val importMode = intent.getStringExtra(EXTRA_IMPORT_MODE)?.trim()
        if (!importMode.isNullOrEmpty() && importMode != IMPORT_MODE_VALUE) {
            return ParsedProtocolIntent(
                isProtocolIntent = true,
                isValid = false,
                protocolVersion = protocolVersion,
                transferId = transferId,
                destinationFolder = destFolder,
                uris = uris,
                itemIds = resolvedItemIds,
                mimeType = mimeType,
                errorStatus = STATUS_UNSUPPORTED,
                errorCode = ERROR_INVALID_IMPORT_MODE
            )
        }

        val sourceAction = intent.getStringExtra(EXTRA_SOURCE_ACTION)?.trim()
        if (!sourceAction.isNullOrEmpty() && sourceAction != SOURCE_ACTION_VALUE) {
            return ParsedProtocolIntent(
                isProtocolIntent = true,
                isValid = false,
                protocolVersion = protocolVersion,
                transferId = transferId,
                destinationFolder = destFolder,
                uris = uris,
                itemIds = resolvedItemIds,
                mimeType = mimeType,
                errorStatus = STATUS_UNSUPPORTED,
                errorCode = ERROR_INVALID_SOURCE_ACTION
            )
        }

        if (uris.isEmpty()) {
            return ParsedProtocolIntent(
                isProtocolIntent = true,
                isValid = false,
                protocolVersion = protocolVersion,
                transferId = transferId,
                destinationFolder = destFolder,
                uris = emptyList(),
                itemIds = resolvedItemIds,
                mimeType = mimeType,
                errorStatus = STATUS_INVALID_URI,
                errorCode = ERROR_EMPTY_TRANSFER
            )
        }

        return ParsedProtocolIntent(
            isProtocolIntent = true,
            isValid = true,
            protocolVersion = protocolVersion,
            transferId = transferId,
            destinationFolder = destFolder,
            uris = uris,
            itemIds = resolvedItemIds,
            mimeType = mimeType
        )
    }

    const val VAULT_PACKAGE = "com.aistudio.simvault.pzxyvw"
    const val FAR_GALLERY_PACKAGE = "com.aistudio.fargallery.mnpxqv"
}
