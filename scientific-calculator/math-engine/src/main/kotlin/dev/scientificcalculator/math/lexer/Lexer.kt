package dev.scientificcalculator.math.lexer

import dev.scientificcalculator.math.*

enum class Kind {
    NUMBER, NAME, PLUS, MINUS, TIMES, DIV, PERCENT, POWER, SQUARE, CUBE, SQRT, CBRT,
    OPEN, CLOSE, COMMA, BAR, DEGREE, MINUTE, SECOND, END
}
data class Token(val kind: Kind, val text: String, val position: Int)

object Lexer {
    private val symbols = mapOf(
        '+' to Kind.PLUS, '-' to Kind.MINUS, '−' to Kind.MINUS,
        '*' to Kind.TIMES, '×' to Kind.TIMES, '·' to Kind.TIMES, '/' to Kind.DIV, '÷' to Kind.DIV,
        '%' to Kind.PERCENT, '^' to Kind.POWER, '²' to Kind.SQUARE, '³' to Kind.CUBE,
        '√' to Kind.SQRT, '∛' to Kind.CBRT, '(' to Kind.OPEN, ')' to Kind.CLOSE,
        ',' to Kind.COMMA, '|' to Kind.BAR, '°' to Kind.DEGREE,
        '\'' to Kind.MINUTE, '′' to Kind.MINUTE, '″' to Kind.SECOND, '"' to Kind.SECOND,
    )
    fun tokenize(source: String): MathResult<List<Token>> = checked { scan(source) }
    internal fun scan(source: String): List<Token> {
        if (source.length > 8192) fail(MathError.InvalidInput, "Expression exceeds 8192 characters")
        val tokens = mutableListOf<Token>()
        var i = 0
        fun digit(at: Int) = source.getOrNull(at)?.let { it in '0'..'9' } == true
        while (i < source.length) {
            val start = i
            val c = source[i++]
            if (c.isWhitespace()) continue
            val kind = when {
                c in '0'..'9' || c == '.' -> {
                    if (c == '.' && !digit(i)) fail(MathError.SyntaxError, "Expected decimal digits", start)
                    while (digit(i)) i++
                    if (c != '.' && source.getOrNull(i) == '.') {
                        i++
                        while (digit(i)) i++
                    }
                    if (source.getOrNull(i) in listOf('E', 'e')) {
                        val hasSign = source.getOrNull(i + 1) in listOf('+', '-')
                        if (digit(i + 1) || hasSign) {
                            i += if (hasSign) 2 else 1
                            if (!digit(i)) fail(MathError.SyntaxError, "Missing exponent digits", i)
                            while (digit(i)) i++
                        }
                    }
                    Kind.NUMBER
                }
                c == 'π' || c == 'μ' || c == 'µ' -> Kind.NAME
                c in 'a'..'z' || c in 'A'..'Z' -> {
                    while (source.getOrNull(i)?.let { it in 'a'..'z' || it in 'A'..'Z' || it == '_' || it in '0'..'9' } == true) i++
                    Kind.NAME
                }
                c == '\'' && source.getOrNull(i) == '\'' -> { i++; Kind.SECOND }
                else -> symbols[c] ?: fail(MathError.SyntaxError, "Unexpected character '$c'", start)
            }
            tokens += Token(kind, source.substring(start, i), start)
            if (tokens.size > 512) fail(MathError.InvalidInput, "Expression exceeds 512 tokens", start)
        }
        return tokens + Token(Kind.END, "", source.length)
    }
}
