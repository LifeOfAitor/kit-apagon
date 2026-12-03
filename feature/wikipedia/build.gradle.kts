plugins {
    alias(libs.plugins.kitapagon.android.library)
}

// The index shows the topics of the approved list, the copy people review (decision 0022).
abstract class CopyEssentialList : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val list: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copy() {
        val directory =
            outputDirectory
                .get()
                .dir("wikipedia")
                .asFile
                .apply { mkdirs() }
        list.get().asFile.copyTo(File(directory, "lista.md"), overwrite = true)
    }
}

val copyEssentialList =
    tasks.register<CopyEssentialList>("copyEssentialList") {
        list.set(rootProject.layout.projectDirectory.file("docs/wikipedia-esencial.md"))
        outputDirectory.set(layout.buildDirectory.dir("generated/essential-list"))
    }

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyEssentialList, CopyEssentialList::outputDirectory)
    }
}

android {
    defaultConfig {
        // zstd-jni reaches its classes from native code by their names, so R8 must keep them in the app.
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    // The screen is opened with a ZimArchive, so whoever opens it sees the reader too.
    api(project(":core:zim"))
    // Reads the approved list whose topics make the index.
    implementation(project(":core:documents"))
    // Downloads the optional packages of Kiwix in the background (decision 0022).
    implementation(project(":core:package-download"))
    implementation(libs.androidx.work.runtime)
    implementation(project(":core:ui"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // The Android build of zstd-jni: a native library for each processor, aligned to 16 KB pages (decision 0022).
    implementation(variantOf(libs.zstd.jni) { artifactType("aar") })
    // The test ZIM file and the zstd of the computer, where the tests run.
    testImplementation(testFixtures(project(":core:zim")))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.okhttp.mockwebserver3)
}
