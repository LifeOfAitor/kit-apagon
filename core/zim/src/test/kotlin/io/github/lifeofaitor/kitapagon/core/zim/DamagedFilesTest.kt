package io.github.lifeofaitor.kitapagon.core.zim

import io.kotest.property.Arb
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.pair
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith

class DamagedFilesTest {
    private val original = TestArchives.file.readBytes()

    private fun open(bytes: ByteArray) = ZimArchive.open(BytesZimSource(bytes), ComputerZstd)

    @Test
    fun aFileThatIsNotZimIsRefused() {
        assertFailsWith<ZimFormatException> { open(ByteArray(200) { it.toByte() }) }
        assertFailsWith<ZimFormatException> { open(ByteArray(10)) }
    }

    @Test
    fun aFileCutShortIsRefused() {
        assertFailsWith<ZimFormatException> { open(original.copyOf(original.size / 2)) }
    }

    @Test
    fun anOlderVersionOfTheFormatIsRefused() {
        val version5 = original.copyOf().also { it[4] = 5 }

        assertFailsWith<ZimFormatException> { open(version5) }
    }

    // Whatever bytes are changed, reading every entry and searching either works or is a ZimFormatException:
    // never another exception, an endless loop or an allocation beyond the limits. The changes fall where the
    // structures are, at the start (header, MIME types, article clusters) and at the end (title list, entries
    // and pointers), not in the search indexes of Xapian in the middle, which the reader never opens.
    @Test
    fun anyDamageEndsInAZimFormatExceptionAtMost() =
        runTest {
            val structures =
                Arb.choice(
                    Arb.int(0 until START_BYTES),
                    Arb.int(original.size - END_BYTES until original.size),
                )
            val damage = Arb.list(Arb.pair(structures, Arb.byte()), 1..8)
            checkAll(1000, damage) { changes ->
                val bytes = original.copyOf()
                changes.forEach { (position, value) -> bytes[position] = value }
                readEverything(bytes)
            }
        }

    private fun readEverything(bytes: ByteArray) {
        val archive =
            try {
                open(bytes)
            } catch (expected: ZimFormatException) {
                return
            }
        archive.use {
            PATHS.forEach { path -> refusedIfBroken { it.entry(path)?.let(it::content) } }
            listOf("Title", "Language", "Date").forEach { name -> refusedIfBroken { it.metadata(name) } }
            listOf("Hipo", "a", "Á", "Primeros").forEach { text -> refusedIfBroken { it.searchTitles(text, 10) } }
            refusedIfBroken { it.mainPage()?.let(it::content) }
        }
    }

    private fun refusedIfBroken(read: () -> Any?) {
        try {
            read()
        } catch (expected: ZimFormatException) {
            return
        }
    }

    private companion object {
        const val START_BYTES = 4096
        const val END_BYTES = 1200
        val PATHS =
            listOf(
                "Agua_potable",
                "Deshidratación",
                "Hipo",
                "Hipotermia",
                "Hipotérmico",
                "Portada",
                "Primeros_auxilios",
                "Quemadura",
                "estilo.css",
                "icono.png",
                "Ácido",
            )
    }
}
