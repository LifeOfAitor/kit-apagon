plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kover) apply false
}

buildscript {
    dependencies {
        // Makes the built-in Kotlin support of the Android Gradle plugin use the Kotlin version
        // fixed in the version catalog instead of the older one it bundles.
        classpath(libs.kotlin.gradle.plugin)
    }
}

val ktlintClasspath: Configuration = configurations.create("ktlintClasspath")
val detektClasspath: Configuration = configurations.create("detektClasspath")

dependencies {
    ktlintClasspath(libs.ktlint.cli) {
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }
    detektClasspath(libs.detekt.cli)
}

// The checkers receive the list of files instead of globs or folders: given those, ktlint and detekt walked the
// whole repository, build folders included, and failed now and then with NoSuchFileException while other tasks of
// the same build were writing there. Gradle skips the excluded folders without entering them.
val kotlinSourceFiles: FileTree =
    fileTree(rootDir) {
        include("**/src/**/*.kt", "**/*.gradle.kts")
        exclude("**/build/**", "**/.*/**")
    }

// The providers are built outside the task blocks so that the configuration cache stores the file tree they read
// and not the whole build script.
fun relativePathsOf(
    files: FileTree,
    root: File,
): CommandLineArgumentProvider = CommandLineArgumentProvider { files.map { it.relativeTo(root).path } }

fun detektInputOf(
    files: FileTree,
    root: File,
): CommandLineArgumentProvider =
    CommandLineArgumentProvider { listOf("--input", files.joinToString(",") { it.relativeTo(root).path }) }

val ktlintCheck =
    tasks.register<JavaExec>("ktlintCheck") {
        group = "verification"
        description = "Checks Kotlin code formatting with ktlint."
        classpath = ktlintClasspath
        mainClass.set("com.pinterest.ktlint.Main")
        jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
        argumentProviders.add(relativePathsOf(kotlinSourceFiles, rootDir))
    }

val ktlintFormat =
    tasks.register<JavaExec>("ktlintFormat") {
        group = "formatting"
        description = "Fixes Kotlin code formatting with ktlint."
        classpath = ktlintClasspath
        mainClass.set("com.pinterest.ktlint.Main")
        jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
        args("--format")
        argumentProviders.add(relativePathsOf(kotlinSourceFiles, rootDir))
    }

// detekt runs as a standalone tool instead of a Gradle plugin, so its outdated embedded Kotlin
// compiler never constrains the Kotlin version of the project (decision 0008).
val detektCheck =
    tasks.register<JavaExec>("detektCheck") {
        group = "verification"
        description = "Checks clean code rules with detekt."
        classpath = detektClasspath
        mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
        args(
            "--config",
            file("config/detekt/detekt.yml").absolutePath,
            "--build-upon-default-config",
        )
        argumentProviders.add(detektInputOf(kotlinSourceFiles, rootDir))
    }

val noEmojiCheck =
    tasks.register<Exec>("noEmojiCheck") {
        group = "verification"
        description = "Fails if any tracked file contains an emoji."
        commandLine("scripts/check-no-emoji.sh")
    }

val downloadRetriesScriptTests =
    tasks.register<Exec>("downloadRetriesScriptTests") {
        group = "verification"
        description = "Runs the tests of the script that repeats the checks when a download fails."
        commandLine("scripts/tests/run-with-download-retries-test.sh")
    }

val monthlyPublicationScriptTests =
    tasks.register<Exec>("monthlyPublicationScriptTests") {
        group = "verification"
        description = "Runs the tests of the script that publishes the packages every month."
        commandLine("scripts/tests/publish-monthly-packages-test.sh")
    }

val monthCheckScriptTests =
    tasks.register<Exec>("monthCheckScriptTests") {
        group = "verification"
        description = "Runs the tests of the script that tells whether a month is already published."
        commandLine("scripts/tests/month-is-published-test.sh")
    }

val releaseCheckScriptTests =
    tasks.register<Exec>("releaseCheckScriptTests") {
        group = "verification"
        description = "Runs the tests of the script that checks whether a tag can become a version."
        commandLine("scripts/tests/check-release-test.sh")
    }

val releaseDraftScriptTests =
    tasks.register<Exec>("releaseDraftScriptTests") {
        group = "verification"
        description = "Runs the tests of the script that signs a version and leaves it in a draft."
        commandLine("scripts/tests/draft-release-test.sh")
    }

val scriptTests =
    tasks.register("scriptTests") {
        group = "verification"
        description = "Runs the tests of the shell scripts."
        dependsOn(
            downloadRetriesScriptTests,
            monthlyPublicationScriptTests,
            monthCheckScriptTests,
            releaseCheckScriptTests,
            releaseDraftScriptTests,
        )
    }

tasks.register("verifyAll") {
    group = "verification"
    description = "Runs every check required before merging: format, clean code, emojis, lint, tests and release build."
    dependsOn(
        ktlintCheck,
        detektCheck,
        noEmojiCheck,
        scriptTests,
        // The application lint also checks every module it depends on (checkDependencies).
        ":app:lint",
        // Fails if a library of the app has a license that is not allowed (decision 0018).
        ":app:licensee",
        ":app:assembleRelease",
        // Fails if R8 inlines the IDN table of OkHttp into its hostname code again (decision 0027).
        ":app:checkOkHttpHostnameInlining",
        // The tasks of the build itself, such as the download of the essential Wikipedia (decision 0022).
        gradle.includedBuild("build-logic").task(":convention:test"),
    )
    // The tests of every module, found from its plugin instead of a list written by hand, which left out the
    // tests of core:zim and feature:mesh. Those of core:documents also check the guide against the register of
    // its sources (decision 0019).
    subprojects.forEach { module ->
        module.plugins.withId("org.jetbrains.kotlin.jvm") {
            dependsOn("${module.path}:test", "${module.path}:koverVerify")
        }
        module.plugins.withId("com.android.library") { dependsOn("${module.path}:testDebugUnitTest") }
        module.plugins.withId("com.android.application") { dependsOn("${module.path}:testDebugUnitTest") }
    }
}
