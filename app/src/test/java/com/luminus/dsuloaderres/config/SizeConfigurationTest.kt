package com.luminus.dsuloaderres.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SizeConfigurationTest {
    @Test
    fun parsesGigabytesToBytes() {
        assertEquals(8_589_934_592L, SizeConfiguration.bytesFromGb("8"))
        assertEquals(1_288_490_189L, SizeConfiguration.bytesFromGb("1.2"))
    }

    @Test
    fun validatesSystemSizeAgainstImage() {
        val result = SizeConfiguration.validate(
            systemSizeBytes = 100L,
            userdataSizeBytes = 200L,
            minimumSystemSizeBytes = 500L,
            availableBytes = 10_000L,
        )
        assertTrue(result is SizeConfiguration.Validation.Invalid)
    }

    @Test
    fun validatesAvailableSpace() {
        val result = SizeConfiguration.validate(
            systemSizeBytes = 500L,
            userdataSizeBytes = 600L,
            minimumSystemSizeBytes = 500L,
            availableBytes = 1_000L,
        )
        assertEquals(
            SizeConfiguration.Problem.NOT_ENOUGH_SPACE,
            (result as SizeConfiguration.Validation.Invalid).problem,
        )
    }
}
