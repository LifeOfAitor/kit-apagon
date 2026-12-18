plugins {
    alias(libs.plugins.kitapagon.android.library)
}

dependencies {
    api(project(":core:language"))
}

// A test reads the code of every module, so a colour written outside the theme fails the build (decision 0030).
val interfaceCode =
    rootProject.fileTree(rootDir) {
        include("app/src/main/**/*.kt", "core/*/src/main/**/*.kt", "feature/*/src/main/**/*.kt")
    }

tasks.withType<Test>().configureEach {
    inputs.files(interfaceCode).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("kitapagon.repository", rootDir.absolutePath)
}
