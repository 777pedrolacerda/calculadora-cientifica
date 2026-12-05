package dev.scientificcalculator.math.domains

import dev.scientificcalculator.math.*
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/** A reduced fraction. The denominator is positive and zero is always 0/1. */
class Rational private constructor(val numerator: BigInteger, val denominator: BigInteger) {
    companion object {
        internal const val MAX_BITS = 30000
        fun of(numerator: BigInteger, denominator: BigInteger = BigInteger.ONE): MathResult<Rational> =
            checked { reduced(numerator, denominator) }
        internal fun reduced(n: BigInteger, d: BigInteger = BigInteger.ONE): Rational {
            if (d.signum() == 0) fail(MathError.DivisionByZero, "Zero denominator")
            if (n.signum() == 0) return Rational(BigInteger.ZERO, BigInteger.ONE)
            val gcd = n.gcd(d).let { if (d.signum() < 0) it.negate() else it }
            val a = n / gcd
            val b = d / gcd
            if (maxOf(a.abs().bitLength(), b.bitLength()) > MAX_BITS)
                fail(MathError.Overflow, "Fraction exceeds the exact arithmetic limit")
            return Rational(a, b)
        }
        internal fun from(value: BigDecimal): Rational {
            if (value.signum() == 0) return reduced(BigInteger.ZERO)
            val stripped = value.stripTrailingZeros()
            val scale = stripped.scale()
            if (scale !in -8192..8192 || stripped.precision() > 8192)
                fail(MathError.Overflow, "Decimal exceeds the exact arithmetic limit")
            return if (scale < 0) reduced(stripped.unscaledValue() * BigInteger.TEN.pow(-scale))
            else reduced(stripped.unscaledValue(), BigInteger.TEN.pow(scale))
        }
    }
    fun add(other: Rational) = checked { sum(other) }
    fun subtract(other: Rational) = checked { sum(other.negative()) }
    fun multiply(other: Rational) = checked { timesExact(other) }
    fun divide(other: Rational) = checked { quotient(other) }
    internal fun sum(b: Rational) = reduced(numerator * b.denominator + b.numerator * denominator, denominator * b.denominator)
    internal fun negative() = Rational(numerator.negate(), denominator)
    internal fun timesExact(b: Rational) = reduced(numerator * b.numerator, denominator * b.denominator)
    internal fun quotient(b: Rational) = reduced(numerator * b.denominator, denominator * b.numerator)
    internal fun remainder(b: Rational): Rational {
        val ratio = quotient(b)
        val whole = reduced(ratio.numerator / ratio.denominator)
        return sum(whole.timesExact(b).negative())
    }
    internal fun exactRoot(degree: Int): Rational? {
        if (degree !in 2..32 || (numerator.signum() < 0 && degree % 2 == 0)) return null
        fun perfectRoot(value: BigInteger): BigInteger? {
            if (value <= BigInteger.ONE) return value
            var guess = BigInteger.ONE.shiftLeft((value.bitLength() + degree - 1) / degree)
            val n = degree.toBigInteger()
            while (true) {
                val next = ((n - BigInteger.ONE) * guess + value / guess.pow(degree - 1)) / n
                if (next >= guess) break
                guess = next
            }
            return guess.takeIf { it.pow(degree) == value }
        }
        val a = perfectRoot(numerator.abs()) ?: return null
        val b = perfectRoot(denominator) ?: return null
        return Rational(if (numerator.signum() < 0) a.negate() else a, b)
    }
    internal fun power(exponent: Int): Rational {
        if (exponent == 0) return reduced(BigInteger.ONE)
        val count = kotlin.math.abs(exponent)
        for (part in listOf(numerator.abs(), denominator)) {
            if ((part.bitLength() - 1).toLong() * count >= MAX_BITS)
                fail(MathError.Overflow, "Power exceeds the exact arithmetic limit")
        }
        val n = numerator.pow(count)
        val d = denominator.pow(count)
        return if (exponent < 0) reduced(d, n) else reduced(n, d)
    }
    fun toDecimal(): BigDecimal = decimal(MathContext.DECIMAL128)
    internal fun decimal(context: MathContext): BigDecimal =
        numerator.toBigDecimal().divide(denominator.toBigDecimal(), context)
    fun toImproperString() = if (denominator == BigInteger.ONE) numerator.toString() else "$numerator/$denominator"
    fun toMixedString(): String {
        val (whole, remainder) = numerator.abs().divideAndRemainder(denominator)
        if (whole.signum() == 0 || remainder.signum() == 0) return toImproperString()
        val sign = if (numerator.signum() < 0) "-" else ""
        return "$sign$whole $remainder/$denominator"
    }
    override fun equals(other: Any?) = other is Rational && numerator == other.numerator && denominator == other.denominator
    override fun hashCode() = 31 * numerator.hashCode() + denominator.hashCode()
    override fun toString() = toImproperString()
}
