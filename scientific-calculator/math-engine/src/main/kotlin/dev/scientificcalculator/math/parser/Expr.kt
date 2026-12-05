package dev.scientificcalculator.math.parser

sealed interface Expr {
    data class Number(val text: String) : Expr
    data class Name(val text: String) : Expr
    data class Unary(val operation: UnaryOp, val operand: Expr) : Expr
    data class Binary(val operation: BinaryOp, val left: Expr, val right: Expr) : Expr
    data class Call(val name: String, val arguments: List<Expr>) : Expr
    data class Degrees(val degrees: Expr, val minutes: String?, val seconds: String?) : Expr
}
enum class UnaryOp { NEGATE, ABS, SQUARE, CUBE, PERCENT, SQRT, CBRT }
enum class BinaryOp { ADD, SUBTRACT, MULTIPLY, DIVIDE, MODULO, POWER, ROOT }
