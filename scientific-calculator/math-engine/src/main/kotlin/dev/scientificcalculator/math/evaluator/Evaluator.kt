package dev.scientificcalculator.math.evaluator

import dev.scientificcalculator.math.*
import dev.scientificcalculator.math.domains.Rational
import dev.scientificcalculator.math.parser.*
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

object MathEngine {
    fun evaluate(
        source: String,
        mode: AngleMode = AngleMode.RAD,
        variables: Map<String, BigDecimal> = emptyMap(),
    ): MathResult<Value> = checked { Evaluator(mode, variables).evaluate(Parser.parseSource(source)) }
}

private fun approx(n: BigDecimal) = Value.Scalar(bounded(n))
private fun exact(q: Rational) = Value.Scalar(bounded(q.decimal(WORK)), q)
private fun number(n: BigDecimal) = exact(Rational.from(bounded(n)))
private fun literal(text: String): BigDecimal = try {
    bounded(BigDecimal(text))
} catch (ex: NumberFormatException) {
    fail(MathError.Overflow, "Decimal exponent exceeds the supported range")
}
private fun rounded(x: BigDecimal) = x.round(MathContext.DECIMAL128).stripTrailingZeros()
private class Evaluator(val mode: AngleMode, val variables: Map<String, BigDecimal>) {
    private var depth = 0
    fun evaluate(expr: Expr): Value {
        if (++depth > 256) fail(MathError.InvalidInput, "Expression tree exceeds 256 levels")
        val result = when (expr) {
            is Expr.Number -> number(literal(expr.text))
            is Expr.Name -> when (expr.text) {
                "π", "pi" -> approx(PI)
                "e" -> approx(DecimalMath.exp(ONE))
                in Notation.prefixes -> number(ONE.scaleByPowerOfTen(Notation.prefixes.getValue(expr.text)))
                else -> variables[expr.text]?.let(::number) ?: fail(MathError.InvalidInput, "Unknown name '${expr.text}'")
            }
            is Expr.Degrees -> {
                val d = scalar(expr.degrees)
                val m = expr.minutes?.let(::literal) ?: ZERO
                val s = expr.seconds?.let(::literal) ?: ZERO
                degrees(d, number(m), number(s))
            }
            is Expr.Binary -> binary(expr.operation, scalar(expr.left), scalar(expr.right))
            is Expr.Unary -> {
                val a = scalar(expr.operand)
                when (expr.operation) {
                    UnaryOp.NEGATE -> negate(a)
                    UnaryOp.ABS -> if (a.working.signum() < 0) negate(a) else a
                    UnaryOp.SQUARE -> power(a, number(TWO))
                    UnaryOp.CUBE -> power(a, number(3.toBigDecimal()))
                    UnaryOp.PERCENT -> arithmetic(BinaryOp.DIVIDE, a, number(100.toBigDecimal()))
                    UnaryOp.SQRT -> root(number(TWO), a)
                    UnaryOp.CBRT -> root(number(3.toBigDecimal()), a)
                }
            }
            is Expr.Call -> call(expr)
        }
        depth--
        return result
    }
    private fun scalar(expr: Expr): Value.Scalar = evaluate(expr) as? Value.Scalar
        ?: fail(MathError.InvalidInput, "This operation requires scalar arguments")
    private fun negate(a: Value.Scalar) = a.exact?.let { exact(it.negative()) } ?: approx(a.working.negate())
    private fun binary(op: BinaryOp, a: Value.Scalar, b: Value.Scalar) = when (op) {
        BinaryOp.POWER -> power(a, b)
        BinaryOp.ROOT -> root(a, b)
        else -> arithmetic(op, a, b)
    }
    private fun arithmetic(op: BinaryOp, a: Value.Scalar, b: Value.Scalar): Value.Scalar {
        val p = a.exact
        val q = b.exact
        if (p != null && q != null) {
            return exact(when (op) {
                BinaryOp.ADD -> p.sum(q)
                BinaryOp.SUBTRACT -> p.sum(q.negative())
                BinaryOp.MULTIPLY -> p.timesExact(q)
                BinaryOp.DIVIDE -> p.quotient(q)
                BinaryOp.MODULO -> p.remainder(q)
                else -> error("Unexpected arithmetic operation")
            })
        }
        val x = a.working
        val y = b.working
        return approx(when (op) {
            BinaryOp.ADD -> x.add(y, WORK)
            BinaryOp.SUBTRACT -> x.subtract(y, WORK)
            BinaryOp.MULTIPLY -> x.mul(y)
            BinaryOp.DIVIDE -> x.over(y)
            BinaryOp.MODULO -> {
                if (y.signum() == 0) fail(MathError.DivisionByZero, "Remainder by zero")
                x.remainder(y)
            }
            else -> error("Unexpected arithmetic operation")
        })
    }
    private fun power(base: Value.Scalar, exponent: Value.Scalar): Value.Scalar {
        val x = base.working
        val y = exponent.working
        if (x.signum() == 0) {
            requireDomain(y.signum() != 0, "0^0 is undefined")
            if (y.signum() < 0) fail(MathError.DivisionByZero, "Zero to a negative power")
            return number(ZERO)
        }
        val q = exponent.exact
        val integer = q?.let { it.denominator == BigInteger.ONE } ?: (y.stripTrailingZeros().scale() <= 0)
        if (integer) {
            if (y.abs() > 100000.toBigDecimal()) fail(MathError.Overflow, "Integer exponent exceeds 100000")
            val n = y.intValueExact()
            base.exact?.let { return exact(it.power(n)) }
            val powered = x.pow(kotlin.math.abs(n), WORK)
            return approx(if (n < 0) ONE.over(powered) else powered)
        }
        val negative = x.signum() < 0
        requireDomain(!negative || (q != null && q.denominator.testBit(0)), "Power has no real value")
        if (q != null && q.denominator <= 32.toBigInteger() && q.numerator.abs() <= 100000.toBigInteger()) {
            base.exact?.exactRoot(q.denominator.toInt())?.let { return exact(it.power(q.numerator.toInt())) }
        }
        val magnitude = DecimalMath.exp(DecimalMath.ln(x.abs()).mul(y))
        return approx(if (negative && q != null && q.numerator.testBit(0)) magnitude.negate() else magnitude)
    }
    private fun root(degree: Value.Scalar, radicand: Value.Scalar): Value.Scalar {
        requireDomain(degree.working.signum() != 0, "Root degree cannot be zero")
        if (degree.working.compareTo(TWO) == 0) {
            radicand.exact?.exactRoot(2)?.let { return exact(it) }
            return approx(DecimalMath.sqrt(radicand.working))
        }
        return power(radicand, arithmetic(BinaryOp.DIVIDE, number(ONE), degree))
    }
    private fun roundAt(a: Value.Scalar, places: Int, rounding: RoundingMode): Value.Scalar {
        if (places !in -4096..4096) fail(MathError.InvalidInput, "Rounding places outside [-4096,4096]")
        val q = a.exact
        val result = if (q != null) q.numerator.toBigDecimal().divide(q.denominator.toBigDecimal(), places, rounding)
        else a.working.setScale(places, rounding)
        return number(result)
    }
    private fun degrees(d: Value.Scalar, m: Value.Scalar, s: Value.Scalar): Value.Scalar {
        val sixty = number(60.toBigDecimal())
        requireDomain(m.working >= ZERO && m.working < sixty.working && s.working >= ZERO && s.working < sixty.working,
            "DMS minutes and seconds must be in [0,60)")
        requireDomain((m.working.signum() == 0 && s.working.signum() == 0) || d.working.stripTrailingZeros().scale() <= 0,
            "Use fractional degrees only when minutes and seconds are zero")
        requireDomain(s.working.signum() == 0 || m.working.stripTrailingZeros().scale() <= 0,
            "Use fractional minutes only when seconds are zero")
        val sub = arithmetic(BinaryOp.DIVIDE, arithmetic(BinaryOp.ADD, m, arithmetic(BinaryOp.DIVIDE, s, sixty)), sixty)
        val total = arithmetic(BinaryOp.ADD, d, if (d.working.signum() < 0) negate(sub) else sub)
        return when (mode) {
            AngleMode.DEG -> total
            AngleMode.GRA -> arithmetic(BinaryOp.DIVIDE, arithmetic(BinaryOp.MULTIPLY, total, number(10.toBigDecimal())), number(9.toBigDecimal()))
            AngleMode.RAD -> approx(total.working.over(90.toBigDecimal()).mul(DecimalMath.quarter(mode)))
        }
    }
    private fun toDms(angle: Value.Scalar): Value.Dms {
        val degrees = when (mode) {
            AngleMode.DEG -> angle.exact
            AngleMode.GRA -> angle.exact?.timesExact(Rational.reduced(9.toBigInteger(), 10.toBigInteger()))
            AngleMode.RAD -> null
        } ?: Rational.from(rounded(angle.working.mul(90.toBigDecimal()).over(DecimalMath.quarter(mode))))
        val sixty = 60.toBigInteger()
        val degreeParts = degrees.numerator.abs().divideAndRemainder(degrees.denominator)
        var whole = degreeParts[0]
        val minuteParts = (degreeParts[1] * sixty).divideAndRemainder(degrees.denominator)
        var m = minuteParts[0].toInt()
        var s = (minuteParts[1] * sixty).toBigDecimal().divide(degrees.denominator.toBigDecimal(), MathContext.DECIMAL128)
        if (s >= 60.toBigDecimal()) { m++; s = ZERO }
        if (m == 60) { whole += BigInteger.ONE; m = 0 }
        return Value.Dms(degrees.numerator.signum() < 0, whole, m, s.stripTrailingZeros())
    }
    private fun call(expr: Expr.Call): Value {
        val name = expr.name
        val count = expr.arguments.size
        val arity = when (name) {
            "log", "round" -> 1..2
            "root", "pow", "mod", "polar", "rect" -> 2..2
            "dms" -> 3..3
            else -> 1..1
        }
        if (count !in arity) fail(MathError.InvalidInput, "$name expects $arity arguments")
        val args = expr.arguments.map(::scalar)
        val a = args.first()
        val x = a.working
        return when (name) {
            "abs" -> if (x.signum() < 0) negate(a) else a
            "sqrt" -> root(number(TWO), a)
            "cbrt" -> root(number(3.toBigDecimal()), a)
            "root" -> root(a, args[1])
            "pow" -> power(a, args[1])
            "mod" -> arithmetic(BinaryOp.MODULO, a, args[1])
            "floor" -> roundAt(a, 0, RoundingMode.FLOOR)
            "ceil" -> roundAt(a, 0, RoundingMode.CEILING)
            "int", "trunc" -> roundAt(a, 0, RoundingMode.DOWN)
            "round" -> {
                val places = args.getOrNull(1)?.working ?: ZERO
                if (places.abs() > 4096.toBigDecimal() || places.stripTrailingZeros().scale() > 0)
                    fail(MathError.InvalidInput, "round requires an integer number of places in [-4096,4096]")
                roundAt(a, places.toInt(), RoundingMode.HALF_EVEN)
            }
            "ln" -> approx(DecimalMath.ln(x))
            "exp" -> approx(DecimalMath.exp(x))
            "log10" -> logarithm(BigDecimal.TEN, x)
            "log" -> if (count == 1) logarithm(BigDecimal.TEN, x) else logarithm(x, args[1].working)
            "sin", "cos", "tan", "csc", "sec", "cot" -> approx(DecimalMath.trig(name, a, mode))
            "asin", "acos", "atan", "acsc", "asec", "acot" -> approx(DecimalMath.inverseTrig(name, x, mode))
            "sinh", "cosh", "tanh", "asinh", "acosh", "atanh" -> approx(DecimalMath.hyperbolic(name, x))
            "dms" -> degrees(a, args[1], args[2])
            "todms" -> toDms(a)
            "polar" -> {
                val y = args[1].working
                val theta = DecimalMath.fromRadians(DecimalMath.atan2(y, x), mode)
                Value.Polar(rounded(bounded(DecimalMath.sqrt(x.mul(x) + y.mul(y)))), rounded(theta), mode)
            }
            "rect" -> {
                requireDomain(x >= ZERO, "Polar radius must be nonnegative")
                val (sin, cos) = DecimalMath.sinCos(args[1].working, mode, args[1].exact)
                Value.Rectangular(rounded(bounded(x.mul(cos))), rounded(bounded(x.mul(sin))))
            }
            else -> {
                val base = name.removePrefix("log_")
                if (name.startsWith("log_") && base.isNotEmpty() && base.all { it in '0'..'9' })
                    logarithm(literal(base), x)
                else fail(MathError.InvalidInput, "Unknown function '$name'")
            }
        }
    }
    private fun logarithm(base: BigDecimal, argument: BigDecimal): Value.Scalar {
        requireDomain(base > ZERO && base.compareTo(ONE) != 0, "Logarithm base must be positive and different from one")
        return approx(DecimalMath.ln(argument).over(DecimalMath.ln(base)))
    }
}
