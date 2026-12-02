package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicPoint
import io.github.lifeofaitor.kitapagon.core.packageformat.Place
import io.github.lifeofaitor.kitapagon.core.packageformat.PlaceCategory
import io.github.lifeofaitor.kitapagon.core.packageformat.PlaceSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PackageGeneratorTest {
    @Test
    fun readsThePlacesCommand() {
        assertEquals(
            GeneratorCommand.Places(File("in.geojson"), File("places.json")),
            GeneratorCommand.parseOrNull(listOf("places", "in.geojson", "places.json")),
        )
    }

    @Test
    fun readsTheRegionAreaCommandWithOrWithoutProvinces() {
        assertEquals(
            GeneratorCommand.RegionArea(File("b.geojsonseq"), File("o.csv"), "01,20,48"),
            parse("region-area --provinces 01,20,48 --official o.csv --boundaries b.geojsonseq"),
        )
        assertEquals(
            GeneratorCommand.RegionArea(File("b.geojsonseq"), File("o.csv"), null),
            parse("region-area --boundaries b.geojsonseq --official o.csv"),
        )
        assertNull(parse("region-area --boundaries b.geojsonseq"))
    }

    @Test
    fun readsTheBuildPackagesCommand() {
        val arguments =
            (
                "build-packages --boundaries b.geojsonseq --official o.csv --places p.geojsonseq --map spain.pmtiles " +
                    "--data-version 2026-12-01 --output out --provinces 20"
            ).split(" ")

        assertEquals(
            GeneratorCommand.BuildPackages(
                boundaries = File("b.geojsonseq"),
                official = File("o.csv"),
                places = File("p.geojsonseq"),
                sourceMap = File("spain.pmtiles"),
                provinces = "20",
                dataVersion = "2026-12-01",
                output = File("out"),
            ),
            GeneratorCommand.parseOrNull(arguments),
        )
    }

    @Test
    fun readsTheSignIndexCommand() {
        val arguments =
            (
                "sign-index --parts parts --public-key key.txt --output published " +
                    "--details-address https://e.org/{data_version}/{file} " +
                    "--bundle-address https://e.org/{data_version}-ES-{province}/{file}"
            ).split(" ")

        assertEquals(
            GeneratorCommand.SignIndex(
                File("parts"),
                File("key.txt"),
                File("published"),
                "https://e.org/{data_version}/{file}",
                "https://e.org/{data_version}-ES-{province}/{file}",
            ),
            GeneratorCommand.parseOrNull(arguments),
        )
        assertNull(parse("sign-index --parts parts --public-key key.txt --output published"))
    }

    @Test
    fun readsTheCommandsOfTheMonthlyPublication() {
        assertEquals(
            GeneratorCommand.Provinces(File("b"), File("o.csv")),
            parse("provinces --boundaries b --official o.csv"),
        )
        assertEquals(GeneratorCommand.NewSigningKey(File("keys")), parse("new-signing-key --output keys"))
        assertEquals(
            GeneratorCommand.OfficialMunicipalities(File("26codmun.xlsx"), File("municipios.csv")),
            parse("official-municipalities --spreadsheet 26codmun.xlsx --output municipios.csv"),
        )
        assertEquals(
            GeneratorCommand.CheckMunicipalities(File("b"), File("o.csv"), "20", File("informe.txt")),
            parse("check-municipalities --boundaries b --official o.csv --report informe.txt --provinces 20"),
        )
        assertEquals(
            GeneratorCommand.ReleaseLeftovers(File("r.json"), "2026-12-02"),
            parse("release-leftovers --releases r.json --data-version 2026-12-02"),
        )
        assertEquals(
            GeneratorCommand.ObsoleteReleases(File("r.json"), 2),
            parse("obsolete-releases --releases r.json --keep 2"),
        )
        assertNull(parse("obsolete-releases --releases r.json --keep two"))
    }

    @Test
    fun readsTheSignIndexCommandWithTheWikipedia() {
        val arguments =
            (
                "sign-index --parts parts --public-key key.txt --output published " +
                    "--details-address https://e.org/{file} --bundle-address https://e.org/{province}/{file} " +
                    "--essential esencial.zim --essential-date 2026-12-02 --essential-articles 199 " +
                    "--collections colecciones.json"
            ).split(" ")

        assertEquals(
            GeneratorCommand.WikipediaInputs(File("esencial.zim"), "2026-12-02", 199, File("colecciones.json")),
            (GeneratorCommand.parseOrNull(arguments) as GeneratorCommand.SignIndex).wikipedia,
        )
    }

    @Test
    fun readsTheCommandsOfTheWikipedia() {
        assertEquals(
            GeneratorCommand.EssentialTitles(File("docs/wikipedia-esencial.md"), File("titulos.txt")),
            parse("essential-titles --list docs/wikipedia-esencial.md --output titulos.txt"),
        )
        assertEquals(
            GeneratorCommand.CheckEssential(File("esencial.zim"), File("titulos.txt")),
            parse("check-essential --zim esencial.zim --titles titulos.txt"),
        )
        assertEquals(
            GeneratorCommand.KiwixCollections(File("colecciones.json")),
            parse("kiwix-collections --output colecciones.json"),
        )
        assertEquals(
            GeneratorCommand.PreviousWikipedia(File("anterior"), File("clave.txt"), File("colecciones.json")),
            parse("previous-wikipedia --release anterior --public-key clave.txt --collections colecciones.json"),
        )
        assertNull(parse("check-essential --zim esencial.zim"))
    }

    @Test
    fun readsTheCommandsThatCompleteBoundariesFromOverpass() {
        assertEquals(
            GeneratorCommand.MissingBoundaries(File("b"), File("o.csv")),
            parse("missing-boundaries --boundaries b --official o.csv"),
        )
        assertEquals(
            GeneratorCommand.MissingBoundaries(File("b"), File("o.csv"), "20"),
            parse("missing-boundaries --boundaries b --official o.csv --provinces 20"),
        )
        assertEquals(
            GeneratorCommand.CompleteBoundaries(File("b"), File("o.csv"), File("x"), File("c")),
            parse("complete-boundaries --boundaries b --official o.csv --overpass x --output c"),
        )
    }

    @Test
    fun rejectsAnyOtherCommandLine() {
        assertNull(GeneratorCommand.parseOrNull(listOf()))
        assertNull(GeneratorCommand.parseOrNull(listOf("places", "only-input.geojson")))
        assertNull(GeneratorCommand.parseOrNull(listOf("maps", "in.geojson", "out.json")))
        assertNull(GeneratorCommand.parseOrNull(listOf("region-area")))
        assertNull(GeneratorCommand.parseOrNull(listOf("region-area", "--boundaries")))
        assertNull(GeneratorCommand.parseOrNull(listOf("region-area", "--boundaries", "--provinces")))
        assertNull(GeneratorCommand.parseOrNull(listOf("region-area", "boundaries", "b.geojsonseq")))
        assertNull(GeneratorCommand.parseOrNull(listOf("region-area", "--boundaries", "a", "--boundaries", "b")))
        assertNull(GeneratorCommand.parseOrNull(listOf("region-area", "--boundaries", "a", "--colour", "red")))
        assertNull(GeneratorCommand.parseOrNull(listOf("sign-index", "--parts", "parts")))
        assertNull(GeneratorCommand.parseOrNull(listOf("build-packages", "--boundaries", "b")))
    }

    @Test
    fun summarisesHowManyPlacesOfEachCategoryThereAre() {
        val places =
            listOf(
                place(PlaceCategory.DRINKING_WATER, "node/1"),
                place(PlaceCategory.PHARMACY, "node/2"),
                place(PlaceCategory.DRINKING_WATER, "node/3"),
            )

        assertEquals("pharmacy: 1\ndrinking_water: 2\ntotal: 3", PlacesSummary.describe(places))
    }

    private fun parse(commandLine: String) = GeneratorCommand.parseOrNull(commandLine.split(" "))

    private fun place(
        category: PlaceCategory,
        sourceId: String,
    ) = Place(category, GeographicPoint(43.3, -1.8), PlaceSource.OPENSTREETMAP, sourceId)
}
