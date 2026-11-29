package com.example.security

import kotlin.math.max

/**
 * GF(256) Reed-Solomon error correction for ISO/IEC 18004 QR codes
 * using primitive polynomial x^8 + x^4 + x^3 + x^2 + 1 (0x11D).
 */
internal object QrReedSolomon {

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

    fun correct(received: IntArray, ecCount: Int): Boolean {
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
        val r = aIn.copyOf()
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
}
