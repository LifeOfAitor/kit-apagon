plugins {
    alias(libs.plugins.kitapagon.android.library)
}

dependencies {
    implementation(project(":core:mesh"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}
