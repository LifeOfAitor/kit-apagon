plugins {
    alias(libs.plugins.kitapagon.kotlin.library)
    application
}

application {
    mainClass.set("io.github.lifeofaitor.kitapagon.tools.packagegenerator.PackageGeneratorKt")
}

dependencies {
    implementation(project(":core:package-format"))
    implementation(project(":core:zim"))
    // The zstd of the computer, to check the essential Wikipedia with the reader of the app (decision 0022).
    implementation(libs.zstd.jni)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(testFixtures(project(":core:package-format")))
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.test)
}

// Some tests read the approved list of the essential Wikipedia and the ZIM file of core:zim: a change to either
// has to run them again.
tasks.test {
    inputs.file(rootProject.file("docs/wikipedia-esencial.md"))
    inputs.file(rootProject.file("core/zim/src/test/resources/prueba.zim"))
}
