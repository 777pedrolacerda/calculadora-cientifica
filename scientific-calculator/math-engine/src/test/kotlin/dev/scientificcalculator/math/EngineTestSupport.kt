package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import dev.scientificcalculator.math.evaluator.*
import java.math.BigDecimal

internal fun <T> MathResult<T>.success(): T = when (this) {
    is MathResult.Success -> value
    is MathResult.Error -> throw AssertionError("$type at $position: $message")
}

internal fun scalar(source: String, mode: AngleMode = AngleMode.RAD): Value.Scalar =
    MathEngine.evaluate(source, mode).success() as Value.Scalar

internal fun assertDecimal(expected: String, actual: BigDecimal) {
    assertThat(actual.compareTo(BigDecimal(expected))).isEqualTo(0)
}

// Relative comparison, including for tiny nonzero answers. Exact zeros get checked separately.
internal fun assertClose(expected: String, actual: BigDecimal) {
    val target = BigDecimal(expected)
    val tolerance = target.abs().multiply(BigDecimal("1e-32"))
    assertThat((actual - target).abs().compareTo(tolerance)).isAtMost(0)
}
