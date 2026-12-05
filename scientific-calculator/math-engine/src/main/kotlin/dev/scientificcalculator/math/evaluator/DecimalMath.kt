package dev.scientificcalculator.math.evaluator

import dev.scientificcalculator.math.*
import dev.scientificcalculator.math.domains.Rational
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class AngleMode { DEG, RAD, GRA }
internal val WORK = MathContext(80, RoundingMode.HALF_EVEN)
internal val ZERO: BigDecimal = BigDecimal.ZERO
internal val ONE: BigDecimal = BigDecimal.ONE
internal val TWO = BigDecimal("2")
internal val PI = BigDecimal("3.141592653589793238462643383279502884197169399375105820974944592307816406286208998")
private val HALF_PI = PI.divide(TWO)
private val LN10 = BigDecimal("2.30258509299404568401799145468436420760110148862877297603332790096757260967735248")
internal fun BigDecimal.mul(b: BigDecimal) = multiply(b, WORK)
internal fun BigDecimal.over(b: BigDecimal): BigDecimal {
    if (b.signum() == 0) fail(MathError.DivisionByZero, "Division by zero")
    return divide(b, WORK)
}
internal fun bounded(value: BigDecimal): BigDecimal {
    val order = value.precision().toLong() - value.scale() - 1
    if (value.signum() != 0 && order !in -4096L..4096L)
        fail(MathError.Overflow, "Decimal exponent outside [-4096, 4096]")
    return value
}
internal object DecimalMath {
    fun sqrt(x: BigDecimal): BigDecimal {
        requireDomain(x.signum() >= 0, "Square root requires a nonnegative argument")
        if (x.signum() == 0) return ZERO
        val order = x.precision() - x.scale() - 1
        var guess = ONE.scaleByPowerOfTen(Math.floorDiv(order, 2))
        repeat(24) {
            val next = guess.add(x.over(guess), WORK).over(TWO)
            if (next.compareTo(guess) == 0) return next
            guess = next
        }
        return guess
    }
    private fun logSeries(u: BigDecimal): BigDecimal {
        val z = u.over(TWO.add(u, WORK))
        val square = z.mul(z)
        var term = z
        var sum = z
        for (n in 1..256) {
            term = term.mul(square)
            val next = sum.add(term.over((2 * n + 1).toBigDecimal()), WORK)
            if (next.compareTo(sum) == 0) return TWO.mul(next)
            sum = next
        }
        fail(MathError.Overflow, "Logarithm did not converge")
    }
    fun ln(x: BigDecimal): BigDecimal {
        requireDomain(x.signum() > 0, "Logarithm requires a positive argument")
        val delta = x - ONE
        if (delta.abs() <= BigDecimal("0.25")) return logSeries(delta)
        val order = x.precision() - x.scale() - 1
        var mantissa = x.scaleByPowerOfTen(-order)
        repeat(4) { mantissa = sqrt(mantissa) }
        return logSeries(mantissa - ONE).mul(16.toBigDecimal()).add(LN10.mul(order.toBigDecimal()), WORK)
    }
    private fun log1p(u: BigDecimal) =
        if (u.abs() <= BigDecimal("0.25")) logSeries(u) else ln(ONE + u)
    private fun expm1Small(x: BigDecimal): BigDecimal {
        var term = x
        var sum = x
        for (n in 2..256) {
            term = term.mul(x).over(n.toBigDecimal())
            val next = sum.add(term, WORK)
            if (next.compareTo(sum) == 0) return next
            sum = next
        }
        fail(MathError.Overflow, "Exponential did not converge")
    }
    fun exp(x: BigDecimal): BigDecimal {
        if (x.abs() > 9500.toBigDecimal()) fail(MathError.Overflow, "Exponential exceeds the decimal range")
        var reduced = x
        var squares = 0
        while (reduced.abs() > BigDecimal("0.125")) {
            reduced = reduced.over(TWO)
            squares++
        }
        var result = ONE.add(expm1Small(reduced), WORK)
        repeat(squares) { result = result.mul(result) }
        return result
    }
    fun quarter(mode: AngleMode) = when (mode) {
        AngleMode.DEG -> 90.toBigDecimal()
        AngleMode.GRA -> 100.toBigDecimal()
        AngleMode.RAD -> HALF_PI
    }
    fun fromRadians(x: BigDecimal, mode: AngleMode): BigDecimal =
        if (mode == AngleMode.RAD) x else x.mul(quarter(mode)).over(HALF_PI)
    fun sinCos(x: BigDecimal, mode: AngleMode, exactAngle: Rational? = null): Pair<BigDecimal, BigDecimal> {
        val quarter = quarter(mode)
        if (mode == AngleMode.RAD && x.abs() > ONE.scaleByPowerOfTen(24))
            fail(MathError.Overflow, "Radian argument exceeds reliable range reduction")
        val quadrant: BigDecimal
        val residual: BigDecimal
        if (exactAngle != null && mode != AngleMode.RAD) {
            val q = Rational.from(quarter)
            val ratio = exactAngle.quotient(q)
            quadrant = ratio.numerator.toBigDecimal().divide(ratio.denominator.toBigDecimal(), 0, RoundingMode.HALF_EVEN)
            residual = exactAngle.sum(Rational.from(quadrant).timesExact(q).negative()).decimal(WORK)
        } else {
            quadrant = x.divide(quarter, 0, RoundingMode.HALF_EVEN)
            val axis = quadrant * quarter
            residual = if (x.compareTo(axis.round(WORK)) == 0) ZERO else x - axis
        }
        val t = if (mode == AngleMode.RAD) residual else residual.mul(HALF_PI).over(quarter)
        val negSquare = t.mul(t).negate()
        var sTerm = t
        var cTerm = ONE
        var sine = t
        var cosine = ONE
        for (n in 1..128) {
            sTerm = sTerm.mul(negSquare).over((2 * n * (2 * n + 1)).toBigDecimal())
            cTerm = cTerm.mul(negSquare).over(((2 * n - 1) * 2 * n).toBigDecimal())
            val nextSine = sine.add(sTerm, WORK)
            val nextCosine = cosine.add(cTerm, WORK)
            if (nextSine.compareTo(sine) == 0 && nextCosine.compareTo(cosine) == 0) break
            sine = nextSine
            cosine = nextCosine
        }
        return when (Math.floorMod(quadrant.remainder(4.toBigDecimal()).toInt(), 4)) {
            0 -> sine to cosine
            1 -> cosine to sine.negate()
            2 -> sine.negate() to cosine.negate()
            else -> cosine.negate() to sine
        }
    }
    private fun atan(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) return atan(x.negate()).negate()
        if (x > ONE) return HALF_PI.subtract(atan(ONE.over(x)), WORK)
        var t = x
        var halvings = 0
        while (t > BigDecimal("0.1")) {
            t = t.over(ONE + sqrt(ONE + t.mul(t)))
            halvings++
        }
        val ratio = t.mul(t).negate()
        var term = t
        var sum = t
        for (n in 1..128) {
            term = term.mul(ratio)
            val next = sum.add(term.over((2 * n + 1).toBigDecimal()), WORK)
            if (next.compareTo(sum) == 0) break
            sum = next
        }
        return sum.mul((1 shl halvings).toBigDecimal())
    }
    fun atan2(y: BigDecimal, x: BigDecimal): BigDecimal = when {
        x.signum() > 0 -> atan(y.over(x))
        x.signum() < 0 && y.signum() >= 0 -> PI.add(atan(y.over(x)), WORK)
        x.signum() < 0 -> atan(y.over(x)).subtract(PI, WORK)
        y.signum() > 0 -> HALF_PI
        y.signum() < 0 -> HALF_PI.negate()
        else -> fail(MathError.DomainError, "The origin has no polar angle")
    }
    fun trig(name: String, x: Value.Scalar, mode: AngleMode): BigDecimal {
        val (s, c) = sinCos(x.working, mode, x.exact)
        fun ratio(a: BigDecimal, b: BigDecimal): BigDecimal {
            requireDomain(b.signum() != 0, "$name is undefined at this angle")
            return a.over(b)
        }
        return when (name) {
            "sin" -> s
            "cos" -> c
            "tan" -> ratio(s, c)
            "csc" -> ratio(ONE, s)
            "sec" -> ratio(ONE, c)
            "cot" -> ratio(c, s)
            else -> error("Unexpected trigonometric function")
        }
    }
    fun inverseTrig(name: String, x: BigDecimal, mode: AngleMode): BigDecimal {
        val angle = when (name) {
            "atan" -> atan(x)
            "acot" -> atan2(ONE, x)
            "asin", "acos", "asec", "acsc" -> {
                val v = if (name == "asec" || name == "acsc") {
                    requireDomain(x.abs() >= ONE, "$name requires |x| >= 1")
                    ONE.over(x)
                } else x
                requireDomain(v.abs() <= ONE, "$name requires |x| <= 1")
                val adjacent = sqrt((ONE - v).mul(ONE + v))
                if (name == "asin" || name == "acsc") atan2(v, adjacent) else atan2(adjacent, v)
            }
            else -> error("Unexpected inverse trigonometric function")
        }
        return fromRadians(angle, mode)
    }
    fun hyperbolic(name: String, x: BigDecimal): BigDecimal {
        val a = x.abs()
        val sign = x.signum().toBigDecimal()
        return when (name) {
            "sinh", "cosh", "tanh" -> {
                if (name == "tanh" && a > 100.toBigDecimal()) return sign
                val v = if (a <= BigDecimal("0.125")) expm1Small(a) else exp(a) - ONE
                val e = ONE.add(v, WORK)
                val sinh = v.mul(TWO + v).over(TWO.mul(e))
                val cosh = e.add(ONE.over(e), WORK).over(TWO)
                when (name) {
                    "sinh" -> sinh.mul(sign)
                    "cosh" -> cosh
                    else -> sinh.over(cosh).mul(sign)
                }
            }
            "asinh" -> {
                val square = a.mul(a)
                log1p(a + square.over(ONE + sqrt(ONE + square))).mul(sign)
            }
            "acosh" -> {
                requireDomain(x >= ONE, "acosh requires x >= 1")
                log1p((x - ONE) + sqrt((x - ONE).mul(x + ONE)))
            }
            "atanh" -> {
                requireDomain(a < ONE, "atanh requires |x| < 1")
                (log1p(x) - log1p(x.negate())).over(TWO)
            }
            else -> error("Unexpected hyperbolic function")
        }
    }
}
