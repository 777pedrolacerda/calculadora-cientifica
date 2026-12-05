package dev.scientificcalculator.math.parser

import dev.scientificcalculator.math.*
import dev.scientificcalculator.math.lexer.*
import dev.scientificcalculator.math.lexer.Kind.*

/** Implicit multiplication uses the same left-to-right precedence as explicit multiplication. */
object Parser {
    fun parse(source: String): MathResult<Expr> = checked { parseSource(source) }
    internal fun parseSource(source: String): Expr = Reader(Lexer.scan(source)).read()
    private class Reader(val tokens: List<Token>) {
        var i = 0
        var depth = 0
        val current get() = tokens[i]
        fun peek(offset: Int = 0) = tokens.getOrNull(i + offset)?.kind
        fun take(kind: Kind): Boolean {
            if (peek() != kind) return false
            i++
            return true
        }
        fun expect(kind: Kind) {
            if (!take(kind)) fail(MathError.SyntaxError, "Expected $kind", current.position)
        }
        fun read(): Expr {
            if (peek() == END) fail(MathError.InvalidInput, "Expression is empty", current.position)
            val result = sum(false)
            expect(END)
            return result
        }
        fun sum(inBar: Boolean): Expr {
            var expr = product(inBar)
            while (true) {
                val op = when {
                    take(PLUS) -> BinaryOp.ADD
                    take(MINUS) -> BinaryOp.SUBTRACT
                    else -> return expr
                }
                expr = Expr.Binary(op, expr, product(inBar))
            }
        }
        fun startsFactor(kind: Kind?, inBar: Boolean) =
            kind in setOf(NUMBER, NAME, OPEN, SQRT, CBRT) || (kind == BAR && !inBar)
        fun product(inBar: Boolean): Expr {
            var expr = unary(inBar)
            while (true) {
                val op = when {
                    take(TIMES) -> BinaryOp.MULTIPLY
                    take(DIV) -> BinaryOp.DIVIDE
                    take(PERCENT) -> BinaryOp.MODULO
                    peek() == NUMBER && tokens[i - 1].kind == NUMBER -> return expr
                    startsFactor(peek(), inBar) -> BinaryOp.MULTIPLY
                    else -> return expr
                }
                expr = Expr.Binary(op, expr, unary(inBar))
            }
        }
        fun unary(inBar: Boolean): Expr {
            if (++depth > 48) fail(MathError.InvalidInput, "Expression nesting exceeds 48", current.position)
            val result = when {
                take(PLUS) -> unary(inBar)
                take(MINUS) -> Expr.Unary(UnaryOp.NEGATE, unary(inBar))
                take(SQRT) -> Expr.Unary(UnaryOp.SQRT, unary(inBar))
                take(CBRT) -> Expr.Unary(UnaryOp.CBRT, unary(inBar))
                else -> power(inBar)
            }
            depth--
            return result
        }
        fun power(inBar: Boolean): Expr {
            var expr = primary()
            while (true) {
                expr = when {
                    take(SQUARE) -> Expr.Unary(UnaryOp.SQUARE, expr)
                    take(CUBE) -> Expr.Unary(UnaryOp.CUBE, expr)
                    peek() == PERCENT && !startsFactor(peek(1), inBar) -> {
                        i++
                        Expr.Unary(UnaryOp.PERCENT, expr)
                    }
                    take(DEGREE) -> {
                        val m = if (peek() == NUMBER && peek(1) == MINUTE) tokens[i++].text.also { i++ } else null
                        val s = if (peek() == NUMBER && peek(1) == SECOND) tokens[i++].text.also { i++ } else null
                        Expr.Degrees(expr, m, s)
                    }
                    else -> break
                }
            }
            return when {
                take(POWER) -> Expr.Binary(BinaryOp.POWER, expr, unary(inBar))
                take(SQRT) -> Expr.Binary(BinaryOp.ROOT, expr, unary(inBar))
                else -> expr
            }
        }
        fun primary(): Expr {
            val token = current
            return when {
                take(NUMBER) -> Expr.Number(token.text)
                take(NAME) -> {
                    if (token.text in setOf("π", "pi", "e") || !take(OPEN)) Expr.Name(token.text)
                    else {
                        val args = mutableListOf<Expr>()
                        if (!take(CLOSE)) {
                            do { args += sum(false) } while (take(COMMA))
                            expect(CLOSE)
                        }
                        Expr.Call(token.text, args)
                    }
                }
                take(OPEN) -> sum(false).also { expect(CLOSE) }
                take(BAR) -> Expr.Unary(UnaryOp.ABS, sum(true)).also { expect(BAR) }
                else -> fail(MathError.SyntaxError, "Expected a number, name or group", token.position)
            }
        }
    }
}
