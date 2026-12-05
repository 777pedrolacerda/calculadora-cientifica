package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import dev.scientificcalculator.math.domains.Rational
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import org.junit.jupiter.api.Test

class RationalTest {
    private fun fraction(n: Int, d: Int = 1) = Rational.of(n.toBigInteger(), d.toBigInteger()).success()

    @Test
    fun canonicalFormAndMixedDisplay() {
        val q = fraction(14, -6)
        assertThat(q.numerator).isEqualTo((-7).toBigInteger())
        assertThat(q.denominator).isEqualTo(3.toBigInteger())
        assertThat(q.toImproperString()).isEqualTo("-7/3")
        assertThat(q.toMixedString()).isEqualTo("-2 1/3")
        assertThat(fraction(-2, -4)).isEqualTo(fraction(1, 2))
        assertThat(fraction(-1, 3).toMixedString()).isEqualTo("-1/3")
        assertThat(fraction(12, 4).toMixedString()).isEqualTo("3")
        assertThat(fraction(0, -9).denominator).isEqualTo(BigInteger.ONE)
        assertThat(q.toDecimal()).isEqualTo(BigDecimal("-7").divide(BigDecimal("3"), MathContext.DECIMAL128))
    }

    @Test
    fun fractionArithmeticIsClosedAndReduced() {
        val a = fraction(7, 12)
        val b = fraction(5, 18)
        assertThat(a.add(b).success()).isEqualTo(fraction(31, 36))
        assertThat(a.subtract(b).success()).isEqualTo(fraction(11, 36))
        assertThat(a.multiply(b).success()).isEqualTo(fraction(35, 216))
        assertThat(a.divide(b).success()).isEqualTo(fraction(21, 10))
        val big = BigInteger.TEN.pow(300)
        assertThat(Rational.of(big * 14.toBigInteger(), big * 21.toBigInteger()).success()).isEqualTo(fraction(2, 3))
    }

    @Test
    fun zeroDenominatorsReturnTypedErrors() {
        assertThat((Rational.of(BigInteger.ONE, BigInteger.ZERO) as MathResult.Error).type).isEqualTo(MathError.DivisionByZero)
        assertThat((fraction(1).divide(fraction(0)) as MathResult.Error).type).isEqualTo(MathError.DivisionByZero)
    }

    @Test
    fun evaluatorPreservesExactResultsAcrossIntermediateOperations() {
        assertThat(scalar("1/3+1/6").exact).isEqualTo(fraction(1, 2))
        assertThat(scalar("(1/7)*7").exact).isEqualTo(fraction(1))
        assertThat(scalar("0.1 + 0.2").exact).isEqualTo(fraction(3, 10))
        assertThat(scalar("(2/3)^-3").exact).isEqualTo(fraction(27, 8))
        assertThat(scalar("sqrt(4/9)").exact).isEqualTo(fraction(2, 3))
        assertThat(scalar("(-8/27)^(1/3)").exact).isEqualTo(fraction(-2, 3))
        assertThat(scalar("1e100 + 1 - 1e100").exact).isEqualTo(fraction(1))
        assertThat(scalar("round(1.245 + 1e-90,2)").exact).isEqualTo(fraction(125, 100))
    }

    @Test
    fun reductionAndRoundTripsHoldAcrossSignedFractions() {
        val multiplier = fraction(-5, 7)
        for (n in -20..20) for (d in 1..11) {
            val q = fraction(n, d)
            assertThat(q.denominator.signum()).isEqualTo(1)
            assertThat(q.numerator.gcd(q.denominator)).isEqualTo(BigInteger.ONE)
            assertThat(q.multiply(multiplier).success().divide(multiplier).success()).isEqualTo(q)
            assertThat(q.add(multiplier).success().subtract(multiplier).success()).isEqualTo(q)
        }
    }
}
