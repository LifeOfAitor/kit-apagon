package io.github.lifeofaitor.kitapagon.app.about

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the real texts the build puts in the app, so none of them goes missing or out of date. */
@RunWith(AndroidJUnit4::class)
class AboutTextsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val texts = AboutTexts(context.assets, AppLanguage.SPANISH)

    @Test
    fun thePrivacyPolicyIsTheOneOfTheRepositoryWithTheContactOfTheProject() {
        val policy = texts.privacyPolicy()

        assertTrue(policy.startsWith("# Política de privacidad de Kit Apagón"))
        assertTrue(policy.contains("kitapagon.app@gmail.com"))
    }

    @Test
    fun inBasqueThePrivacyPolicyIsTheTranslationOfTheRepository() {
        val policy = AboutTexts(context.assets, AppLanguage.BASQUE).privacyPolicy()

        assertTrue(policy, policy.startsWith("# Kit Apagónen pribatutasun-politika"))
        assertTrue(policy.contains("kitapagon.app@gmail.com"))
    }

    @Test
    fun theLicenseOfTheAppIsTheWholeGpl() {
        val license = texts.appLicense()

        assertTrue(license.trimStart().startsWith("GNU GENERAL PUBLIC LICENSE"))
        assertTrue(license.contains("END OF TERMS AND CONDITIONS"))
    }

    @Test
    fun everyLicenseOfTheComponentsHasItsTextInTheApp() {
        val components = texts.thirdPartyComponents()

        assertTrue(components.size > 100)
        components.map { it.licenseId }.distinct().forEach { licenseId ->
            assertTrue("Missing the text of $licenseId", texts.licenseText(licenseId).length > 500)
        }
    }

    @Test
    fun theCorrectionsAndNoticesStillMatchLibrariesOfTheApp() {
        val checked = Json.parseToJsonElement(read("acerca-de/avisos-de-terceros.json")).jsonObject
        val libraries =
            Json.parseToJsonElement(read("acerca-de/librerias.json")).jsonArray.map {
                "${it.jsonObject.getValue(
                    "groupId",
                ).jsonPrimitive.content}:${it.jsonObject.getValue("artifactId").jsonPrimitive.content}"
            }
        listOf("license_corrections", "notices").flatMap { checked.getValue(it).jsonArray }.forEach { entry ->
            val key = "${entry.jsonObject.getValue(
                "group",
            ).jsonPrimitive.content}:${entry.jsonObject.getValue("artifact").jsonPrimitive.content}"
            assertTrue("$key is no longer a library of the app", key in libraries)
        }
    }

    @Test
    fun mapLibreJavaShowsItsRealLicense() {
        val geojson = texts.thirdPartyComponents().single { it.coordinates?.contains(":android-sdk-geojson:") == true }

        assertEquals("MIT", geojson.licenseId)
        assertEquals("Copyright (c) 2018 Mapbox", geojson.notice)
    }

    private fun read(path: String): String =
        context.assets
            .open(path)
            .bufferedReader()
            .use { it.readText() }
}
