plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    compileOnly(libs.kover.gradle.plugin)
    // JUnit alone, without kotlin-test: the Kotlin of kotlin-dsl is older than the one of the project and cannot
    // read its libraries.
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    // A test checks the pin of the essential Wikipedia that the app carries.
    inputs.file(rootProject.file("../app/wikipedia-esencial.properties"))
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id =
                libs.plugins.kitapagon.android.application
                    .get()
                    .pluginId
            implementationClass = "io.github.lifeofaitor.kitapagon.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id =
                libs.plugins.kitapagon.android.library
                    .get()
                    .pluginId
            implementationClass = "io.github.lifeofaitor.kitapagon.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("kotlinLibrary") {
            id =
                libs.plugins.kitapagon.kotlin.library
                    .get()
                    .pluginId
            implementationClass = "io.github.lifeofaitor.kitapagon.buildlogic.KotlinLibraryConventionPlugin"
        }
    }
}
