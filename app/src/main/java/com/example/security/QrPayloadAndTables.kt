package com.example.security

/**
 * ISO/IEC 18004 QR tables (format info, alignment patterns, v1..10 EC block specs)
 * and bit-stream segment parser (Numeric, Alphanumeric, UTF-8 Byte, ECI).
 */
internal object QrPayloadAndTables {

    enum class EcLevel(val bits: Int) {
        M(0), L(1), H(2), Q(3);
        companion object {
            fun fromBits(bits: Int): EcLevel = entries.first { it.bits == bits }
        }
    }

    data class VersionEcSpec(
        val totalCw: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int = 0,
        val g2Data: Int = 0
    )

    val FORMAT_INFO_DECODE_TABLE = intArrayOf(
        0x5412, 0x00, 0x5125, 0x01, 0x5E7C, 0x02, 0x5B4B, 0x03,
        0x45F9, 0x04, 0x40CE, 0x05, 0x4F97, 0x06, 0x4AA0, 0x07,
        0x77C4, 0x08, 0x72F3, 0x09, 0x7DAA, 0x0A, 0x789D, 0x0B,
        0x662F, 0x0C, 0x6318, 0x0D, 0x6C41, 0x0E, 0x6976, 0x0F,
        0x1689, 0x10, 0x13BE, 0x11, 0x1CE7, 0x12, 0x19D0, 0x13,
        0x0762, 0x14, 0x0255, 0x15, 0x0D0C, 0x16, 0x083B, 0x17,
        0x355F, 0x18, 0x3068, 0x19, 0x3F31, 0x1A, 0x3A06, 0x1B,
        0x24B4, 0x1C, 0x2183, 0x1D, 0x2EDA, 0x1E, 0x2BED, 0x1F
    )

    val ALIGNMENT_CENTERS = arrayOf(
        intArrayOf(),                     // v1
        intArrayOf(6, 18),                // v2
        intArrayOf(6, 22),                // v3
        intArrayOf(6, 26),                // v4
        intArrayOf(6, 30),                // v5
        intArrayOf(6, 34),                // v6
        intArrayOf(6, 22, 38),            // v7
        intArrayOf(6, 24, 42),            // v8
        intArrayOf(6, 26, 46),            // v9
        intArrayOf(6, 28, 50)             // v10
    )

    val EC_SPECS: Map<Pair<Int, EcLevel>, VersionEcSpec> = mapOf(
        (1 to EcLevel.L) to VersionEcSpec(26, 7, 1, 19),
        (1 to EcLevel.M) to VersionEcSpec(26, 10, 1, 16),
        (1 to EcLevel.Q) to VersionEcSpec(26, 13, 1, 13),
        (1 to EcLevel.H) to VersionEcSpec(26, 17, 1, 9),
        (2 to EcLevel.L) to VersionEcSpec(44, 10, 1, 34),
        (2 to EcLevel.M) to VersionEcSpec(44, 16, 1, 28),
        (2 to EcLevel.Q) to VersionEcSpec(44, 22, 1, 22),
        (2 to EcLevel.H) to VersionEcSpec(44, 28, 1, 16),
        (3 to EcLevel.L) to VersionEcSpec(70, 15, 1, 55),
        (3 to EcLevel.M) to VersionEcSpec(70, 26, 1, 44),
        (3 to EcLevel.Q) to VersionEcSpec(70, 18, 2, 17),
        (3 to EcLevel.H) to VersionEcSpec(70, 22, 2, 13),
        (4 to EcLevel.L) to VersionEcSpec(100, 20, 1, 80),
        (4 to EcLevel.M) to VersionEcSpec(100, 18, 2, 32),
        (4 to EcLevel.Q) to VersionEcSpec(100, 26, 2, 24),
        (4 to EcLevel.H) to VersionEcSpec(100, 16, 4, 9),
        (5 to EcLevel.L) to VersionEcSpec(134, 26, 1, 108),
        (5 to EcLevel.M) to VersionEcSpec(134, 24, 2, 43),
        (5 to EcLevel.Q) to VersionEcSpec(134, 18, 2, 15, 2, 16),
        (5 to EcLevel.H) to VersionEcSpec(134, 22, 2, 11, 2, 12),
        (6 to EcLevel.L) to VersionEcSpec(172, 18, 2, 68),
        (6 to EcLevel.M) to VersionEcSpec(172, 16, 4, 27),
        (6 to EcLevel.Q) to VersionEcSpec(172, 24, 4, 19),
        (6 to EcLevel.H) to VersionEcSpec(172, 28, 4, 15),
        (7 to EcLevel.L) to VersionEcSpec(196, 20, 2, 78),
        (7 to EcLevel.M) to VersionEcSpec(196, 18, 4, 31),
        (7 to EcLevel.Q) to VersionEcSpec(196, 18, 2, 14, 4, 15),
        (7 to EcLevel.H) to VersionEcSpec(196, 26, 4, 13, 1, 14),
        (8 to EcLevel.L) to VersionEcSpec(242, 24, 2, 97),
        (8 to EcLevel.M) to VersionEcSpec(242, 22, 2, 38, 2, 39),
        (8 to EcLevel.Q) to VersionEcSpec(242, 22, 4, 18, 2, 19),
        (8 to EcLevel.H) to VersionEcSpec(242, 26, 4, 14, 2, 15),
        (9 to EcLevel.L) to VersionEcSpec(292, 30, 2, 116),
        (9 to EcLevel.M) to VersionEcSpec(292, 22, 3, 36, 2, 37),
        (9 to EcLevel.Q) to VersionEcSpec(292, 20, 4, 16, 4, 17),
        (9 to EcLevel.H) to VersionEcSpec(292, 24, 4, 12, 4, 13),
        (10 to EcLevel.L) to VersionEcSpec(346, 18, 2, 68, 2, 69),
        (10 to EcLevel.M) to VersionEcSpec(346, 26, 4, 43, 1, 44),
        (10 to EcLevel.Q) to VersionEcSpec(346, 24, 6, 19, 2, 20),
        (10 to EcLevel.H) to VersionEcSpec(346, 28, 6, 15, 2, 16)
    )

