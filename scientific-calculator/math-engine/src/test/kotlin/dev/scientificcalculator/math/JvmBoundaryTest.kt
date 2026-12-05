package dev.scientificcalculator.math

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class JvmBoundaryTest {
    @Test
    fun engineRunsWithoutAndroidFrameworkClasses() {
        val loader = javaClass.classLoader
        assertThat(loader.getResource("android/os/Build.class")).isNull()
        assertThat(loader.getResource("android/app/Activity.class")).isNull()
    }
}
