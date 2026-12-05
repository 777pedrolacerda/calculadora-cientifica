package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import dev.scientificcalculator.math.lexer.*
import dev.scientificcalculator.math.parser.*
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class ParserTest {
    @Test
    fun lexerPreservesExponentAndSourceOffsets() {
        val tokens = Lexer.tokenize("  1e-5×2π").success()
        assertThat(tokens.map { it.kind }).containsExactly(
            Kind.NUMBER, Kind.TIMES, Kind.NUMBER, Kind.NAME, Kind.END
        ).inOrder()
        assertThat(tokens.map { it.position }).containsExactly(2, 6, 7, 8, 9).inOrder()
        assertThat(tokens.first().text).isEqualTo("1e-5")
    }

    @Test
    fun parserExposesRightAssociativePowerInsideUnaryMinus() {
        val expected = Expr.Unary(UnaryOp.NEGATE,
            Expr.Binary(BinaryOp.POWER, Expr.Number("2"),
                Expr.Binary(BinaryOp.POWER, Expr.Number("3"), Expr.Number("2"))))
        assertThat(Parser.parse("-2^3^2").success()).isEqualTo(expected)
    }

    @Test
    fun implicitMultiplicationSharesTheExplicitAst() {
        assertThat(Parser.parse("2(3+4)")).isEqualTo(Parser.parse("2*(3+4)"))
        assertThat(Parser.parse("2π")).isEqualTo(Parser.parse("2*π"))
    }

    @TestFactory
    fun syntaxFailures() = listOf(
        "2+)" to 2, "2(3+4" to 5, "1e-" to 3, "1.2.3" to 3,
        "1 2" to 2, "()" to 1, "sin(1,)" to 6, "2@3" to 1,
        "2^^3" to 2, "3+" to 2, "|1+2" to 4, "1,2" to 1, "." to 0,
    ).map { (source, position) ->
        DynamicTest.dynamicTest(source) {
            val error = Parser.parse(source) as MathResult.Error
            assertThat(error.type).isEqualTo(MathError.SyntaxError)
            assertThat(error.position).isEqualTo(position)
        }
    }
}
