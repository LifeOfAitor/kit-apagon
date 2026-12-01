package io.github.lifeofaitor.kitapagon.core.mesh

/** Lowercase hexadecimal, as BitChat writes peer identifiers. */
internal fun ByteArray.toHex(): String = joinToString(separator = "") { "%02x".format(it) }
