package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import dev.scientificcalculator.math.evaluator.*
import org.junit.jupiter.api.Test

class EngineSmokeTest {
    private fun scalar(text: String, mode: AngleMode = AngleMode.RAD): Value.Scalar =
        (MathEngine.evaluate(text, mode) as MathResult.Success).value as Value.Scalar

    @Test fun arithmeticAndPrecedence() {
        for ((input, expected) in listOf(
            "2^3^2" to "512", "2(3+4)" to "14", "-2^2" to "-4", "2^-3" to "0.125",
            "1e-5*10^5" to "1", "sqrt(81)" to "9", "log(2,8)" to "3",
            "200*15%" to "30", "sqrt(2)" to "1.414213562373095048801688724209698",
            "ln(2)" to "0.6931471805599453094172321214581766",
            "sin(1)" to "0.8414709848078965066525023216302990"
        )) {
            assertThat(scalar(input).decimal.compareTo(expected.toBigDecimal())).isEqualTo(0)
        }
    }

    @Test fun exactFractions() {
        assertThat(scalar("1/3+1/6").exact?.toImproperString()).isEqualTo("1/2")
        assertThat(scalar("sqrt(4/9)").exact?.toImproperString()).isEqualTo("2/3")
    }

    @Test fun angleModes() {
        assertThat(scalar("sin(30)", AngleMode.DEG).decimal.compareTo("0.5".toBigDecimal())).isEqualTo(0)
        assertThat(scalar("cos(100)", AngleMode.GRA).decimal.signum()).isEqualTo(0)
        assertThat(scalar("sin(π/6)").decimal.compareTo("0.5".toBigDecimal())).isEqualTo(0)
        assertThat((MathEngine.evaluate("tan(90)", AngleMode.DEG) as MathResult.Error).type).isEqualTo(MathError.DomainError)
    }

    @Test fun typedErrors() {
        assertThat((MathEngine.evaluate("1/0") as MathResult.Error).type).isEqualTo(MathError.DivisionByZero)
        assertThat((MathEngine.evaluate("2+)") as MathResult.Error).type).isEqualTo(MathError.SyntaxError)
        assertThat((MathEngine.evaluate("sqrt(-1)") as MathResult.Error).type).isEqualTo(MathError.DomainError)
    }
}
