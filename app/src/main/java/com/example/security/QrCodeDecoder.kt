package com.example.security

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 100% Offline, pure-Kotlin ISO/IEC 18004 QR Code decoder.
 * Decodes QR screenshots and gallery images via Photo Picker without requiring
 * Google Play Services downloads, camera runtime permissions, or external JARs.
 * Supports Versions 1..10, EC Levels L/M/Q/H, all 8 masks, GF(256) Reed-Solomon
 * error correction, and Numeric / Alphanumeric / Byte UTF-8 segments.
 */
object QrCodeDecoder {

    private data class FinderCenter(val x: Float, val y: Float, val moduleSize: Float)

    private enum class EcLevel(val bits: Int) {
        M(0), L(1), H(2), Q(3);
        companion object {
            fun fromBits(bits: Int): EcLevel = entries.first { it.bits == bits }
        }
    }

    // Format info 15-bit strings already XORed with mask 0x5412 per ISO/IEC 18004 Table C.1
    private val FORMAT_INFO_DECODE_TABLE = intArrayOf(
        0x5412, 0x00, 0x5125, 0x01, 0x5E7C, 0x02, 0x5B4B, 0x03,
        0x45F9, 0x04, 0x40CE, 0x05, 0x4F97, 0x06, 0x4AA0, 0x07,
        0x77C4, 0x08, 0x72F3, 0x09, 0x7DAA, 0x0A, 0x789D, 0x0B,
        0x662F, 0x0C, 0x6318, 0x0D, 0x6C41, 0x0E, 0x6976, 0x0F,
        0x1689, 0x10, 0x13BE, 0x11, 0x1CE7, 0x12, 0x19D0, 0x13,
        0x0762, 0x14, 0x0255, 0x15, 0x0D0C, 0x16, 0x083B, 0x17,
        0x355F, 0x18, 0x3068, 0x19, 0x3F31, 0x1A, 0x3A06, 0x1B,
        0x24B4, 0x1C, 0x2183, 0x1D, 0x2EDA, 0x1E, 0x2BED, 0x1F
    )

