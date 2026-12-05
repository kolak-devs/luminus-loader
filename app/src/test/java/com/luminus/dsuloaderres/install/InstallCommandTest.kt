package com.luminus.dsuloaderres.install

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallCommandTest {
    @Test
    fun buildsAdbCommandWithSizes() {
        val command = InstallCommand.adb(
            imagePath = "/sdcard/Android/data/com.luminus.dsuloaderres/files/dsu/system.raw.gz",
            systemSizeBytes = 5_368_709_120L,
            userdataSizeBytes = 8_589_934_592L,
        )

        assertTrue(command.startsWith("adb shell am start-activity"))
        assertTrue(command.contains("KEY_SYSTEM_SIZE 5368709120"))
        assertTrue(command.contains("KEY_USERDATA_SIZE 8589934592"))
        assertTrue(command.contains("file:///sdcard/Android/data/com.luminus.dsuloaderres/files/dsu/system.raw.gz"))
    }

    @Test
    fun buildsRootCommand() {
        val command = InstallCommand.root("/tmp/system.img", 1L, 2L)
        assertEquals("su", command[0])
        assertEquals("-c", command[1])
        assertTrue(command[2].contains("am start-activity"))
    }
}
