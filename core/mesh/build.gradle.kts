plugins {
    alias(libs.plugins.kitapagon.kotlin.library)
}

dependencies {
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.test)
}
