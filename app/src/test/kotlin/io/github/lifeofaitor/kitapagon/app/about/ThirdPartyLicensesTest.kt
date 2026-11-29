package io.github.lifeofaitor.kitapagon.app.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ThirdPartyLicensesTest {
    private val report =
        """
        [
          {"groupId": "org.maplibre.gl", "artifactId": "android-sdk-geojson", "version": "6.0.1",
           "name": "MapLibre Android Java Utilities",
           "spdxLicenses": [{"identifier": "Apache-2.0", "name": "Apache License 2.0", "url": "https://x"}]},
          {"groupId": "com.squareup.okio", "artifactId": "okio", "version": "3.18.1",
           "spdxLicenses": [{"identifier": "Apache-2.0", "name": "Apache License 2.0", "url": "https://x"}]}
        ]
        """.trimIndent()
    private val checked =
        """
        {
          "license_corrections": [{"group": "org.maplibre.gl", "artifact": "android-sdk-geojson", "license": "MIT", "reason": "r"}],
          "notices": [{"group": "org.maplibre.gl", "artifact": "android-sdk-geojson", "notice": "Copyright (c) 2018 Mapbox"}],
          "resources": [{"name": "Fuentes Noto Sans", "license": "OFL-1.1", "notice": "Copyright 2022 The Noto Project Authors"},
                        {"name": "Iconos de Maki", "license": "CC0-1.0", "notice": null}]
        }
        """.trimIndent()

    @Test
    fun correctsTheLicensesTheMetadataGetsWrongAndAddsTheNotices() {
        val components = ThirdPartyLicenses.componentsOf(report, checked)

        assertEquals(
            ThirdPartyComponent(
                "MapLibre Android Java Utilities",
                "org.maplibre.gl:android-sdk-geojson:6.0.1",
                "MIT",
                "Copyright (c) 2018 Mapbox",
            ),
            components.single { it.name.startsWith("MapLibre") },
        )
        assertEquals(
            ThirdPartyComponent("okio", "com.squareup.okio:okio:3.18.1", "Apache-2.0", null),
            components.single { it.name == "okio" },
        )
    }

    @Test
    fun addsWhatIsNotALibraryAndSortsEverythingByName() {
        val components = ThirdPartyLicenses.componentsOf(report, checked)

        assertEquals(
            listOf("Fuentes Noto Sans", "Iconos de Maki", "MapLibre Android Java Utilities", "okio"),
            components.map { it.name },
        )
        assertEquals(ThirdPartyComponent("Iconos de Maki", null, "CC0-1.0", null), components[1])
    }

    @Test
    fun aMalformedFileOfTheAppIsAnError() {
        assertThrows(IllegalArgumentException::class.java) { ThirdPartyLicenses.componentsOf("not json", checked) }
        assertThrows(IllegalArgumentException::class.java) {
            ThirdPartyLicenses.componentsOf("""[{"groupId": "a", "artifactId": "b", "version": "1"}]""", checked)
        }
        assertThrows(IllegalArgumentException::class.java) { ThirdPartyLicenses.componentsOf(report, "{}") }
    }
}