    fun parseBitStream(bytes: ByteArray, version: Int): String? {
        var bitOffset = 0
        val totalBits = bytes.size * 8
        fun readBits(n: Int): Int {
            if (bitOffset + n > totalBits) return -1
            var v = 0
            repeat(n) {
                val b = (bytes[bitOffset shr 3].toInt() ushr (7 - (bitOffset and 7))) and 1
                v = (v shl 1) or b
                bitOffset++
            }
            return v
        }

        val sb = StringBuilder()
        while (bitOffset + 4 <= totalBits) {
            val mode = readBits(4)
            if (mode <= 0) break // Terminator 0000
            when (mode) {
                0b0001 -> { // Numeric
                    val lenBits = if (version <= 9) 10 else 12
                    val count = readBits(lenBits).takeIf { it >= 0 } ?: return null
                    var rem = count
                    while (rem >= 3) {
                        val v = readBits(10).takeIf { it in 0..999 } ?: return null
                        sb.append(v.toString().padStart(3, '0'))
                        rem -= 3
                    }
                    if (rem == 2) {
                        val v = readBits(7).takeIf { it in 0..99 } ?: return null
                        sb.append(v.toString().padStart(2, '0'))
                    } else if (rem == 1) {
                        val v = readBits(4).takeIf { it in 0..9 } ?: return null
                        sb.append(v.toString())
                    }
                }
                0b0010 -> { // Alphanumeric
                    val alpha = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ $%*+-./:"
                    val lenBits = if (version <= 9) 9 else 11
                    val count = readBits(lenBits).takeIf { it >= 0 } ?: return null
                    var rem = count
                    while (rem >= 2) {
                        val v = readBits(11).takeIf { it >= 0 } ?: return null
                        sb.append(alpha[v / 45]).append(alpha[v % 45])
                        rem -= 2
                    }
                    if (rem == 1) {
                        val v = readBits(6).takeIf { it in alpha.indices } ?: return null
                        sb.append(alpha[v])
                    }
                }
                0b0100 -> { // Byte (UTF-8)
                    val lenBits = if (version <= 9) 8 else 16
                    val count = readBits(lenBits).takeIf { it >= 0 } ?: return null
                    val raw = ByteArray(count) {
                        val b = readBits(8)
                        if (b < 0) return null
                        b.toByte()
                    }
                    sb.append(String(raw, Charsets.UTF_8))
                }
                0b0111 -> { // ECI assignment, skip ECI designator
                    val first = readBits(8).takeIf { it >= 0 } ?: return null
                    if ((first and 0x80) != 0) {
                        readBits(8)
                        if ((first and 0x40) != 0) readBits(8)
                    }
                }
                else -> return null
            }
        }
        return sb.toString().takeIf { it.isNotEmpty() }
    }
}
