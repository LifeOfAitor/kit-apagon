package io.github.lifeofaitor.kitapagon.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Reads the mapping that R8 writes for the release build to prove that the IDN table of OkHttp stays out of its
 * hostname code: inlined there, the JIT of some phones compiles that method wrongly and the app dies (decision 0027).
 * The rule that keeps it out lives in app/proguard-rules.pro; this catches an update of OkHttp or R8 that undoes it.
 */
object OkHttpHostnameInlining {
    const val HOSTNAME_CLASS = "okhttp3.internal._HostnamesCommonKt"
    private const val IDN_PACKAGE = "okhttp3.internal.idn."

    /**
     * Why the release build cannot be trusted, or null when nothing of the IDN table is inlined into the hostname
     * code.
     */
    fun problemIn(mapping: Sequence<String>): String? {
        val hostnameLines =
            linesOfClass(mapping, HOSTNAME_CLASS)
                ?: return "R8 no longer lists $HOSTNAME_CLASS: check the OkHttp rule of decision 0027."
        return hostnameLines
            .firstOrNull { IDN_PACKAGE in it }
            ?.let { "R8 inlined the IDN table of OkHttp into its hostname code again (decision 0027): ${it.trim()}" }
    }

    // A class starts at an unindented line, "name -> new name:". What R8 kept of it and inlined into it follows on
    // indented lines, and its comments on lines that start with #.
    private fun linesOfClass(
        mapping: Sequence<String>,
        className: String,
    ): List<String>? {
        val fromTheClass = mapping.dropWhile { !it.startsWith("$className -> ") }.iterator()
        if (!fromTheClass.hasNext()) return null
        fromTheClass.next()
        return fromTheClass.asSequence().takeWhile { it.startsWith(" ") || it.startsWith("#") }.toList()
    }
}

/** Fails the build when the release mapping shows the IDN table of OkHttp inlined into its hostname code. */
@CacheableTask
abstract class CheckOkHttpHostnameInlining : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mappingFile: RegularFileProperty

    /** Written only when the check passes, so that Gradle does not repeat it for the same mapping. */
    @get:OutputFile
    abstract val resultFile: RegularFileProperty

    @TaskAction
    fun check() {
        val problem = mappingFile.get().asFile.useLines(block = OkHttpHostnameInlining::problemIn)
        if (problem != null) throw GradleException(problem)
        resultFile.get().asFile.writeText("The IDN table of OkHttp is not inlined into its hostname code.\n")
    }
}
