plugins {
    alias(libs.plugins.kitapagon.kotlin.library)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
}

// The tests read the guide that people review, in docs/guia, and the register of its sources, so a line
// without a reviewed source fails the build (decision 0019).
tasks.test {
    val guide = rootProject.layout.projectDirectory.dir("docs/guia")
    val sourcesRegister = rootProject.layout.projectDirectory.file("docs/FUENTES.md")
    inputs.dir(guide).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(sourcesRegister).withPathSensitivity(PathSensitivity.NONE)
    systemProperty("kitapagon.guide", guide.asFile.absolutePath)
    systemProperty("kitapagon.sourcesRegister", sourcesRegister.asFile.absolutePath)
}
