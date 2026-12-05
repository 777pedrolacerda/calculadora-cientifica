package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import dev.scientificcalculator.math.evaluator.*
import kotlin.random.Random
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class ErrorTest {
    @TestFactory
    fun typedFailures() = mapOf(
        MathError.DivisionByZero to listOf("0/0", "2/(1-1)", "10%0", "mod(pi,0)", "0^-1"),
        MathError.DomainError to listOf("tan(90°)", "tan(270°)", "tan(pi/2)", "cot(0)", "csc(0)", "sec(90°)",
            "ln(-1)", "ln(0)", "log(1,8)", "log(-2,8)", "sqrt(-1)", "(-8)^.5",
            "root(0,1)", "0^0", "asin(2)", "acos(-2)", "asec(0)", "acsc(.1)", "acosh(.5)",
            "atanh(1)", "dms(1,60,0)", "1°2'60''", "polar(0,0)", "rect(-1,0)"),
        MathError.InvalidInput to listOf(" ", "x", "unknown(3)", "sin()", "sin(1,2)", "polar(1)",
            "round(1,0.5)", "round(1,5000)", "rect(1,2)+1", "(".repeat(60) + "1" + ")".repeat(60),
            "1+".repeat(300) + "1", "1".repeat(8193)),
        MathError.Overflow to listOf("1e4097", "1e-4097", "1e9999999999999", "10^4097",
            "2^100001", "exp(10000)", "sin(1e25)"),
    ).flatMap { (expected, inputs) -> inputs.map { source ->
        DynamicTest.dynamicTest("$expected ${source.take(40)}") {
            assertThat((MathEngine.evaluate(source) as MathResult.Error).type).isEqualTo(expected)
        }
    } }

    @Test
    fun arbitraryKeypadEditsReturnResultsWithoutThrowing() {
        val random = Random(2026)
        val keys = "0123456789./−+*^|%()π√°, 'sin"
        repeat(800) {
            val source = buildString {
                repeat(random.nextInt(0, 36)) { append(keys[random.nextInt(keys.length)]) }
            }
            when (val result = MathEngine.evaluate(source)) {
                is MathResult.Error -> assertThat(result.message).isNotEmpty()
                is MathResult.Success -> assertThat(result.value).isNotNull()
            }
        }
    }

    @Test
    fun unitSpecificPolesAreDomainErrors() {
        for ((source, mode) in listOf("tan(90)" to AngleMode.DEG, "tan(100)" to AngleMode.GRA)) {
            assertThat((MathEngine.evaluate(source, mode) as MathResult.Error).type).isEqualTo(MathError.DomainError)
        }
    }
}
