package io.github.lifeofaitor.kitapagon.buildlogic

import com.sun.net.httpserver.HttpServer
import org.gradle.api.GradleException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URI
import java.security.MessageDigest

class EssentialWikipediaTest {
    @TempDir
    lateinit var temporaryDirectory: File

    private val zim = "ZIM de prueba".toByteArray()
    private val zimSha256 = sha256Of(zim)
    private val server =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            answer("/esencial.zim", 200, zim)
            answer("/ocupado.zim", 503, "Service Unavailable".toByteArray())
            createContext("/redirigido.zim") { exchange ->
                exchange.responseHeaders.add("Location", "/esencial.zim")
                exchange.sendResponseHeaders(302, -1)
                exchange.close()
            }
            start()
        }
    private val target by lazy { File(temporaryDirectory, "esencial.zim") }

    @AfterEach
    fun stopServer() = server.stop(0)

    @Test
    fun readsThePinOfTheApp() {
        val pin =
            EssentialWikipediaPin.parse(
                """
                # A comment, as the file of the app has.
                url=https://github.com/LifeOfAitor/kit-apagon-datos/releases/download/wikipedia-esencial-2026-12-03/wikipedia-esencial-2026-12-03.zim
                size=4255436
                sha256=$zimSha256
                """.trimIndent(),
            )

        assertEquals(4_255_436L, pin.sizeBytes)
        assertEquals(zimSha256, pin.sha256)
        assertEquals("github.com", pin.url.host)
    }

    @Test
    fun theFileOfTheAppIsAPinTheBuildTrusts() {
        // Tests run from the folder of the module.
        val pin = EssentialWikipediaPin.parse(File("../../app/wikipedia-esencial.properties").readText())

        assertTrue(pin.url.path.endsWith(".zim"))
    }

    @Test
    fun refusesAPinItCannotTrust() {
        val valid = "url=https://example.org/esencial.zim\nsize=13\nsha256=$zimSha256"
        val broken =
            listOf(
                valid.replace("https://", "http://"),
                valid.replace("size=13", "size=0"),
                valid.replace("size=13\n", ""),
                valid.replace(zimSha256, zimSha256.uppercase()),
                valid.replace(zimSha256, zimSha256.drop(1)),
            )

        broken.forEach { text ->
            assertThrows(IllegalArgumentException::class.java) { EssentialWikipediaPin.parse(text) }
        }
    }

    @Test
    fun keepsTheFileWhenItIsThePinnedOne() {
        VerifiedDownload().fetch(pinOf("/esencial.zim"), target)

        assertArrayEquals(zim, target.readBytes())
        assertNothingLeftButTheTarget()
    }

    @Test
    fun followsTheRedirectOfGitHubToTheFile() {
        VerifiedDownload().fetch(pinOf("/redirigido.zim"), target)

        assertArrayEquals(zim, target.readBytes())
    }

    @Test
    fun refusesAnotherFileAndLeavesNothingBehind() {
        val error =
            assertThrows(GradleException::class.java) {
                VerifiedDownload().fetch(pinOf("/esencial.zim").copy(sha256 = "0".repeat(64)), target)
            }

        assertTrue(error.message!!.contains("is not the pinned file"), error.message)
        assertFalse(target.exists())
        assertEquals(emptyList<String>(), temporaryDirectory.list()!!.toList())
    }

    @Test
    fun refusesAFileLargerOrShorterThanThePin() {
        val larger = pinOf("/esencial.zim").copy(sizeBytes = zim.size - 1L)
        val shorter = pinOf("/esencial.zim").copy(sizeBytes = zim.size + 1L)

        val largerError = assertThrows(GradleException::class.java) { VerifiedDownload().fetch(larger, target) }
        val shorterError = assertThrows(GradleException::class.java) { VerifiedDownload().fetch(shorter, target) }

        assertTrue(largerError.message!!.contains("is larger than"), largerError.message)
        assertTrue(shorterError.message!!.contains("has ${zim.size} bytes"), shorterError.message)
        assertEquals(emptyList<String>(), temporaryDirectory.list()!!.toList())
    }

    @Test
    fun aBusyServerIsReportedAsTheRetriesOfTheBuildExpect() {
        val error =
            assertThrows(GradleException::class.java) { VerifiedDownload().fetch(pinOf("/ocupado.zim"), target) }

        assertTrue(error.message!!.startsWith("Received status code 503"), error.message)
        assertFalse(target.exists())
    }

    @Test
    fun anUnreachableServerIsReportedAsTheRetriesOfTheBuildExpect() {
        // A port that was free a moment ago: nothing listens on it, so the connection is refused at once.
        val port = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { it.localPort }
        val pin = EssentialWikipediaPin(URI("http://127.0.0.1:$port/esencial.zim"), zim.size.toLong(), zimSha256)

        val error = assertThrows(GradleException::class.java) { VerifiedDownload().fetch(pin, target) }

        assertTrue(error.message!!.startsWith("Could not reach 127.0.0.1"), error.message)
        assertFalse(target.exists())
    }

    // The build only accepts https; the local server of the tests is http, so the pin is built directly.
    private fun pinOf(path: String) =
        EssentialWikipediaPin(URI("http://127.0.0.1:${server.address.port}$path"), zim.size.toLong(), zimSha256)

    private fun assertNothingLeftButTheTarget() =
        assertEquals(listOf(target.name), temporaryDirectory.list()!!.toList())

    private fun HttpServer.answer(
        path: String,
        status: Int,
        body: ByteArray,
    ) {
        createContext(path) { exchange ->
            exchange.sendResponseHeaders(status, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
    }

    private fun sha256Of(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
