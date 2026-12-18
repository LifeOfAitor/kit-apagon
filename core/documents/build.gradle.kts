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
    // A test reads the approved list of the essential Wikipedia too (decision 0022).
    inputs
        .file(rootProject.layout.projectDirectory.file("docs/wikipedia-esencial.md"))
        .withPathSensitivity(PathSensitivity.NONE)
    // And the tips and the privacy policy, to compare each document with its translation (decision 0029).
    val docs = rootProject.layout.projectDirectory.dir("docs")
    inputs.dir(docs.dir("consejos")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs
        .files(docs.file("privacidad.md"), docs.file("privacidad.eu.md"))
        .withPathSensitivity(PathSensitivity.NAME_ONLY)
    systemProperty("kitapagon.docs", docs.asFile.absolutePath)
    systemProperty("kitapagon.guide", guide.asFile.absolutePath)
    systemProperty("kitapagon.sourcesRegister", sourcesRegister.asFile.absolutePath)
}
