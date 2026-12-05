package io.github.lifeofaitor.kitapagon.feature.wikipedia

import java.net.URI
import java.net.URISyntaxException

/**
 * The addresses the reading view gives to the entries of the archive. The domain ends in .invalid, which no server
 * can ever have (RFC 2606): even a request that escaped the view could not reach the network.
 */
object WikipediaAddresses {
    private const val SCHEME = "https"
    private const val HOST = "wikipedia.invalid"

    fun of(path: String): String = URI(SCHEME, HOST, "/$path", null).toASCIIString()

    /** The path of the entry an address points to, or null for an address outside the archive. */
    fun pathOf(url: String): String? =
        try {
            URI(url).takeIf { it.scheme == SCHEME && it.host == HOST }?.path?.removePrefix("/")
        } catch (expectedForAddressesOfOtherKinds: URISyntaxException) {
            null
        }
}
