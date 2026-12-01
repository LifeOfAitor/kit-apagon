plugins {
    alias(libs.plugins.kitapagon.kotlin.library)
}

dependencies {
    implementation(libs.bouncycastle.bcprov)
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.test)
}