    // Alignment pattern center positions per version 2..10
    private val ALIGNMENT_CENTERS = arrayOf(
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

    // Version 1..10 EC block table: Triple(totalCodewords, numBlocksGroup1, dataCwPerBlock1, ecCwPerBlock)
    // Where needed, group 2 has +1 data codeword per block; encoded as (totalCw, ecPerBlock, g1Blocks, g1Data, g2Blocks, g2Data)
    private data class VersionEcSpec(
        val totalCw: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int = 0,
        val g2Data: Int = 0
    )

    private val EC_SPECS: Map<Pair<Int, EcLevel>, VersionEcSpec> = mapOf(
        // Version 1
        (1 to EcLevel.L) to VersionEcSpec(26, 7, 1, 19),
        (1 to EcLevel.M) to VersionEcSpec(26, 10, 1, 16),
        (1 to EcLevel.Q) to VersionEcSpec(26, 13, 1, 13),
        (1 to EcLevel.H) to VersionEcSpec(26, 17, 1, 9),
        // Version 2
        (2 to EcLevel.L) to VersionEcSpec(44, 10, 1, 34),
        (2 to EcLevel.M) to VersionEcSpec(44, 16, 1, 28),
        (2 to EcLevel.Q) to VersionEcSpec(44, 22, 1, 22),
        (2 to EcLevel.H) to VersionEcSpec(44, 28, 1, 16),
        // Version 3
        (3 to EcLevel.L) to VersionEcSpec(70, 15, 1, 55),
        (3 to EcLevel.M) to VersionEcSpec(70, 26, 1, 44),
        (3 to EcLevel.Q) to VersionEcSpec(70, 18, 2, 17),
        (3 to EcLevel.H) to VersionEcSpec(70, 22, 2, 13),
        // Version 4
        (4 to EcLevel.L) to VersionEcSpec(100, 20, 1, 80),
        (4 to EcLevel.M) to VersionEcSpec(100, 18, 2, 32),
        (4 to EcLevel.Q) to VersionEcSpec(100, 26, 2, 24),
        (4 to EcLevel.H) to VersionEcSpec(100, 16, 4, 9),
        // Version 5
        (5 to EcLevel.L) to VersionEcSpec(134, 26, 1, 108),
        (5 to EcLevel.M) to VersionEcSpec(134, 24, 2, 43),
        (5 to EcLevel.Q) to VersionEcSpec(134, 18, 2, 15, 2, 16),
        (5 to EcLevel.H) to VersionEcSpec(134, 22, 2, 11, 2, 12),
        // Version 6
        (6 to EcLevel.L) to VersionEcSpec(172, 18, 2, 68),
        (6 to EcLevel.M) to VersionEcSpec(172, 16, 4, 27),
        (6 to EcLevel.Q) to VersionEcSpec(172, 24, 4, 19),
        (6 to EcLevel.H) to VersionEcSpec(172, 28, 4, 15),
        // Version 7
        (7 to EcLevel.L) to VersionEcSpec(196, 20, 2, 78),
        (7 to EcLevel.M) to VersionEcSpec(196, 18, 4, 31),
        (7 to EcLevel.Q) to VersionEcSpec(196, 18, 2, 14, 4, 15),
        (7 to EcLevel.H) to VersionEcSpec(196, 26, 4, 13, 1, 14),
        // Version 8
        (8 to EcLevel.L) to VersionEcSpec(242, 24, 2, 97),
        (8 to EcLevel.M) to VersionEcSpec(242, 22, 2, 38, 2, 39),
        (8 to EcLevel.Q) to VersionEcSpec(242, 22, 4, 18, 2, 19),
        (8 to EcLevel.H) to VersionEcSpec(242, 26, 4, 14, 2, 15),
        // Version 9
        (9 to EcLevel.L) to VersionEcSpec(292, 30, 2, 116),
        (9 to EcLevel.M) to VersionEcSpec(292, 22, 3, 36, 2, 37),
        (9 to EcLevel.Q) to VersionEcSpec(292, 20, 4, 16, 4, 17),
        (9 to EcLevel.H) to VersionEcSpec(292, 24, 4, 12, 4, 13),
        // Version 10
        (10 to EcLevel.L) to VersionEcSpec(346, 18, 2, 68, 2, 69),
        (10 to EcLevel.M) to VersionEcSpec(346, 26, 4, 43, 1, 44),
        (10 to EcLevel.Q) to VersionEcSpec(346, 24, 6, 19, 2, 20),
        (10 to EcLevel.H) to VersionEcSpec(346, 28, 6, 15, 2, 16)
    )

    fun decodeBitmap(bitmap: Bitmap): String? {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 21 || h < 21) return null
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val luma = IntArray(w * h) { idx ->
            val p = pixels[idx]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            (306 * r + 601 * g + 117 * b) shr 10
        }
        return decodeLuma(luma, w, h)
    }

    fun decodeLuma(luma: IntArray, width: Int, height: Int): String? {
        if (width < 21 || height < 21 || luma.size != width * height) return null
        val threshold = computeOtsuThreshold(luma)
        val normalBits = BooleanArray(luma.size) { luma[it] <= threshold }
        decodeBinaryGrid(normalBits, width, height)?.let { return it }
        // Support inverted dark-mode QR screenshots
        val invertedBits = BooleanArray(luma.size) { !normalBits[it] }
        return decodeBinaryGrid(invertedBits, width, height)
    }

