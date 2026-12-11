package com.kurrency.app.engine

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class KeypadKey(val symbol: String) {
    CLEAR("C"),
    BACKSPACE("⌫"),
    PERCENT("%"),
    DIVIDE("/"),
    SEVEN("7"),
    EIGHT("8"),
    NINE("9"),
    MULTIPLY("*"),
    FOUR("4"),
    FIVE("5"),
    SIX("6"),
    MINUS("-"),
    ONE("1"),
    TWO("2"),
    THREE("3"),
    PLUS("+"),
    SWAP("⇅"),
    ZERO("0"),
    DOT("."),
    EQUALS("=")
}

data class CurrencyRowUi(
    val index: Int,
    val code: String,
    val displayValue: String,
    val rawNumericValue: Double,
    val isActive: Boolean,
    val hasOwnRate: Boolean
)

class ConverterEngine(
    initialCurrencies: List<String>,
    initialActiveIndex: Int = 0,
    initialInput: String = "1",
    private var rates: Map<String, Double> = mapOf("USD" to 1.0),
    private var ownRates: Map<String, Double> = emptyMap()
) {
    companion object {
        const val MAX_INPUT_LENGTH = 15
        private val OPERATORS = setOf("+", "-", "*", "/")

        fun formatNumber(value: Double, groupThousands: Boolean = true): String {
            if (!value.isFinite()) return "0"
            if (abs(value) < 1e-12) return "0"

            val absVal = abs(value)
            val pattern = when {
                absVal >= 1.0 -> if (groupThousands) "#,##0.##" else "0.##"
                absVal >= 0.01 -> "0.####"
                absVal >= 0.0001 -> "0.######"
                else -> "0.########"
            }
            val symbols = DecimalFormatSymbols(Locale.US)
            val df = DecimalFormat(pattern, symbols).apply {
                roundingMode = RoundingMode.HALF_UP
            }
            val formatted = df.format(value)
            return if (formatted == "-0") "0" else formatted
        }

        fun formatEditable(value: Double): String {
            if (!value.isFinite() || abs(value) < 1e-12) return "0"
            val bd = BigDecimal.valueOf(value)
                .setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros()
            val plain = bd.toPlainString()
            return if (plain.length > MAX_INPUT_LENGTH) {
                plain.take(MAX_INPUT_LENGTH).trimEnd('.')
            } else {
                plain
            }
        }

        fun parseNumeric(text: String): Double? {
            val cleaned = text.trim()
                .replace(" ", "")
                .replace("\u00A0", "")
                .replace(",", "")
            return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
        }
    }

    private val currencies = initialCurrencies.toMutableList()
    var activeIndex: Int = initialActiveIndex.coerceIn(0, (currencies.size - 1).coerceAtLeast(0))
        private set
    var activeInput: String = initialInput.ifEmpty { "0" }
        private set
    var pendingOperator: String? = null
        private set
    private var storedOperand: Double? = null
    private var isTypingNewNumber: Boolean = false

    fun getCurrencies(): List<String> = currencies.toList()

    fun getActiveCurrencyCode(): String = currencies.getOrElse(activeIndex) { "USD" }

    fun updateRates(newRates: Map<String, Double>, newOwnRates: Map<String, Double> = ownRates) {
        rates = newRates
        ownRates = newOwnRates
    }

    fun updateOwnRates(newOwnRates: Map<String, Double>) {
        ownRates = newOwnRates
    }

    fun effectiveRate(code: String): Double? {
        val upper = code.uppercase()
        return ownRates[upper] ?: rates[upper]
    }

    fun convert(amount: Double, fromCode: String, toCode: String): Double {
        if (fromCode.equals(toCode, ignoreCase = true)) return amount
        val fromRate = effectiveRate(fromCode) ?: return 0.0
        val toRate = effectiveRate(toCode) ?: return 0.0
        if (fromRate <= 0.0 || toRate <= 0.0) return 0.0
        return amount * (toRate / fromRate)
    }

    fun selectRow(index: Int) {
        if (index !in currencies.indices) return
        if (index == activeIndex) return
        val currentRows = buildRows()
        val targetValue = currentRows[index].rawNumericValue
        activeIndex = index
        activeInput = formatEditable(targetValue)
        pendingOperator = null
        storedOperand = null
        isTypingNewNumber = true
    }

    fun replaceCurrency(index: Int, newCode: String) {
        if (index !in currencies.indices) return
        val upper = newCode.uppercase()
        val existingIdx = currencies.indexOf(upper)
        if (existingIdx != -1 && existingIdx != index) {
            // Swap positions if already present
            val old = currencies[index]
            currencies[index] = upper
            currencies[existingIdx] = old
        } else {
            currencies[index] = upper
        }
    }

    fun addCurrency(code: String): Boolean {
        val upper = code.uppercase()
        if (currencies.contains(upper)) return false
        currencies.add(upper)
        return true
    }

    fun removeCurrency(index: Int): Boolean {
        if (currencies.size <= 1 || index !in currencies.indices) return false
        currencies.removeAt(index)
        if (activeIndex >= currencies.size) {
            activeIndex = currencies.lastIndex
        } else if (index < activeIndex) {
            activeIndex -= 1
        }
        return true
    }

    fun pasteValue(index: Int, rawText: String): Boolean {
        val parsed = parseNumeric(rawText) ?: return false
        if (index in currencies.indices) {
            activeIndex = index
        }
        activeInput = formatEditable(parsed)
        pendingOperator = null
        storedOperand = null
        isTypingNewNumber = false
        return true
    }

    fun onKeyPress(key: KeypadKey) {
        when (key) {
            KeypadKey.ZERO, KeypadKey.ONE, KeypadKey.TWO, KeypadKey.THREE,
            KeypadKey.FOUR, KeypadKey.FIVE, KeypadKey.SIX, KeypadKey.SEVEN,
            KeypadKey.EIGHT, KeypadKey.NINE -> handleDigit(key.symbol)

            KeypadKey.DOT -> handleDot()
            KeypadKey.BACKSPACE -> handleBackspace()
            KeypadKey.CLEAR -> handleClear()
            KeypadKey.PERCENT -> handlePercent()
            KeypadKey.PLUS, KeypadKey.MINUS, KeypadKey.MULTIPLY, KeypadKey.DIVIDE -> handleOperator(key.symbol)
            KeypadKey.EQUALS -> evaluatePending()
            KeypadKey.SWAP -> handleSwap()
        }
    }

    private fun handleDigit(digit: String) {
        if (isTypingNewNumber) {
            activeInput = digit
            isTypingNewNumber = false
            return
        }
        if (activeInput.length >= MAX_INPUT_LENGTH) return
        activeInput = if (activeInput == "0") digit else activeInput + digit
    }

    private fun handleDot() {
        if (isTypingNewNumber) {
            activeInput = "0."
            isTypingNewNumber = false
            return
        }
        if (!activeInput.contains(".") && activeInput.length < MAX_INPUT_LENGTH) {
            activeInput += "."
        }
    }

    private fun handleBackspace() {
        if (isTypingNewNumber) {
            activeInput = "0"
            isTypingNewNumber = false
            return
        }
        activeInput = if (activeInput.length <= 1 || (activeInput.length == 2 && activeInput.startsWith("-"))) {
            "0"
        } else {
            activeInput.dropLast(1)
        }
    }

    private fun handleClear() {
        activeInput = "0"
        pendingOperator = null
        storedOperand = null
        isTypingNewNumber = false
    }

    private fun handlePercent() {
        val current = activeInput.toDoubleOrNull() ?: return
        val op = pendingOperator
        val left = storedOperand
        val result = if (left != null && (op == "+" || op == "-")) {
            left * (current / 100.0)
        } else {
            current / 100.0
        }
        activeInput = formatEditable(result)
        isTypingNewNumber = false
    }

    private fun handleOperator(op: String) {
        if (op !in OPERATORS) return
        if (!isTypingNewNumber) {
            if (pendingOperator != null && storedOperand != null) {
                evaluatePending()
            }
            storedOperand = activeInput.toDoubleOrNull() ?: 0.0
            isTypingNewNumber = true
        } else if (storedOperand == null) {
            storedOperand = activeInput.toDoubleOrNull() ?: 0.0
        }
        pendingOperator = op
    }

    private fun evaluatePending() {
        val op = pendingOperator ?: return
        val left = storedOperand ?: return
        val right = activeInput.toDoubleOrNull() ?: return
        val result = when (op) {
            "+" -> left + right
            "-" -> left - right
            "*" -> left * right
            "/" -> if (right == 0.0) 0.0 else left / right
            else -> right
        }
        pendingOperator = null
        storedOperand = null
        activeInput = formatEditable(result)
        isTypingNewNumber = true
    }

    fun getPairRateSummary(): String {
        if (currencies.size < 2) {
            val only = getActiveCurrencyCode()
            return "1 $only = 1 $only"
        }
        val from = getActiveCurrencyCode()
        val toIdx = if (activeIndex == 0) 1 else 0
        val to = currencies[toIdx]
        val rate = convert(1.0, from, to)
        return "1 $from = ${formatNumber(rate, groupThousands = true)} $to"
    }

    private fun handleSwap() {
        if (currencies.size < 2) return
        val otherIdx = if (activeIndex == 0) 1 else 0
        val tmp = currencies[activeIndex]
        currencies[activeIndex] = currencies[otherIdx]
        currencies[otherIdx] = tmp
    }

    fun buildRows(): List<CurrencyRowUi> {
        val activeCode = getActiveCurrencyCode()
        val activeVal = activeInput.toDoubleOrNull() ?: 0.0
        return currencies.mapIndexed { idx, code ->
            val isActive = idx == activeIndex
            val value = if (isActive) activeVal else convert(activeVal, activeCode, code)
            val display = if (isActive) formatActiveInput(activeInput) else formatNumber(value, groupThousands = true)
            CurrencyRowUi(
                index = idx,
                code = code,
                displayValue = display,
                rawNumericValue = value,
                isActive = isActive,
                hasOwnRate = ownRates.containsKey(code.uppercase())
            )
        }
    }

    private fun formatActiveInput(raw: String): String {
        val hasTrailingDot = raw.endsWith(".")
        val parts = raw.split(".")
        val intPart = parts[0]
        val formattedInt = try {
            if (intPart == "-" || intPart.isEmpty()) {
                intPart
            } else {
                val negative = intPart.startsWith("-")
                val digits = if (negative) intPart.substring(1) else intPart
                val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
                if (negative) "-$grouped" else grouped
            }
        } catch (_: Exception) {
            intPart
        }
        return when {
            parts.size > 1 -> "$formattedInt.${parts[1]}"
            hasTrailingDot -> "$formattedInt."
            else -> formattedInt
        }
    }
}
