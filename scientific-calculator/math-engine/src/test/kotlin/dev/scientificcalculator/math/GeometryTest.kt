package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import dev.scientificcalculator.math.evaluator.*
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class GeometryTest {
    @TestFactory
    fun angleModes() = listOf(
        Triple(AngleMode.DEG, "sin(30)", "0.5"), Triple(AngleMode.GRA, "cos(100)", "0"),
        Triple(AngleMode.RAD, "sin(30°)", "0.5"), Triple(AngleMode.GRA, "sin(30°)", "0.5"),
        Triple(AngleMode.RAD, "sin(π/6)", "0.5"), Triple(AngleMode.RAD, "cos(π)", "-1"),
        Triple(AngleMode.DEG, "tan(-45)", "-1"), Triple(AngleMode.GRA, "asin(1)", "100"),
        Triple(AngleMode.DEG, "csc(30)", "2"), Triple(AngleMode.DEG, "sec(60)", "2"),
        Triple(AngleMode.DEG, "cot(45)", "1"), Triple(AngleMode.DEG, "asin(-.5)", "-30"),
        Triple(AngleMode.DEG, "acos(-.5)", "120"), Triple(AngleMode.DEG, "atan(-1)", "-45"),
        Triple(AngleMode.DEG, "asec(-2)", "120"), Triple(AngleMode.DEG, "acsc(-2)", "-30"),
        Triple(AngleMode.DEG, "acot(-1)", "135"), Triple(AngleMode.DEG, "acot(0)", "90"),
        Triple(AngleMode.DEG, "sin(360*1e100+30)", "0.5"),
        Triple(AngleMode.DEG, "12°30'30''+0°29'30''", "13"),
        Triple(AngleMode.DEG, "-0°30′", "-0.5"), Triple(AngleMode.GRA, "dms(90,0,0)", "100"),
        Triple(AngleMode.DEG, "dms(-1,30,0)", "-1.5"),
    ).map { (mode, source, expected) -> DynamicTest.dynamicTest("$mode $source") {
        assertDecimal(expected, scalar(source, mode).decimal)
    } }

    @TestFactory
    fun hyperbolicFunctions() = listOf(
        "sinh(1)" to "1.175201193643801456882381850595601",
        "cosh(1)" to "1.543080634815243778477905620757062",
        "tanh(1)" to "0.7615941559557648881194582826047936",
        "asinh(sinh(-2))" to "-2", "acosh(cosh(2))" to "2", "atanh(tanh(-.5))" to "-.5",
        "sinh(1e-100)" to "1e-100", "asinh(1e-100)" to "1e-100", "atanh(1e-100)" to "1e-100",
        "tanh(-1000)" to "-1", "acosh(1)" to "0",
    ).map { (source, expected) -> DynamicTest.dynamicTest(source) { assertClose(expected, scalar(source).decimal) } }

    @Test
    fun nearbyAnglesRemainFiniteOnBothSidesOfAPole() {
        val lower = scalar("tan(90-1e-100)", AngleMode.DEG).decimal
        val upper = scalar("tan(90+1e-100)", AngleMode.DEG).decimal
        assertClose("5.729577951308232087679815481410517e101", lower)
        assertClose("-5.729577951308232087679815481410517e101", upper)
    }

    @Test
    fun dmsKeepsTheSignOfSubdegreeAngles() {
        val dms = MathEngine.evaluate("todms(-0°30′15″)", AngleMode.DEG).success() as Value.Dms
        assertThat(dms.negative).isTrue()
        assertThat(dms.degrees).isEqualTo(0.toBigInteger())
        assertThat(dms.minutes).isEqualTo(30)
        assertDecimal("15", dms.seconds)
    }

    @Test
    fun polarCoordinatesRoundTripThroughDisplayedDecimals() {
        for (mode in AngleMode.entries) {
            val polar = MathEngine.evaluate("polar(-3,-4)", mode).success() as Value.Polar
            val rect = MathEngine.evaluate("rect(${polar.radius},${polar.angle})", mode).success() as Value.Rectangular
            assertClose("-3", rect.x)
            assertClose("-4", rect.y)
        }
    }

    @Test
    fun coordinatesUseAtan2AndTheSelectedUnit() {
        val polar = MathEngine.evaluate("polar(-1,1)", AngleMode.GRA).success() as Value.Polar
        assertThat(polar.mode).isEqualTo(AngleMode.GRA)
        assertDecimal("150", polar.angle)
        assertDecimal("1.414213562373095048801688724209698", polar.radius)
        val pair = MathEngine.evaluate("rect(2,-90)", AngleMode.DEG).success() as Value.Rectangular
        assertDecimal("0", pair.x)
        assertDecimal("-2", pair.y)
        val axis = MathEngine.evaluate("polar(0,-5)", AngleMode.DEG).success() as Value.Polar
        assertDecimal("-90", axis.angle)
    }
}
