plugins {
    alias(libs.plugins.kitapagon.kotlin.library)
}

dependencies {
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.test)
}

// A test reads the interface texts of every module, so a text missing in one of the languages fails the build
// (decision 0029).
val interfaceTexts =
    rootProject.fileTree(rootDir) {
        include("app/src/main/res/values*/strings.xml", "*/*/src/main/res/values*/strings.xml")
    }

tasks.test {
    inputs.files(interfaceTexts).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("kitapagon.repository", rootDir.absolutePath)
}
