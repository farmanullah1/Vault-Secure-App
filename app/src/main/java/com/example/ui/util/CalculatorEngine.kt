package com.example.ui.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Recursive-descent scientific & BODMAS expression evaluator + Unit Converter
 * used by CalculatorCoverScreen.
 */
object CalculatorEngine {

    private val numberFormatter = DecimalFormat("#.##########", DecimalFormatSymbols(Locale.US))

    fun evaluate(expression: String, useRadians: Boolean = false): String {
        val cleaned = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", PI.toString())
            .replace("\\s+".toRegex(), "")
        if (cleaned.isBlank()) return "0"

        return try {
            val parser = Parser(cleaned, useRadians)
            val result = parser.parseExpression()
            if (parser.pos < cleaned.length) {
                return "Error"
            }
            if (result.isNaN() || result.isInfinite()) {
                return "Error"
            }
            val normalized = if (abs(result) < 1e-12) 0.0 else result
            val longVal = normalized.toLong()
            if (abs(normalized - longVal.toDouble()) < 1e-10 && abs(normalized) < 1e15) {
                longVal.toString()
            } else {
                numberFormatter.format(normalized)
            }
        } catch (_: Exception) {
            "Error"
        }
    }

    private class Parser(
        private val input: String,
        private val useRadians: Boolean
    ) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> {
                        pos++
                        x += parseTerm()
                    }
                    '-' -> {
                        pos++
                        x -= parseTerm()
                    }
                    else -> break
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (pos < input.length) {
                when {
                    input[pos] == '*' -> {
                        pos++
                        x *= parsePower()
                    }
                    input[pos] == '/' -> {
                        pos++
                        val denom = parsePower()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x /= denom
                    }
                    input[pos] == '(' -> {
                        // Implicit multiplication like 2(3)
                        x *= parsePower()
                    }
                    else -> break
                }
            }
            return x
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            if (pos < input.length && input[pos] == '^') {
                pos++
                val exp = parsePower()
                return base.pow(exp)
            }
            return base
        }

        private fun parseUnary(): Double {
            if (pos < input.length && input[pos] == '+') {
                pos++
                return parseUnary()
            }
            if (pos < input.length && input[pos] == '-') {
                pos++
                return -parseUnary()
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (pos < input.length && input[pos] == '%') {
                pos++
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end")

            if (input[pos] == '(') {
                pos++
                val inner = parseExpression()
                if (pos < input.length && input[pos] == ')') {
                    pos++
                }
                return inner
            }

            if (input[pos] == '√') {
                pos++
                val operand = if (pos < input.length && input[pos] == '(') {
                    parsePrimary()
                } else {
                    parseUnary()
                }
                if (operand < 0) throw ArithmeticException("Negative sqrt")
                return sqrt(operand)
            }

            // Function names: sin, cos, tan, ln, log, sqrt
            if (input[pos].isLetter()) {
                val start = pos
                while (pos < input.length && input[pos].isLetter()) {
                    pos++
                }
                val name = input.substring(start, pos).lowercase(Locale.US)
                if (name == "e") return kotlin.math.E
                val arg = parsePrimary()
                val angle = if (useRadians) arg else Math.toRadians(arg)
                return when (name) {
                    "sin" -> sin(angle)
                    "cos" -> cos(angle)
                    "tan" -> tan(angle)
                    "ln" -> {
                        if (arg <= 0.0) throw ArithmeticException("Domain")
                        ln(arg)
                    }
                    "log" -> {
                        if (arg <= 0.0) throw ArithmeticException("Domain")
                        log10(arg)
                    }
                    "sqrt" -> {
                        if (arg < 0.0) throw ArithmeticException("Domain")
                        sqrt(arg)
                    }
                    else -> throw IllegalArgumentException("Unknown function: $name")
                }
            }

            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Expected number at $pos")
            return input.substring(start, pos).toDouble()
        }
    }

    enum class UnitCategory(val label: String, val units: List<UnitDef>) {
        LENGTH(
            "Length",
            listOf(
                UnitDef("m", "Meters", 1.0),
                UnitDef("km", "Kilometers", 1000.0),
                UnitDef("cm", "Centimeters", 0.01),
                UnitDef("mi", "Miles", 1609.344),
                UnitDef("ft", "Feet", 0.3048),
                UnitDef("in", "Inches", 0.0254)
            )
        ),
        WEIGHT(
            "Weight",
            listOf(
                UnitDef("kg", "Kilograms", 1.0),
                UnitDef("g", "Grams", 0.001),
                UnitDef("lb", "Pounds", 0.45359237),
                UnitDef("oz", "Ounces", 0.0283495231)
            )
        ),
        TEMPERATURE(
            "Temp",
            listOf(
                UnitDef("°C", "Celsius", 1.0),
                UnitDef("°F", "Fahrenheit", 1.0),
                UnitDef("K", "Kelvin", 1.0)
            )
        ),
        DATA(
            "Data",
            listOf(
                UnitDef("MB", "Megabytes", 1.0),
                UnitDef("GB", "Gigabytes", 1024.0),
                UnitDef("TB", "Terabytes", 1048576.0),
                UnitDef("KB", "Kilobytes", 1.0 / 1024.0)
            )
        )
    }

    data class UnitDef(val symbol: String, val name: String, val toBaseFactor: Double)

    fun convertUnit(
        category: UnitCategory,
        value: Double,
        from: UnitDef,
        to: UnitDef
    ): String {
        val converted = if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (from.symbol) {
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            when (to.symbol) {
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        } else {
            val base = value * from.toBaseFactor
            base / to.toBaseFactor
        }
        return numberFormatter.format(if (abs(converted) < 1e-12) 0.0 else converted)
    }
}
