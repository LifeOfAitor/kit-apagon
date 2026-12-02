package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import java.io.File
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest

/** The lowercase hexadecimal SHA-256 of the file, read in pieces: a ZIM file can be large. */
fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input -> DigestInputStream(input, digest).use { it.copyTo(OutputStream.nullOutputStream()) } }
    return digest.digest().toHexString()
}
