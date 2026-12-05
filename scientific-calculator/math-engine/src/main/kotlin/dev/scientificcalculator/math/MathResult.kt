package dev.scientificcalculator.math

sealed interface MathResult<out T> {
    data class Success<T>(val value: T) : MathResult<T>
    data class Error(val type: MathError, val message: String, val position: Int? = null) : MathResult<Nothing>
}
enum class MathError { DivisionByZero, DomainError, SyntaxError, Overflow, InvalidInput }
internal class MathFailure(val error: MathResult.Error) : RuntimeException(error.message)
internal fun fail(type: MathError, message: String, position: Int? = null): Nothing =
    throw MathFailure(MathResult.Error(type, message, position))
internal inline fun <T> checked(block: () -> T): MathResult<T> = try {
    MathResult.Success(block())
} catch (failure: MathFailure) {
    failure.error
} catch (failure: ArithmeticException) {
    MathResult.Error(MathError.Overflow, failure.message ?: "Arithmetic limit exceeded")
}
internal fun requireDomain(condition: Boolean, message: String) {
    if (!condition) fail(MathError.DomainError, message)
}
