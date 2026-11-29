package io.github.lifeofaitor.kitapagon.app.about

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Someone else's work that the app carries, with its license (decision 0018). */
data class ThirdPartyComponent(
    val name: String,
    /** Maven coordinates and version, or null for a resource such as a font. */
    val coordinates: String?,
    /** SPDX identifier, such as Apache-2.0. */
    val licenseId: String,
    /** The copyright notice its license asks to reproduce, when it has one. */
    val notice: String?,
)

/**
 * Joins the report that Licensee writes when building with the notices checked by hand, which correct
 * the licenses the published metadata gets wrong and add what is not a library (decision 0018). Both
 * files are part of the app, so a malformed one throws IllegalArgumentException.
 */
object ThirdPartyLicenses {
    fun componentsOf(
        report: String,
        checkedNotices: String,
    ): List<ThirdPartyComponent> {
        val checked = Json.parseToJsonElement(checkedNotices).jsonObject
        val corrections = checked.entries(LICENSE_CORRECTIONS).associate { it.coordinatesKey() to it.string(LICENSE) }
        val notices = checked.entries(NOTICES).associate { it.coordinatesKey() to it.string(NOTICE) }
        val libraries =
            Json.parseToJsonElement(report).jsonArray.map { element ->
                val artifact = element.jsonObject
                val key = artifact.reportKey()
                ThirdPartyComponent(
                    name = artifact.optionalString(REPORT_NAME) ?: artifact.string(REPORT_ARTIFACT),
                    coordinates = "$key:${artifact.string(REPORT_VERSION)}",
                    licenseId = corrections[key] ?: artifact.firstLicense(),
                    notice = notices[key],
                )
            }
        val resources =
            checked.entries(RESOURCES).map {
                ThirdPartyComponent(it.string(NAME), coordinates = null, it.string(LICENSE), it.optionalString(NOTICE))
            }
        return (libraries + resources).sortedBy { it.name.lowercase() }
    }

    private fun JsonObject.entries(key: String): List<JsonObject> =
        (get(key) ?: throw IllegalArgumentException("Missing $key")).jsonArray.map { it.jsonObject }

    private fun JsonObject.string(key: String): String =
        optionalString(key) ?: throw IllegalArgumentException("Missing $key in $this")

    private fun JsonObject.optionalString(key: String): String? =
        (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.coordinatesKey(): String = "${string(GROUP)}:${string(ARTIFACT)}"

    private fun JsonObject.reportKey(): String = "${string(REPORT_GROUP)}:${string(REPORT_ARTIFACT)}"

    private fun JsonObject.firstLicense(): String =
        get(REPORT_LICENSES)
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get(REPORT_LICENSE_ID)
            ?.jsonPrimitive
            ?.content
            ?: throw IllegalArgumentException("No license for ${reportKey()}")

    private const val LICENSE_CORRECTIONS = "license_corrections"
    private const val NOTICES = "notices"
    private const val RESOURCES = "resources"
    private const val GROUP = "group"
    private const val ARTIFACT = "artifact"
    private const val LICENSE = "license"
    private const val NOTICE = "notice"
    private const val NAME = "name"
    private const val REPORT_GROUP = "groupId"
    private const val REPORT_ARTIFACT = "artifactId"
    private const val REPORT_VERSION = "version"
    private const val REPORT_NAME = "name"
    private const val REPORT_LICENSES = "spdxLicenses"
    private const val REPORT_LICENSE_ID = "identifier"
}
