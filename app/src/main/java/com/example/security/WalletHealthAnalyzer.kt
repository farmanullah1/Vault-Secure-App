package com.example.security

import com.example.data.model.SecretWalletEntry
import com.example.data.model.WalletCategory

data class ReusedSecretCluster(
    val fingerprintHash: String,
    val entryIds: List<Long>,
    val entries: List<SecretWalletEntry>
)

data class WalletHealthReport(
    val totalChecked: Int,
    val scorePercent: Int,
    val weakEntries: List<SecretWalletEntry>,
    val reusedClusters: List<ReusedSecretCluster>,
    val missingTotpLogins: List<SecretWalletEntry>,
    val weakIds: Set<Long>,
    val reusedIds: Set<Long>,
    val missingTotpIds: Set<Long>
) {
    val flaggedIds: Set<Long> = weakIds + reusedIds
    val issueCount: Int = weakEntries.size + reusedClusters.size + missingTotpLogins.size
}

/**
 * Pure offline analyzer computing Secret Wallet security hygiene:
 * - Weak / pattern-predictable secrets
 * - Cross-account secret reuse clusters
 * - Logins lacking 2FA TOTP secrets
 */
object WalletHealthAnalyzer {
    private val COMMON_PATTERNS = listOf(
        "password", "123456", "qwerty", "admin", "letmein", "welcome", "111111", "abc123"
    )

    fun isPredictablePattern(secret: String): Boolean {
        val lower = secret.lowercase()
        if (COMMON_PATTERNS.any { lower.contains(it) }) return true
        // Repeated single character or simple ascending digits
        if (secret.length >= 4 && secret.toSet().size <= 2) return true
        return false
    }

    fun analyze(entries: List<SecretWalletEntry>): WalletHealthReport {
        val weakList = mutableListOf<SecretWalletEntry>()
        val weakIds = mutableSetOf<Long>()
        val missingTotp = mutableListOf<SecretWalletEntry>()
        val missingTotpIds = mutableSetOf<Long>()
        val secretGroups = linkedMapOf<String, MutableList<SecretWalletEntry>>()
        var checked = 0

        entries.forEach { entry ->
            val cat = WalletCategory.fromId(entry.category)
            val payload = runCatching { entry.unsealPayload() }.getOrNull() ?: return@forEach
            if (cat == WalletCategory.LOGIN || cat == WalletCategory.WIFI) {
                checked++
                val secret = payload.primarySecret.trim()
                if (secret.isNotEmpty()) {
                    val strength = SecretWalletCrypto.evaluateStrength(secret)
                    if (strength == PasswordStrength.WEAK || isPredictablePattern(secret)) {
                        weakList.add(entry)
                        weakIds.add(entry.id)
                    }
                    secretGroups.getOrPut(secret) { mutableListOf() }.add(entry)
                }
                if (cat == WalletCategory.LOGIN && payload.totpSecret.isBlank()) {
                    missingTotp.add(entry)
                    missingTotpIds.add(entry.id)
                }
            }
        }

        val clusters = secretGroups.entries
            .filter { it.value.size > 1 }
            .mapIndexed { idx, (_, group) ->
                ReusedSecretCluster(
                    fingerprintHash = "cluster_${idx + 1}_${group.size}",
                    entryIds = group.map { it.id },
                    entries = group
                )
            }
        val reusedIds = clusters.flatMap { it.entryIds }.toSet()

        val score = if (checked == 0) {
            100
        } else {
            val penaltyWeak = weakIds.size * 18
            val penaltyReused = reusedIds.size * 14
            val penaltyTotp = missingTotpIds.size * 5
            (100 - penaltyWeak - penaltyReused - penaltyTotp).coerceIn(0, 100)
        }

        return WalletHealthReport(
            totalChecked = checked,
            scorePercent = score,
            weakEntries = weakList,
            reusedClusters = clusters,
            missingTotpLogins = missingTotp,
            weakIds = weakIds,
            reusedIds = reusedIds,
            missingTotpIds = missingTotpIds
        )
    }
}
