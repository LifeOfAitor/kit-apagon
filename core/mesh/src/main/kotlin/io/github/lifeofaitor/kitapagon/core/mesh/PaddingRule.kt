package io.github.lifeofaitor.kitapagon.core.mesh

private val IOS_BLOCK_SIZES = listOf(256, 512, 768, 1024, 1280, 1536, 1792, 2048)
private val ANDROID_BLOCK_SIZES = listOf(256, 512, 1024, 2048)
private const val ANDROID_BLOCK_OVERHEAD = 16

/** The pad length must fit in the byte that every pad byte repeats. */
private const val MAX_PADDING = 255

/**
 * How BitChat pads a frame up to a block size, repeating the number of pad bytes in each of them (PKCS#7 style).
 * Signatures cover the padded frame, and the iOS app (`MessagePadding.swift`) and the Android app
 * (`MessagePadding.kt`) choose the block differently for some sizes, so a signature is checked with both
 * (investigación 14).
 */
enum class PaddingRule(
    private val blockSizes: List<Int>,
    private val overheadBeforeChoosing: Int,
) {
    IOS(IOS_BLOCK_SIZES, 0),
    ANDROID(ANDROID_BLOCK_SIZES, ANDROID_BLOCK_OVERHEAD),
    ;

    fun pad(frame: ByteArray): ByteArray {
        val block = blockSizes.firstOrNull { frame.size + overheadBeforeChoosing <= it } ?: return frame
        val padding = block - frame.size
        return if (padding in 1..MAX_PADDING) frame + ByteArray(padding) { padding.toByte() } else frame
    }
}
