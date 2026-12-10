plugins {
    alias(libs.plugins.kitapagon.android.library)
}

// The guide has one copy, docs/guia, which is the one people review and the tests check against the
// register of sources; the app shows that copy (decision 0019). The battery tips, which have no sources, are
// copied the same way from docs/consejos (decision 0026).
abstract class CopyTexts : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val texts: DirectoryProperty

    @get:Input
    abstract val assetDirectory: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copy() {
        val directory = outputDirectory.get().dir(assetDirectory.get()).asFile
        directory.deleteRecursively()
        directory.mkdirs()
        texts
            .get()
            .asFile
            .listFiles()
            .orEmpty()
            .filter { it.isFile }
            .forEach { it.copyTo(File(directory, it.name)) }
    }
}

fun copyTextsFrom(
    repositoryDirectory: String,
    assetDirectory: String,
) = tasks.register<CopyTexts>("copyTextsOf${assetDirectory.replaceFirstChar(Char::uppercase)}") {
    texts.set(rootProject.layout.projectDirectory.dir(repositoryDirectory))
    this.assetDirectory.set(assetDirectory)
    outputDirectory.set(layout.buildDirectory.dir("generated/texts-$assetDirectory"))
}

val copyGuideTexts = copyTextsFrom("docs/guia", assetDirectory = "guia")
val copyTipsTexts = copyTextsFrom("docs/consejos", assetDirectory = "consejos")

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyGuideTexts, CopyTexts::outputDirectory)
        variant.sources.assets?.addGeneratedSourceDirectory(copyTipsTexts, CopyTexts::outputDirectory)
    }
}

dependencies {
    implementation(project(":core:documents"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.activity.compose)
}
