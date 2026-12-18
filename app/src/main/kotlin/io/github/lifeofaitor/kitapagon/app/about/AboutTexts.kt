package io.github.lifeofaitor.kitapagon.app.about

import android.content.res.AssetManager
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage

/**
 * The texts of the About screen, which the build copies into the app (decision 0018). The privacy policy is in the
 * [language] of the screen; the licences, in the language each one was written in (decision 0029).
 */
class AboutTexts(
    private val assets: AssetManager,
    private val language: AppLanguage,
) {
    fun privacyPolicy(): String =
        read(
            when (language) {
                AppLanguage.SPANISH -> "$DIRECTORY/privacidad.md"
                AppLanguage.BASQUE -> "$DIRECTORY/privacidad.eu.md"
            },
        )

    fun appLicense(): String = read("$DIRECTORY/gpl-3.0.txt")

    fun thirdPartyComponents(): List<ThirdPartyComponent> =
        ThirdPartyLicenses.componentsOf(read("$DIRECTORY/librerias.json"), read("$DIRECTORY/avisos-de-terceros.json"))

    fun licenseText(licenseId: String): String = read("$DIRECTORY/licencias/$licenseId.txt")

    private fun read(path: String): String = assets.open(path).bufferedReader().use { it.readText() }

    private companion object {
        const val DIRECTORY = "acerca-de"
    }
}
