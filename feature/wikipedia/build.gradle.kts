plugins {
    alias(libs.plugins.kitapagon.android.library)
}

android {
    defaultConfig {
        // zstd-jni reaches its classes from native code by their names, so R8 must keep them in the app.
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    // The screen is opened with a ZimArchive, so whoever opens it sees the reader too.
    api(project(":core:zim"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // The Android build of zstd-jni: a native library for each processor, aligned to 16 KB pages (decision 0022).
    implementation(variantOf(libs.zstd.jni) { artifactType("aar") })
    // The test ZIM file and the zstd of the computer, where the tests run.
    testImplementation(testFixtures(project(":core:zim")))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
