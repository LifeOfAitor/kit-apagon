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
    testImplementation(testFixtures(project(":core:zim")))
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.test)
}

// A test reads the approved list of the essential Wikipedia: a change to it has to run the tests again.
tasks.test {
    inputs.file(rootProject.file("docs/wikipedia-esencial.md"))
}
