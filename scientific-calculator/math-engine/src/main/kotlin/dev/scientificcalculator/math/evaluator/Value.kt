package dev.scientificcalculator.math.evaluator

import dev.scientificcalculator.math.domains.Rational
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

sealed interface Value {
    class Scalar internal constructor(internal val working: BigDecimal, val exact: Rational? = null) : Value {
        val decimal: BigDecimal get() = exact?.toDecimal() ?: working.round(MathContext.DECIMAL128)
    }
    data class Polar(val radius: BigDecimal, val angle: BigDecimal, val mode: AngleMode) : Value
    data class Rectangular(val x: BigDecimal, val y: BigDecimal) : Value
    data class Dms(val negative: Boolean, val degrees: BigInteger, val minutes: Int, val seconds: BigDecimal) : Value
}
object Notation {
    internal val prefixes = mapOf("m" to -3, "μ" to -6, "µ" to -6, "n" to -9, "k" to 3, "M" to 6, "G" to 9, "T" to 12)
    fun scientific(value: Value.Scalar): String = format(value, engineering = false, usePrefix = false)
    fun engineering(value: Value.Scalar, usePrefix: Boolean = true): String = format(value, engineering = true, usePrefix = usePrefix)
    private fun format(value: Value.Scalar, engineering: Boolean, usePrefix: Boolean): String {
        val number = value.decimal.stripTrailingZeros()
        if (number.signum() == 0) return "0"
        val order = number.precision() - number.scale() - 1
        val exponent = if (engineering) 3 * Math.floorDiv(order, 3) else order
        val mantissa = number.scaleByPowerOfTen(-exponent).toPlainString()
        if (exponent == 0) return mantissa
        val prefix = if (usePrefix) prefixes.entries.firstOrNull { it.value == exponent }?.key else null
        return mantissa + (prefix ?: "E$exponent")
    }
}