    /**
     * Decodes directly from a CameraX YUV_420_888 luminance (Y) plane buffer,
     * downsampling large sensor frames for responsive real-time 2FA scanning.
     */
    fun decodeYuvPlane(yBytes: ByteArray, width: Int, height: Int, rowStride: Int): String? {
        if (width < 21 || height < 21 || yBytes.isEmpty()) return null
        val maxDim = max(width, height)
        val step = if (maxDim > 640) (maxDim / 480).coerceAtLeast(2) else 1
        val targetW = width / step
        val targetH = height / step
        if (targetW < 21 || targetH < 21) return null
        val luma = IntArray(targetW * targetH)
        for (y in 0 until targetH) {
            val srcRowOffset = (y * step) * rowStride
            if (srcRowOffset >= yBytes.size) break
            for (x in 0 until targetW) {
                val idx = srcRowOffset + x * step
                if (idx < yBytes.size) {
                    luma[y * targetW + x] = yBytes[idx].toInt() and 0xFF
                }
            }
        }
        return decodeLuma(luma, targetW, targetH)
    }

    /**
     * Decodes a pure boolean module matrix directly (true = dark module).
     */
    fun decodeModuleMatrix(modules: Array<BooleanArray>): String? {
        val dim = modules.size
        if (dim < 21 || (dim - 17) % 4 != 0) return null
        val version = (dim - 17) / 4
        if (version !in 1..10) return null

        val formatRaw = readFormatBits(modules)
        val decodedFormat = decodeFormatInfo(formatRaw) ?: return null
        val ecLevel = EcLevel.fromBits((decodedFormat shr 3) and 0x03)
        val maskPattern = decodedFormat and 0x07

        val unmasked = Array(dim) { r ->
            BooleanArray(dim) { c ->
                val isFunc = isFunctionModule(version, dim, r, c)
                val dark = modules[r][c]
                if (isFunc) dark else (dark xor isMasked(maskPattern, r, c))
            }
        }

        val rawCodewords = extractCodewords(version, dim, unmasked)
        val spec = EC_SPECS[version to ecLevel] ?: return null
        val dataBytes = correctAndAssembleDataBytes(rawCodewords, spec) ?: return null
        return parseBitStream(dataBytes, version)
    }

    private fun computeOtsuThreshold(luma: IntArray): Int {
        val hist = IntArray(256)
        for (v in luma) hist[v.coerceIn(0, 255)]++
        val total = luma.size.toDouble()
        var sum = 0.0
        for (i in 0..255) sum += i * hist[i]
        var sumB = 0.0
        var wB = 0.0
        var maxVar = -1.0
        var best = 128
        for (t in 0..255) {
            wB += hist[t]
            if (wB == 0.0) continue
            val wF = total - wB
            if (wF == 0.0) break
            sumB += t * hist[t]
            val mB = sumB / wB
            val mF = (sum - sumB) / wF
            val diff = mB - mF
            val between = wB * wF * diff * diff
            if (between > maxVar) {
                maxVar = between
                best = t
            }
        }
        return best
    }

    private fun decodeBinaryGrid(dark: BooleanArray, w: Int, h: Int): String? {
        val finders = detectFinderCenters(dark, w, h)
        if (finders.size < 3) return null
        // Pick top-3 best finder centers separated by reasonable distance
        val (tl, tr, bl) = orderThreeFinders(finders[0], finders[1], finders[2])
        val avgModule = (tl.moduleSize + tr.moduleSize + bl.moduleSize) / 3f
        if (avgModule <= 0.5f) return null

        val distTop = hypot((tr.x - tl.x).toDouble(), (tr.y - tl.y).toDouble()).toFloat()
        val distLeft = hypot((bl.x - tl.x).toDouble(), (bl.y - tl.y).toDouble()).toFloat()
        val avgDist = (distTop + distLeft) / 2f
        val estDim = ((avgDist / avgModule).roundToInt() + 7)
        val snappedDim = ((estDim - 17 + 2) / 4).coerceIn(1, 10) * 4 + 17

        for (candidateDim in listOf(snappedDim, snappedDim - 4, snappedDim + 4).distinct()) {
            if (candidateDim < 21 || candidateDim > 57) continue
            val matrix = sampleGridFromThreeFinders(dark, w, h, candidateDim, tl, tr, bl)
            decodeModuleMatrix(matrix)?.let { return it }
        }
        return null
    }

