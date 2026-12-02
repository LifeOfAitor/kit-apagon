plugins {
    alias(libs.plugins.kitapagon.kotlin.library)
}

dependencies {
    // The reader only needs a zstd decompressor through ZstdDecompressor; the app gives the Android one. The tests
    // use the same library for the computer.
    testImplementation(libs.zstd.jni)
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.test)
}
