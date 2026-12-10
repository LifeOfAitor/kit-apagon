package io.github.lifeofaitor.kitapagon.buildlogic

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The excerpts copy the shape of the mapping R8 9.5 wrote for the release build of the app, with and without the rule.
class OkHttpHostnameInliningTest {
    private val start =
        """
        # compiler: R8
        # min_api: 26
        okhttp3.internal._HostnamesCommonKt -> r93:
        # {"id":"sourceFile","fileName":"-HostnamesCommon.kt"}
            kotlin.text.Regex VERIFY_AS_IP_ADDRESS -> a
              # {"id":"com.android.tools.r8.residualsignature","signature":"Ly52;"}
            470:512:int okio.Buffer.readUtf8CodePoint():1127:1127 -> b
            470:512:java.lang.String idnToAscii(java.lang.String):320 -> b
            470:512:java.lang.String toCanonicalHost(java.lang.String):306 -> b
        """.trimIndent()

    private val tableInlined =
        """
        517:518:okhttp3.internal.idn.IdnaMappingTable okhttp3.internal.idn.IdnaMappingTableInstanceKt.getIDNA_MAPPING_TABLE():3:3 -> b
        517:518:java.lang.String idnToAscii(java.lang.String):321 -> b
        532:537:boolean okhttp3.internal.idn.IdnaMappingTable.map(int,okio.BufferedSink):120 -> b
        """.trimIndent().prependIndent("    ")

    private val tableInItsOwnClass =
        """
        okhttp3.internal.idn.IdnaMappingTable -> mr0:
            1:6:boolean map(int,okio.BufferedSink):120:120 -> a
        """.trimIndent()

    @Test
    fun acceptsTheHostnameCodeWithTheTableInItsOwnClass() {
        assertNull(OkHttpHostnameInlining.problemIn(mappingOf(start, tableInItsOwnClass)))
    }

    @Test
    fun refusesTheTableInlinedIntoTheHostnameCode() {
        val problem = OkHttpHostnameInlining.problemIn(mappingOf(start, tableInlined, tableInItsOwnClass))

        assertTrue(problem!!.contains("getIDNA_MAPPING_TABLE"), problem)
    }

    @Test
    fun refusesTheTableInlinedAfterTheCommentOfAMember() {
        val comment = """      # {"id":"com.android.tools.r8.residualsignature","signature":"(I)I"}"""

        assertTrue(OkHttpHostnameInlining.problemIn(mappingOf(start, comment, tableInlined)) != null)
    }

    @Test
    fun ignoresTheTableInlinedIntoAnotherClass() {
        val otherClass =
            """
            okhttp3.internal.url._UrlKt -> s93:
                1:6:int okhttp3.internal.idn.IdnaMappingTableKt.read14BitInt(java.lang.String,int):272:272 -> Q
            """.trimIndent()

        assertNull(OkHttpHostnameInlining.problemIn(mappingOf(start, otherClass)))
    }

    @Test
    fun refusesAMappingWithoutTheHostnameCode() {
        val problem = OkHttpHostnameInlining.problemIn(mappingOf(tableInItsOwnClass))

        assertTrue(problem!!.contains(OkHttpHostnameInlining.HOSTNAME_CLASS), problem)
    }

    private fun mappingOf(vararg parts: String) = parts.joinToString("\n").lineSequence()
}
