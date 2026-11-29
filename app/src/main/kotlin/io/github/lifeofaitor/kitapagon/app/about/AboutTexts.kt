package io.github.lifeofaitor.kitapagon.app.about

import android.content.res.AssetManager

/** The texts of the About screen, which the build copies into the app (decision 0018). */
class AboutTexts(
    private val assets: AssetManager,
) {
    fun privacyPolicy(): String = read("$DIRECTORY/privacidad.md")

    fun appLicense(): String = read("$DIRECTORY/gpl-3.0.txt")

    fun thirdPartyComponents(): List<ThirdPartyComponent> =
        ThirdPartyLicenses.componentsOf(read("$DIRECTORY/librerias.json"), read("$DIRECTORY/avisos-de-terceros.json"))

    fun licenseText(licenseId: String): String = read("$DIRECTORY/licencias/$licenseId.txt")

    private fun read(path: String): String = assets.open(path).bufferedReader().use { it.readText() }

    private companion object {
        const val DIRECTORY = "acerca-de"
    }
}