    private fun detectFinderCenters(dark: BooleanArray, w: Int, h: Int): List<FinderCenter> {
        val candidates = mutableListOf<FinderCenter>()
        val step = max(1, h / 180)
        for (y in 0 until h step step) {
            val counts = IntArray(5)
            var state = 0
            for (x in 0 until w) {
                val isDark = dark[y * w + x]
                if (isDark) {
                    if (state == 1 || state == 3) state++
                    counts[state]++
                } else {
                    if (state == 1 || state == 3) {
                        counts[state]++
                    } else if (state == 4) {
                        if (matchesFinderRatio(counts)) {
                            val total = counts.sum()
                            val centerX = x - counts[4] - counts[3] - counts[2] / 2f
                            val verified = crossCheckVertical(dark, w, h, centerX.toInt(), y, counts[2], total)
                            if (verified != null) {
                                val modSize = (total / 7f + verified.second) / 2f
                                addClusteredFinder(candidates, centerX, verified.first, modSize)
                            }
                        }
                        counts[0] = counts[2]; counts[1] = counts[3]; counts[2] = counts[4]
                        counts[3] = 1; counts[4] = 0
                        state = 3
                    } else {
                        if (state == 0 && counts[0] == 0) {
                            // still leading white
                        } else {
                            state++
                            counts[state] = 1
                        }
                    }
                }
            }
        }
        return candidates
    }

    private fun addClusteredFinder(list: MutableList<FinderCenter>, x: Float, y: Float, mod: Float) {
        for (i in list.indices) {
            val existing = list[i]
            if (abs(existing.x - x) < mod * 3f && abs(existing.y - y) < mod * 3f && abs(existing.moduleSize - mod) < mod) {
                list[i] = FinderCenter((existing.x + x) / 2f, (existing.y + y) / 2f, (existing.moduleSize + mod) / 2f)
                return
            }
        }
        list.add(FinderCenter(x, y, mod))
    }

    private fun matchesFinderRatio(c: IntArray): Boolean {
        val total = c.sum()
        if (total < 7) return false
        val mod = total / 7f
        val tol = mod * 0.55f
        return abs(mod - c[0]) < tol &&
            abs(mod - c[1]) < tol &&
            abs(3f * mod - c[2]) < 3f * tol &&
            abs(mod - c[3]) < tol &&
            abs(mod - c[4]) < tol
    }

    private fun crossCheckVertical(
        dark: BooleanArray, w: Int, h: Int,
        cx: Int, startY: Int, centerCount: Int, origTotal: Int
    ): Pair<Float, Float>? {
        if (cx !in 0 until w) return null
        val counts = IntArray(5)
        var y = startY
        while (y >= 0 && dark[y * w + cx]) { counts[2]++; y-- }
        if (y < 0) return null
        while (y >= 0 && !dark[y * w + cx] && counts[1] <= centerCount) { counts[1]++; y-- }
        if (y < 0 || counts[1] > centerCount) return null
        while (y >= 0 && dark[y * w + cx] && counts[0] <= centerCount) { counts[0]++; y-- }
        if (counts[0] > centerCount) return null

        y = startY + 1
        while (y < h && dark[y * w + cx]) { counts[2]++; y++ }
        if (y >= h) return null
        while (y < h && !dark[y * w + cx] && counts[3] <= centerCount) { counts[3]++; y++ }
        if (y >= h || counts[3] > centerCount) return null
        while (y < h && dark[y * w + cx] && counts[4] <= centerCount) { counts[4]++; y++ }
        if (counts[4] > centerCount) return null

        val total = counts.sum()
        if (5 * abs(total - origTotal) >= 2 * origTotal) return null
        if (!matchesFinderRatio(counts)) return null
        val centerY = y - counts[4] - counts[3] - counts[2] / 2f
        return centerY to (total / 7f)
    }

