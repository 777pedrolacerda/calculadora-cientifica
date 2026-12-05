package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import dev.scientificcalculator.math.evaluator.*
import java.math.BigDecimal
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class ArithmeticTest {
    @TestFactory
    fun expressions() = listOf(
        "2+3×4" to "14", "(2+3)*4" to "20", "2^3^2" to "512", "-2^2" to "-4",
        "(-2)^2" to "4", "2^-3" to "0.125", "18÷3×2" to "12", "12/2(1+2)" to "18",
        "2(3+4)" to "14", "(1+2)(3+4)" to "21", "2|3-5|" to "4", "|-3|²" to "9",
        "2³+3²" to "17", "√81" to "9", "∛(-27)" to "-3", "3√(-8)" to "-2",
        "root(4,81)" to "3", "root(-2,16)" to "0.25", "(-8)^(2/3)" to "4",
        "pow(16,.5)" to "4", "0^.5" to "0", "10^(-3)" to "0.001",
        "1e-5×10^5" to "1", ".5E+2" to "50", "2m+3μ" to ".002003",
        "3k+2M" to "2003000", "1G+1T" to "1001000000000", "3n" to "3e-9",
        "10%3" to "1", "-10%3" to "-1", "mod(10,-3)" to "1",
        "200*15%" to "30", "50%+1" to "1.5", "10% (3+1)" to "2",
        "floor(-1.2)" to "-2", "ceil(-1.2)" to "-1", "int(-1.8)" to "-1",
        "round(2.5)" to "2", "round(3.5)" to "4", "round(125,-1)" to "120",
        "round(1.235,2)" to "1.24", "sqrt(2)^2" to "2", "abs(-2.5)" to "2.5",
        "log10(1000)" to "3", "log(100)" to "2", "log(2,8)" to "3", "log_3(81)" to "4",
        "ln(e)" to "1", "ln(exp(-12))" to "-12", "2π/pi" to "2", "2e/e" to "2",
    ).map { (source, expected) -> DynamicTest.dynamicTest(source) { assertDecimal(expected, scalar(source).decimal) } }

    @TestFactory
    fun decimal128References() = listOf(
        "sqrt(2)" to "1.414213562373095048801688724209698",
        "π" to "3.141592653589793238462643383279503",
        "ln(2)" to "0.6931471805599453094172321214581766",
        "log10(2)" to "0.3010299956639811952137388947244930",
        "e^1" to "2.718281828459045235360287471352662",
        "exp(-1)" to "0.3678794411714423215955237701614609",
        "sin(1)" to "0.8414709848078965066525023216302990",
        "atan(1)" to "0.7853981633974483096156608458198757",
    ).map { (source, expected) -> DynamicTest.dynamicTest(source) { assertDecimal(expected, scalar(source).decimal) } }

    @Test
    fun rendererSelectsEngineeringExponentAndPrefix() {
        assertThat(Notation.scientific(scalar("-12345"))).isEqualTo("-1.2345E4")
        assertThat(Notation.engineering(scalar("-12345"))).isEqualTo("-12.345k")
        assertThat(Notation.engineering(scalar("0.0000123"))).isEqualTo("12.3μ")
        assertThat(Notation.engineering(scalar("0.0000123"), false)).isEqualTo("12.3E-6")
        assertThat(Notation.engineering(scalar("1e-15"))).isEqualTo("1E-15")
        assertThat(Notation.scientific(scalar("0"))).isEqualTo("0")
    }

    @Test
    fun variablesUseTheCallersBindings() {
        val result = MathEngine.evaluate("2x+1", variables = mapOf("x" to BigDecimal("1.25")))
        assertDecimal("3.5", (result.success() as Value.Scalar).decimal)
    }
}
