package com.familyexpenses.app.feature.expense

object NumericKeypadHandler {

    private val operators = charArrayOf('+', '-')

    fun onDigit(current: String, digit: Char): String {
        require(digit in '0'..'9')
        val lastOpIndex = current.lastIndexOfAny(operators)
        val prefix = if (lastOpIndex >= 0) current.substring(0, lastOpIndex + 1) else ""
        val activeOperand = if (lastOpIndex >= 0) current.substring(lastOpIndex + 1) else current

        if (activeOperand == "0") {
            val replaced = if (digit == '0') "0" else digit.toString()
            return prefix + replaced
        }
        val commaIndex = activeOperand.indexOfAny(charArrayOf(',', '.'))
        if (commaIndex != -1) {
            val decimalsCount = activeOperand.length - 1 - commaIndex
            if (decimalsCount >= 2) {
                return current
            }
        }
        return current + digit
    }

    fun onComma(current: String): String {
        val lastOpIndex = current.lastIndexOfAny(operators)
        val activeOperand = if (lastOpIndex >= 0) current.substring(lastOpIndex + 1) else current
        if (activeOperand.contains(',') || activeOperand.contains('.')) {
            return current
        }
        return if (activeOperand.isEmpty()) "${current}0," else "$current,"
    }

    fun onOperator(current: String, operator: Char): String {
        require(operator == '+' || operator == '-')
        if (current.isEmpty() || current == "0") return "0"
        val lastChar = current.last()
        return when {
            lastChar in operators -> current.dropLast(1) + operator
            lastChar == ',' || lastChar == '.' -> current.dropLast(1) + operator
            else -> current + operator
        }
    }

    fun onClear(): String = "0"

    fun onBackspace(current: String): String {
        if (current.isEmpty() || current == "0") return "0"
        val trimmed = current.dropLast(1)
        return if (trimmed.isEmpty()) "0" else trimmed
    }

    fun hasOperator(input: String): Boolean = input.indexOfAny(operators) >= 0

    fun evaluateExpressionMinor(input: String): Long? {
        val sanitized = input.replace('.', ',').trim()
        if (sanitized.isEmpty() || sanitized == "0") return null
        if (sanitized.last() in operators) return null

        return runCatching {
            var totalMinor = 0L
            var currentOp = '+'
            var index = 0
            while (index < sanitized.length) {
                val nextOpIndex = sanitized.indexOfAny(operators, startIndex = index)
                val token = if (nextOpIndex == -1) {
                    sanitized.substring(index)
                } else {
                    sanitized.substring(index, nextOpIndex)
                }
                val operandMinor = parseOperandMinorOrNull(token) ?: return@runCatching null
                totalMinor = if (currentOp == '+') {
                    Math.addExact(totalMinor, operandMinor)
                } else {
                    Math.subtractExact(totalMinor, operandMinor)
                }
                if (nextOpIndex == -1) break
                currentOp = sanitized[nextOpIndex]
                index = nextOpIndex + 1
            }
            totalMinor.takeIf { it > 0L }
        }.getOrNull()
    }

    fun toMinorAmount(input: String): Long {
        if (!hasOperator(input)) {
            return parseOperandMinorOrNull(input.replace('.', ',').trim()) ?: 0L
        }
        return evaluateExpressionMinor(input) ?: 0L
    }

    fun fromMinorAmount(minorAmount: Long): String {
        val absMinor = kotlin.math.abs(minorAmount)
        if (absMinor == 0L) return "0"
        val whole = absMinor / 100L
        val cents = absMinor % 100L
        return if (cents == 0L) {
            whole.toString()
        } else {
            "$whole,${cents.toString().padStart(2, '0')}"
        }
    }

    fun formatDisplay(input: String): String = formatExpressionDisplay(input).first

    fun formatExpressionDisplay(input: String): Pair<String, String?> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return "0 €" to null
        if (!hasOperator(trimmed)) return "$trimmed €" to null

        val evaluated = evaluateExpressionMinor(trimmed)
        return when {
            evaluated != null -> "${fromMinorAmount(evaluated)} €" to "$trimmed ="
            trimmed.last() in operators -> trimmed to "Expresión incompleta"
            else -> "0 €" to trimmed
        }
    }

    private fun parseOperandMinorOrNull(token: String): Long? {
        if (token.isEmpty()) return null
        val parts = token.split(',')
        if (parts.size > 2) return null
        val whole = parts[0].toLongOrNull() ?: return null
        val decimalPart = parts.getOrNull(1) ?: ""
        val decimal = when (decimalPart.length) {
            0 -> 0L
            1 -> (decimalPart + "0").toLongOrNull() ?: return null
            2 -> decimalPart.toLongOrNull() ?: return null
            else -> return null
        }
        return Math.addExact(Math.multiplyExact(whole, 100L), decimal)
    }
}
