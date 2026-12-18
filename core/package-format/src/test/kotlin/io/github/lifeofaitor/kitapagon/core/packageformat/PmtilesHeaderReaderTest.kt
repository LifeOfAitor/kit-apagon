package io.github.lifeofaitor.kitapagon.core.packageformat

import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PmtilesHeaderReaderTest {
    @TempDir
    lateinit var temporaryDirectory: File

    @Test
    fun readsOnlyTheHeaderOfALargerFile() {
        val mapFile = File(temporaryDirectory, "map.pmtiles")
        mapFile.writeBytes(validHeader() + ByteArray(4_096))

        assertIs<PmtilesHeaderResult.Valid>(PmtilesHeaderReader.read(mapFile))
    }

    @Test
    fun reportsAFileShorterThanAHeaderAsTooShort() {
        val mapFile = File(temporaryDirectory, "map.pmtiles")
        mapFile.writeBytes(validHeader().copyOf(40))

        assertEquals(
            PmtilesHeaderResult.Invalid(InvalidPmtilesHeaderReason.TOO_SHORT),
            PmtilesHeaderReader.read(mapFile),
        )
    }

    @Test
    fun acceptsAFileThatEndsWhereItsHeaderSays() {
        val mapFile = File(temporaryDirectory, "map.pmtiles")
        mapFile.writeBytes(validHeader(tilesLength = 4_096) + ByteArray(4_096))

        assertIs<PmtilesHeaderResult.Valid>(PmtilesHeaderReader.read(mapFile))
    }

    // The header of a map cut short is right, and the app drew a blank map without saying why (2026-12-18).
    @Test
    fun reportsAFileThatLostItsEndAsIncomplete() {
        val mapFile = File(temporaryDirectory, "map.pmtiles")
        mapFile.writeBytes(validHeader(tilesLength = 4_096) + ByteArray(4_095))

        assertEquals(
            PmtilesHeaderResult.Invalid(InvalidPmtilesHeaderReason.INCOMPLETE_FILE),
            PmtilesHeaderReader.read(mapFile),
        )
    }

    @Test
    fun reportsAHeaderWithAnImpossibleLengthAsIncompleteInsteadOfThrowing() {
        val mapFile = File(temporaryDirectory, "map.pmtiles")
        listOf(Long.MAX_VALUE, -1L).forEach { impossibleLength ->
            mapFile.writeBytes(validHeader(tilesLength = impossibleLength))

            assertEquals(
                PmtilesHeaderResult.Invalid(InvalidPmtilesHeaderReason.INCOMPLETE_FILE),
                PmtilesHeaderReader.read(mapFile),
            )
        }
    }

    @Test
    fun reportsAMissingFileAsUnreadableInsteadOfThrowing() {
        val missingFile = File(temporaryDirectory, "missing.pmtiles")

        assertEquals(
            PmtilesHeaderResult.Invalid(InvalidPmtilesHeaderReason.UNREADABLE_FILE),
            PmtilesHeaderReader.read(missingFile),
        )
    }
}
