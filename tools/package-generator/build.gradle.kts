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
    // The reader of the approved list of the essential Wikipedia, shared with the app.
    implementation(project(":core:documents"))
    // The zstd of the computer, to check the essential Wikipedia with the reader of the app (decision 0022).
    implementation(libs.zstd.jni)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(testFixtures(project(":core:package-format")))
    testImplementation(testFixtures(project(":core:zim")))
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.test)
}
