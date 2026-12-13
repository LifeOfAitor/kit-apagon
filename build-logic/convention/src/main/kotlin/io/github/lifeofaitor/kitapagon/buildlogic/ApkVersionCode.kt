package io.github.lifeofaitor.kitapagon.buildlogic

/**
 * The version code of the APK of each processor architecture: the number of the release and, as its last digit, the
 * architecture (decision 0028). F-Droid needs a different code for each APK, in this order, so a phone that can run
 * two of them is offered the better one.
 */
object ApkVersionCode {
    // 3 stays free for x86, which the app does not support: F-Droid places it between arm64-v8a and x86_64.
    private val digitOfArchitecture = mapOf("armeabi-v7a" to 1, "arm64-v8a" to 2, "x86_64" to 4)

    /** The architectures with an APK of their own. */
    val architectures: Set<String> = digitOfArchitecture.keys

    fun of(
        releaseNumber: Int,
        architecture: String,
    ): Int {
        require(releaseNumber > 0) { "The first release is number 1, not $releaseNumber." }
        val digit = requireNotNull(digitOfArchitecture[architecture]) { "$architecture has no digit (decision 0028)." }
        return releaseNumber * CODES_PER_RELEASE + digit
    }

    private const val CODES_PER_RELEASE = 10
}
