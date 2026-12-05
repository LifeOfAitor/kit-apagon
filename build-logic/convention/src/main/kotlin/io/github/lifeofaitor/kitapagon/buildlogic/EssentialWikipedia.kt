package io.github.lifeofaitor.kitapagon.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.StringReader
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import java.util.Properties

/**
 * The essential Wikipedia the app carries (decision 0022): the release of the data repository where it is kept for
 * good, and the size and SHA-256 that prove the downloaded file is that one.
 */
data class EssentialWikipediaPin(
    val url: URI,
    val sizeBytes: Long,
    val sha256: String,
) {
    companion object {
        private val SHA256 = Regex("^[0-9a-f]{64}$")

        /** Reads the properties file of the app. Throws IllegalArgumentException for a pin the build cannot trust. */
        fun parse(text: String): EssentialWikipediaPin {
            val properties = Properties().apply { load(StringReader(text)) }
            val url = properties.getProperty("url").orEmpty()
            val sizeBytes = properties.getProperty("size")?.toLongOrNull()
            val sha256 = properties.getProperty("sha256").orEmpty()
            require(url.startsWith("https://")) { "The essential Wikipedia must be downloaded over https: $url" }
            require(sizeBytes != null && sizeBytes > 0) { "The essential Wikipedia needs its size in bytes." }
            require(SHA256.matches(sha256)) { "The essential Wikipedia needs its SHA-256 in lowercase hexadecimal." }
            return EssentialWikipediaPin(URI(url), sizeBytes, sha256)
        }
    }
}

/** Downloads a file and keeps it only when it has exactly the size and the SHA-256 of the pin. */
class VerifiedDownload(
    private val client: HttpClient = defaultClient(),
) {
    /**
     * Writes the file to [target]. A failure leaves nothing behind. When the network fails the message says
     * "Could not reach" or gives the status code, which scripts/run-with-download-retries.sh repeats; a file that is
     * not the pinned one is never repeated.
     */
    fun fetch(
        pin: EssentialWikipediaPin,
        target: File,
    ) {
        val partial = File(target.parentFile, "${target.name}.part")
        try {
            val sha256 = download(pin, partial)
            if (sha256 != pin.sha256) {
                throw GradleException("${pin.url} is not the pinned file: its SHA-256 is $sha256, not ${pin.sha256}.")
            }
            Files.move(partial.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            partial.delete()
        }
    }

    private fun download(
        pin: EssentialWikipediaPin,
        partial: File,
    ): String {
        val request =
            HttpRequest
                .newBuilder(pin.url)
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .build()
        val response =
            try {
                client.send(request, HttpResponse.BodyHandlers.ofInputStream())
            } catch (unreachable: IOException) {
                throw GradleException("Could not reach ${pin.url.host}: $unreachable", unreachable)
            }
        response.body().use { body ->
            if (response.statusCode() != HTTP_OK) {
                throw GradleException("Received status code ${response.statusCode()} from ${pin.url}")
            }
            return copyChecking(body, partial, pin)
        }
    }

    // Stops as soon as the file is larger than the pin, instead of downloading whatever the server sends.
    private fun copyChecking(
        body: InputStream,
        partial: File,
        pin: EssentialWikipediaPin,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var copied = 0L
        val buffer = ByteArray(BUFFER_SIZE)
        partial.outputStream().use { output ->
            var read = readFrom(body, buffer, pin)
            while (read >= 0 && copied + read <= pin.sizeBytes) {
                copied += read
                digest.update(buffer, 0, read)
                output.write(buffer, 0, read)
                read = readFrom(body, buffer, pin)
            }
            if (read >= 0) throw GradleException("${pin.url} is larger than ${pin.sizeBytes} bytes.")
        }
        if (copied != pin.sizeBytes) throw GradleException("${pin.url} has $copied bytes, not ${pin.sizeBytes}.")
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun readFrom(
        body: InputStream,
        buffer: ByteArray,
        pin: EssentialWikipediaPin,
    ): Int =
        try {
            body.read(buffer)
        } catch (interrupted: IOException) {
            throw GradleException("Could not reach ${pin.url.host}: $interrupted", interrupted)
        }

    private companion object {
        const val HTTP_OK = 200
        const val BUFFER_SIZE = 64 * 1024
        const val USER_AGENT = "KitApagon-compilacion"
        val REQUEST_TIMEOUT: Duration = Duration.ofMinutes(5)
        val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(30)

        // GitHub answers the address of a release with a redirect to the place that stores the file.
        fun defaultClient(): HttpClient =
            HttpClient
                .newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(CONNECT_TIMEOUT)
                .build()
    }
}

/** Puts the pinned essential Wikipedia among the assets of the app, as wikipedia/esencial.zim. */
@CacheableTask
abstract class FetchEssentialWikipedia : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val pinFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun fetch() {
        val pin = EssentialWikipediaPin.parse(pinFile.get().asFile.readText())
        val directory =
            outputDirectory
                .get()
                .dir(ASSET_DIRECTORY)
                .asFile
                .apply { mkdirs() }
        VerifiedDownload().fetch(pin, File(directory, ASSET_NAME))
    }

    companion object {
        const val ASSET_DIRECTORY = "wikipedia"
        const val ASSET_NAME = "esencial.zim"
    }
}