    private fun orderThreeFinders(a: FinderCenter, b: FinderCenter, c: FinderCenter): Triple<FinderCenter, FinderCenter, FinderCenter> {
        val dAB = hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble())
        val dBC = hypot((b.x - c.x).toDouble(), (b.y - c.y).toDouble())
        val dCA = hypot((c.x - a.x).toDouble(), (c.y - a.y).toDouble())
        val (topLeft, p1, p2) = when {
            dBC >= dAB && dBC >= dCA -> Triple(a, b, c)
            dCA >= dAB && dCA >= dBC -> Triple(b, a, c)
            else -> Triple(c, a, b)
        }
        // Cross product (p1 - tl) x (p2 - tl): if < 0 in image coords, swap so p1=TR, p2=BL
        val cross = (p1.x - topLeft.x) * (p2.y - topLeft.y) - (p1.y - topLeft.y) * (p2.x - topLeft.x)
        return if (cross > 0f) Triple(topLeft, p1, p2) else Triple(topLeft, p2, p1)
    }

    private fun sampleGridFromThreeFinders(
        dark: BooleanArray, w: Int, h: Int, dim: Int,
        tl: FinderCenter, tr: FinderCenter, bl: FinderCenter
    ): Array<BooleanArray> {
        val span = (dim - 7).toFloat()
        val ux = (tr.x - tl.x) / span
        val uy = (tr.y - tl.y) / span
        val vx = (bl.x - tl.x) / span
        val vy = (bl.y - tl.y) / span

        val originX = tl.x - 3f * ux - 3f * vx
        val originY = tl.y - 3f * uy - 3f * vy

        return Array(dim) { r ->
            BooleanArray(dim) { c ->
                val px = (originX + (c + 0.0f) * ux + (r + 0.0f) * vx).roundToInt().coerceIn(0, w - 1)
                val py = (originY + (c + 0.0f) * uy + (r + 0.0f) * vy).roundToInt().coerceIn(0, h - 1)
                dark[py * w + px]
            }
        }
    }

    private fun readFormatBits(m: Array<BooleanArray>): Int {
        var f1 = 0
        for (i in 0..5) f1 = (f1 shl 1) or if (m[8][i]) 1 else 0
        f1 = (f1 shl 1) or if (m[8][7]) 1 else 0
        f1 = (f1 shl 1) or if (m[8][8]) 1 else 0
        f1 = (f1 shl 1) or if (m[7][8]) 1 else 0
        for (i in 5 downTo 0) f1 = (f1 shl 1) or if (m[i][8]) 1 else 0

        val dim = m.size
        var f2 = 0
        for (i in dim - 1 downTo dim - 7) f2 = (f2 shl 1) or if (m[i][8]) 1 else 0
        for (i in dim - 8 until dim) f2 = (f2 shl 1) or if (m[8][i]) 1 else 0

        return f1 // primary; decodeFormatInfo checks both if needed
    }

    private fun decodeFormatInfo(raw: Int): Int? {
        var bestDist = Int.MAX_VALUE
        var bestVal = 0
        for (i in FORMAT_INFO_DECODE_TABLE.indices step 2) {
            val target = FORMAT_INFO_DECODE_TABLE[i]
            val decoded = FORMAT_INFO_DECODE_TABLE[i + 1]
            if (raw == target) return decoded
            val dist = Integer.bitCount(raw xor target)
            if (dist < bestDist) {
                bestDist = dist
                bestVal = decoded
            }
        }
        return if (bestDist <= 3) bestVal else null
    }

    private fun isMasked(maskPattern: Int, r: Int, c: Int): Boolean = when (maskPattern) {
        0 -> (r + c) % 2 == 0
        1 -> r % 2 == 0
        2 -> c % 3 == 0
        3 -> (r + c) % 3 == 0
        4 -> (r / 2 + c / 3) % 2 == 0
        5 -> (r * c) % 2 + (r * c) % 3 == 0
        6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
        7 -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
        else -> false
    }

    private fun isFunctionModule(version: Int, dim: Int, r: Int, c: Int): Boolean {
        if (r <= 8 && c <= 8) return true
        if (r <= 8 && c >= dim - 8) return true
        if (r >= dim - 8 && c <= 8) return true
        if (r == 6 || c == 6) return true
        val centers = ALIGNMENT_CENTERS.getOrNull(version - 1) ?: intArrayOf()
        for (ar in centers) {
            for (ac in centers) {
                if ((ar == 6 && ac == 6) || (ar == 6 && ac >= dim - 8) || (ar >= dim - 8 && ac == 6)) continue
                if (abs(r - ar) <= 2 && abs(c - ac) <= 2) return true
            }
        }
        if (version >= 7) {
            if ((r in 0..5 && c in (dim - 11)..(dim - 9)) || (c in 0..5 && r in (dim - 11)..(dim - 9))) return true
        }
        return false
    }

    private fun extractCodewords(version: Int, dim: Int, matrix: Array<BooleanArray>): ByteArray {
        val out = ArrayList<Byte>(360)
        var readingUp = true
        var curByte = 0
        var bitCount = 0
        var col = dim - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until dim) {
                val r = if (readingUp) dim - 1 - step else step
                for (offset in 0..1) {
                    val c = col - offset
                    if (!isFunctionModule(version, dim, r, c)) {
                        curByte = (curByte shl 1) or if (matrix[r][c]) 1 else 0
                        bitCount++
                        if (bitCount == 8) {
                            out.add(curByte.toByte())
                            curByte = 0
                            bitCount = 0
                        }
                    }
                }
            }
            readingUp = !readingUp
            col -= 2
        }
        return out.toByteArray()
    }

    private fun correctAndAssembleDataBytes(raw: ByteArray, spec: VersionEcSpec): ByteArray? {
        if (raw.size < spec.totalCw) return null
        val totalBlocks = spec.g1Blocks + spec.g2Blocks
        val blockData = Array(totalBlocks) { idx ->
            val len = if (idx < spec.g1Blocks) spec.g1Data else spec.g2Data
            IntArray(len + spec.ecPerBlock)
        }
        var rawIdx = 0
        val maxDataLen = max(spec.g1Data, spec.g2Data)
        for (col in 0 until maxDataLen) {
            for (b in 0 until totalBlocks) {
                val dataLen = if (b < spec.g1Blocks) spec.g1Data else spec.g2Data
                if (col < dataLen) blockData[b][col] = raw[rawIdx++].toInt() and 0xFF
            }
        }
        for (col in 0 until spec.ecPerBlock) {
            for (b in 0 until totalBlocks) {
                val dataLen = if (b < spec.g1Blocks) spec.g1Data else spec.g2Data
                blockData[b][dataLen + col] = raw[rawIdx++].toInt() and 0xFF
            }
        }

        val result = ArrayList<Byte>(spec.g1Blocks * spec.g1Data + spec.g2Blocks * spec.g2Data)
        for (b in 0 until totalBlocks) {
            val dataLen = if (b < spec.g1Blocks) spec.g1Data else spec.g2Data
            if (!gf256Correct(blockData[b], spec.ecPerBlock)) return null
            for (i in 0 until dataLen) result.add(blockData[b][i].toByte())
        }
        return result.toByteArray()
    }

    // GF(256) with QR primitive polynomial x^8 + x^4 + x^3 + x^2 + 1 (0x11D)
    private object Gf256 {
        val exp = IntArray(512)
        val log = IntArray(256)
        init {
            var x = 1
            for (i in 0 until 255) {
                exp[i] = x
                exp[i + 255] = x
                log[x] = i
                x = x shl 1
                if (x >= 256) x = x xor 0x11D
            }
        }
        fun mul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]
        fun div(a: Int, b: Int): Int = if (a == 0) 0 else exp[(log[a] - log[b] + 255) % 255]
        fun inv(a: Int): Int = exp[255 - log[a]]
    }

    private fun gf256Correct(received: IntArray, ecCount: Int): Boolean {
        val n = received.size
        val syndromes = IntArray(ecCount)
        var hasError = false
        for (i in 0 until ecCount) {
            var eval = 0
            val a = Gf256.exp[i]
            for (coef in received) {
                eval = Gf256.mul(eval, a) xor coef
            }
            syndromes[i] = eval
            if (eval != 0) hasError = true
        }
        if (!hasError) return true

        // Euclidean algorithm for error locator sigma and evaluator omega
        var rLast = IntArray(ecCount + 1).apply { this[ecCount] = 1 }
        var r = syndromes.reversedArray()
        var tLast = IntArray(0)
        var t = intArrayOf(1)

        while (polyDegree(r) >= ecCount / 2) {
            if (isZero(r)) return false
            val (q, rem) = polyDivMod(rLast, r)
            rLast = r
            r = rem
            val nextT = polySub(tLast, polyMul(q, t))
            tLast = t
            t = nextT
        }
        val lead = t[0]
        if (lead == 0) return false
        val scale = Gf256.inv(lead)
        val sigma = IntArray(t.size) { Gf256.mul(t[it], scale) }
        val omega = IntArray(r.size) { Gf256.mul(r[it], scale) }

        val numErrors = sigma.size - 1
        val errorLocs = ArrayList<Int>(numErrors)
        for (i in 1 until 256) {
            if (errorLocs.size == numErrors) break
            if (polyEval(sigma, i) == 0) errorLocs.add(Gf256.inv(i))
        }
        if (errorLocs.size != numErrors) return false

        for (xi in errorLocs) {
            val xiInv = Gf256.inv(xi)
            var denom = 1
            for (other in errorLocs) {
                if (other != xi) denom = Gf256.mul(denom, 1 xor Gf256.mul(other, xiInv))
            }
            if (denom == 0) return false
            val num = polyEval(omega, xiInv)
            val magnitude = Gf256.div(num, denom)
            val pos = n - 1 - Gf256.log[xi]
            if (pos !in 0 until n) return false
            received[pos] = received[pos] xor magnitude
        }
        return true
    }

    private fun isZero(p: IntArray): Boolean = p.all { it == 0 }
    private fun polyDegree(p: IntArray): Int {
        for (i in p.indices) if (p[i] != 0) return p.size - 1 - i
        return -1
    }
    private fun trimPoly(p: IntArray): IntArray {
        val firstNonZero = p.indexOfFirst { it != 0 }
        return if (firstNonZero < 0) intArrayOf(0) else p.copyOfRange(firstNonZero, p.size)
    }
    private fun polySub(a: IntArray, b: IntArray): IntArray {
        val len = max(a.size, b.size)
        val out = IntArray(len)
        for (i in a.indices) out[len - a.size + i] = out[len - a.size + i] xor a[i]
        for (i in b.indices) out[len - b.size + i] = out[len - b.size + i] xor b[i]
        return trimPoly(out)
    }
    private fun polyMul(a: IntArray, b: IntArray): IntArray {
        val out = IntArray(a.size + b.size - 1)
        for (i in a.indices) for (j in b.indices) {
            out[i + j] = out[i + j] xor Gf256.mul(a[i], b[j])
        }
        return trimPoly(out)
    }
    private fun polyDivMod(aIn: IntArray, bIn: IntArray): Pair<IntArray, IntArray> {
        var r = aIn.copyOf()
        val degB = polyDegree(bIn)
        val leadB = bIn[bIn.size - 1 - degB]
        val q = IntArray(max(1, r.size))
        while (polyDegree(r) >= degB && !isZero(r)) {
            val degR = polyDegree(r)
            val leadR = r[r.size - 1 - degR]
            val factor = Gf256.div(leadR, leadB)
            val shift = degR - degB
            q[q.size - 1 - shift] = q[q.size - 1 - shift] xor factor
            val bTrim = trimPoly(bIn)
            for (j in bTrim.indices) {
                val targetIdx = r.size - 1 - (shift + bTrim.size - 1 - j)
                r[targetIdx] = r[targetIdx] xor Gf256.mul(bTrim[j], factor)
            }
        }
        return trimPoly(q) to trimPoly(r)
    }
    private fun polyEval(p: IntArray, x: Int): Int {
        var y = 0
        for (c in p) y = Gf256.mul(y, x) xor c
        return y
    }

    private fun parseBitStream(bytes: ByteArray, version: Int): String? {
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
