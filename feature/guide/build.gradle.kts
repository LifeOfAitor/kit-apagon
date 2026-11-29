plugins {
    alias(libs.plugins.kitapagon.android.library)
}

// The guide has one copy, docs/guia, which is the one people review and the tests check against the
// register of sources; the app shows that copy (decision 0019).
abstract class CopyGuideTexts : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val guide: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copy() {
        val directory = outputDirectory.get().dir("guia").asFile
        directory.deleteRecursively()
        directory.mkdirs()
        guide
            .get()
            .asFile
            .listFiles()
            .orEmpty()
            .filter { it.isFile }
            .forEach { it.copyTo(File(directory, it.name)) }
    }
}

val copyGuideTexts =
    tasks.register<CopyGuideTexts>("copyGuideTexts") {
        guide.set(rootProject.layout.projectDirectory.dir("docs/guia"))
        outputDirectory.set(layout.buildDirectory.dir("generated/guide-texts"))
    }

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyGuideTexts, CopyGuideTexts::outputDirectory)
    }
}

dependencies {
    implementation(project(":core:documents"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.activity.compose)
}
