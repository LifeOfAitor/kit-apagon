package io.github.lifeofaitor.kitapagon.core.language

import java.util.Locale

// Spanish and Basque write the decimals the same way, with a comma.
private val WITH_DECIMAL_COMMA = Locale.forLanguageTag("es-ES")
private const val BYTES_PER_MEGABYTE = 1_000_000.0
private const val BYTES_PER_GIGABYTE = 1_000_000_000.0
private const val WHOLE_MEGABYTES_FROM = 100 * BYTES_PER_MEGABYTE

/**
 * A size as people read it in Spain: "3,6 MB" for a map, "171 MB" for a larger file and "13,3 GB" for the whole
 * Wikipedia. Megabytes and gigabytes are of a thousand, as phones show the free space.
 */
fun readableSizeOf(bytes: Long): String =
    when {
        bytes < WHOLE_MEGABYTES_FROM -> String.format(WITH_DECIMAL_COMMA, "%.1f MB", bytes / BYTES_PER_MEGABYTE)
        bytes < BYTES_PER_GIGABYTE -> String.format(WITH_DECIMAL_COMMA, "%.0f MB", bytes / BYTES_PER_MEGABYTE)
        else -> String.format(WITH_DECIMAL_COMMA, "%.1f GB", bytes / BYTES_PER_GIGABYTE)
    }
