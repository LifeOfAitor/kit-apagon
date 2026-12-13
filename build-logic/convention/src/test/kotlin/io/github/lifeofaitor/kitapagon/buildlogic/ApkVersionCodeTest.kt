package io.github.lifeofaitor.kitapagon.buildlogic

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ApkVersionCodeTest {
    @Test
    fun theLastDigitIsTheArchitecture() {
        assertEquals(11, ApkVersionCode.of(releaseNumber = 1, architecture = "armeabi-v7a"))
        assertEquals(12, ApkVersionCode.of(releaseNumber = 1, architecture = "arm64-v8a"))
        assertEquals(14, ApkVersionCode.of(releaseNumber = 1, architecture = "x86_64"))
        assertEquals(232, ApkVersionCode.of(releaseNumber = 23, architecture = "arm64-v8a"))
    }

    // Android refuses to install a lower code over a higher one, also when the architecture of the APK changes.
    @Test
    fun everyApkOfAReleaseIsNewerThanAllThoseOfTheOneBefore() {
        val codesOfTheFirst = ApkVersionCode.architectures.map { ApkVersionCode.of(releaseNumber = 1, it) }
        val codesOfTheSecond = ApkVersionCode.architectures.map { ApkVersionCode.of(releaseNumber = 2, it) }

        assertTrue(codesOfTheSecond.min() > codesOfTheFirst.max())
    }

    @Test
    fun refusesAnArchitectureWithoutADigit() {
        assertThrows(IllegalArgumentException::class.java) {
            ApkVersionCode.of(releaseNumber = 1, architecture = "x86")
        }
    }

    @Test
    fun refusesAReleaseBeforeTheFirst() {
        assertThrows(IllegalArgumentException::class.java) {
            ApkVersionCode.of(releaseNumber = 0, architecture = "arm64-v8a")
        }
    }
}
