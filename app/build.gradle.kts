import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.FilterConfiguration.FilterType
import io.github.lifeofaitor.kitapagon.buildlogic.ApkVersionCode
import io.github.lifeofaitor.kitapagon.buildlogic.CheckOkHttpHostnameInlining
import io.github.lifeofaitor.kitapagon.buildlogic.FetchEssentialWikipedia

plugins {
    alias(libs.plugins.kitapagon.android.application)
    alias(libs.plugins.licensee)
}

// Every library that reaches the user must have one of these licenses, or the build fails; the report
// becomes the list of the About screen (decision 0018). Adding a license is a decision of the owner.
licensee {
    allow("Apache-2.0")
    allow("MIT")
    allow("BSD-2-Clause")
    allow("BSD-3-Clause")
    // Bouncy Castle publishes its licence as a page of its own, which Licensee cannot match: the text is the MIT
    // licence word for word with its own copyright holder, and its site asks to read it as MIT (decision 0021).
    allowUrl("https://www.bouncycastle.org/licence.html") {
        because("The text is the MIT licence (decision 0021).")
    }
    bundleAndroidAsset.set(true)
    androidAssetReportPath.set("acerca-de/librerias.json")
}

// The license of the app and its privacy policy, in each language, have one copy each in the repository; the app shows
// that copy.
abstract class CopyAboutTexts : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val appLicense: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val privacyPolicies: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copy() {
        val directory =
            outputDirectory
                .get()
                .dir("acerca-de")
                .asFile
                .apply { mkdirs() }
        appLicense.get().asFile.copyTo(File(directory, "gpl-3.0.txt"), overwrite = true)
        privacyPolicies.forEach { it.copyTo(File(directory, it.name), overwrite = true) }
    }
}

val copyAboutTexts =
    tasks.register<CopyAboutTexts>("copyAboutTexts") {
        appLicense.set(rootProject.layout.projectDirectory.file("LICENSE"))
        privacyPolicies.from(rootProject.files("docs/privacidad.md", "docs/privacidad.eu.md"))
        outputDirectory.set(layout.buildDirectory.dir("generated/about-texts"))
    }

// The essential Wikipedia goes inside the app (decision 0022), downloaded from the release where it is kept for good
// and checked with the size and SHA-256 fixed in wikipedia-esencial.properties. Git does not hold the file.
val fetchEssentialWikipedia =
    tasks.register<FetchEssentialWikipedia>("fetchEssentialWikipedia") {
        pinFile.set(layout.projectDirectory.file("wikipedia-esencial.properties"))
        outputDirectory.set(layout.buildDirectory.dir("generated/essential-wikipedia"))
    }

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyAboutTexts, CopyAboutTexts::outputDirectory)
        variant.sources.assets?.addGeneratedSourceDirectory(
            fetchEssentialWikipedia,
            FetchEssentialWikipedia::outputDirectory,
        )
        variant.outputs.forEach { output ->
            val architecture = output.filters.single { it.filterType == FilterType.ABI }.identifier
            output.versionCode.set(ApkVersionCode.of(releaseNumber = output.versionCode.get(), architecture))
        }
    }
    // The rule of proguard-rules.pro must keep working after an update of OkHttp or R8 (decision 0027).
    onVariants(selector().withBuildType("release")) { variant ->
        tasks.register<CheckOkHttpHostnameInlining>("checkOkHttpHostnameInlining") {
            mappingFile.set(variant.artifacts.get(SingleArtifact.OBFUSCATION_MAPPING_FILE))
            resultFile.set(layout.buildDirectory.file("okhttp-hostname-inlining.txt"))
        }
    }
}

android {
    namespace = "io.github.lifeofaitor.kitapagon.app"

    // The About screen shows the version of the app (decision 0018).
    buildFeatures.buildConfig = true

    // The reader opens the essential Wikipedia in place, which needs it stored without compression; its articles
    // are already compressed inside.
    androidResources {
        noCompress += "zim"
        // Only the languages of the app (decision 0029). The libraries bring dozens, and with the phone in French and
        // then Basque Android chose the French of a library, so the app was shown in Spanish.
        localeFilters += listOf("es", "eu")
    }

    defaultConfig {
        // Permanent (decision 0028): phones and stores recognise the app by it, so another one would be another app.
        applicationId = "io.github.lifeofaitor.kitapagon"
        // The number of the release: one more each time a version is published. The APK of each architecture gets
        // its own code from it (decision 0028).
        versionCode = 1
        versionName = "0.1.0"
    }

    // One APK per processor architecture: the native map library alone takes 9-13 MB per
    // architecture (decision 0010). x86_64 is only for the emulator.
    splits {
        abi {
            isEnable = true
            reset()
            ApkVersionCode.architectures.forEach { include(it) }
            isUniversalApk = false
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":core:package-format"))
    implementation(project(":core:documents"))
    implementation(project(":feature:map"))
    implementation(project(":feature:packages"))
    implementation(project(":feature:guide"))
    implementation(project(":feature:mesh"))
    implementation(project(":feature:wikipedia"))
    implementation(project(":core:package-download"))
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    // The zstd of the computer, so that the tests can read the essential Wikipedia of the app.
    testImplementation(libs.zstd.jni)
    testImplementation(libs.androidx.work.testing)
}
