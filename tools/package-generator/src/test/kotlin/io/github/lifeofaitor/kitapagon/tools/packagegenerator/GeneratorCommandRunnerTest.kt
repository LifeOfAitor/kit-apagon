package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import io.github.lifeofaitor.kitapagon.core.packageformat.EssentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicBounds
import io.github.lifeofaitor.kitapagon.core.packageformat.GzipBytes
import io.github.lifeofaitor.kitapagon.core.packageformat.IndexSignature
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityListParser
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityListResult
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageFileKind
import io.github.lifeofaitor.kitapagon.core.packageformat.PlacesFileParser
import io.github.lifeofaitor.kitapagon.core.packageformat.PlacesFileResult
import io.github.lifeofaitor.kitapagon.core.packageformat.ProvinceDetailsParser
import io.github.lifeofaitor.kitapagon.core.packageformat.ProvinceDetailsResult
import io.github.lifeofaitor.kitapagon.core.packageformat.PublishedFile
import io.github.lifeofaitor.kitapagon.core.packageformat.RemoteFile
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndex
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndexJson
import io.github.lifeofaitor.kitapagon.core.packageformat.indexSigningKeyPair
import io.github.lifeofaitor.kitapagon.core.packageformat.validHeader
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeneratorCommandRunnerTest {
    @TempDir
    lateinit var temporaryDirectory: File

    private val printed = mutableListOf<String>()
    private val irunBounds = GeographicBounds(-1.85, 43.28, -1.73, 43.36)

    private val boundaries by lazy {
        File(temporaryDirectory, "boundaries.geojsonseq").apply {
            writeText(
                listOf(
                    boundaryLine(irunBounds, municipalityTags("20045", "Irun", "name:es" to "Irún")),
                    boundaryLine(GeographicBounds(-2.98, 43.21, -2.88, 43.29), municipalityTags("48020", "Bilbao")),
                    // Lands shared by two municipalities, tagged like one in OpenStreetMap, with a code
                    // the INE does not have.
                    boundaryLine(
                        GeographicBounds(-5.70, 42.32, -5.62, 42.36),
                        municipalityTags("53053", "Comunidad de Soto de la Vega y Villazala"),
                    ),
                ).joinToString("\n"),
            )
        }
    }

    private val official by lazy {
        File(temporaryDirectory, "municipios.csv").apply {
            writeText(
                OfficialMunicipalitiesFile.write(
                    listOf(
                        OfficialMunicipality("20045", "Irun", "Gipuzkoa"),
                        OfficialMunicipality("48020", "Bilbao", "Bizkaia"),
                    ),
                ),
            )
        }
    }

    private val places by lazy {
        File(temporaryDirectory, "places.geojsonseq").apply {
            writeText(
                "\u001E{\"type\":\"Feature\",\"id\":\"n1\"," +
                    "\"geometry\":{\"type\":\"Point\",\"coordinates\":[-1.79,43.34]}," +
                    "\"properties\":{\"amenity\":\"pharmacy\",\"name\":\"Farmacia\"}}\n",
            )
        }
    }

    @Test
    fun printsEveryProvinceWithMunicipalitiesOncePerLine() {
        runner().run(GeneratorCommand.Provinces(boundaries, official))

        assertEquals(listOf("20", "48"), printed)
    }

    @Test
    fun printsTheAreaTheSourceMapMustCoverRoundedOutwards() {
        runner().run(GeneratorCommand.RegionArea(boundaries, official, "20"))

        val expected = irunBounds.expandedBy(3.0)
        val printedArea = printed.single().split(",").map(String::toDouble)
        assertEquals(4, printedArea.size)
        assertTrue(printedArea[0] <= expected.west && expected.west - printedArea[0] < 0.00001)
        assertTrue(printedArea[1] <= expected.south && expected.south - printedArea[1] < 0.00001)
        assertTrue(printedArea[2] >= expected.east && printedArea[2] - expected.east < 0.00001)
        assertTrue(printedArea[3] >= expected.north && printedArea[3] - expected.north < 0.00001)
    }

    @Test
    fun buildsThePackagesOfTheProvincesAskedForAndTheirIndexPart() {
        val output = File(temporaryDirectory, "out")

        runner().run(buildCommand(output, sourceMapCovering(GeographicBounds(-4.0, 42.0, 0.0, 44.0)), provinces = "20"))

        assertEquals(listOf("ES-20.tar", "provincia-ES-20.json"), output.list().orEmpty().sorted())
        val part =
            assertIs<ProvinceDetailsResult.Valid>(
                ProvinceDetailsParser.parse(File(output, "provincia-ES-20.json").readText()),
            ).details
        assertEquals("Gipuzkoa", part.provinceName)
        val placesEntry =
            part.packages
                .single()
                .files
                .single { it.kind == PackageFileKind.PLACES }
        val placesText =
            File(output, "ES-20.tar").readBytes().copyOfRange(
                placesEntry.offset.toInt(),
                (
                    placesEntry.offset +
                        placesEntry.sizeBytes
                ).toInt(),
            )
        val placesFile = PlacesFileParser.parse(placesText.decodeToString())
        assertEquals(
            listOf("Farmacia"),
            assertIs<PlacesFileResult.Valid>(placesFile).placesFile.places.map { it.details.name },
        )
        assertTrue(printed.single().startsWith("municipalities: 1\n"))
    }

    @Test
    fun refusesASourceMapThatDoesNotReachEveryMargin() {
        val tooSmall = sourceMapCovering(GeographicBounds(-1.86, 43.27, -1.72, 43.37))

        assertFailsWith<IllegalStateException> {
            runner().run(buildCommand(File(temporaryDirectory, "out"), tooSmall, provinces = "20"))
        }
    }

    @Test
    fun refusesWrongValuesBeforeDoingAnyWork() {
        val sourceMap = sourceMapCovering(GeographicBounds(-4.0, 42.0, 0.0, 44.0))
        val output = File(temporaryDirectory, "out")

        assertFailsWith<IllegalArgumentException> {
            runner().run(buildCommand(output, sourceMap).copy(dataVersion = "december"))
        }
        assertFailsWith<IllegalArgumentException> { runner().run(buildCommand(output, sourceMap, provinces = "20,9")) }
        assertFailsWith<IllegalArgumentException> { runner().run(buildCommand(output, sourceMap, provinces = "20,31")) }
        assertEquals(false, output.exists())
    }

    @Test
    fun onlyTheMunicipalitiesOfTheOfficialListGetAPackage() {
        val output = File(temporaryDirectory, "out")

        runner().run(buildCommand(output, sourceMapCovering(GeographicBounds(-6.0, 42.0, 0.0, 44.0))))

        val packageIds =
            listOf("20", "48").flatMap { province ->
                val part = File(output, "provincia-ES-$province.json").readText()
                assertIs<ProvinceDetailsResult.Valid>(
                    ProvinceDetailsParser.parse(part),
                ).details.packages.map { it.id.value }
            }
        assertEquals(listOf("ES-20045", "ES-48020"), packageIds)
        assertEquals(
            listOf("ES-20.tar", "ES-48.tar", "provincia-ES-20.json", "provincia-ES-48.json"),
            output.list().orEmpty().sorted(),
        )
        assertFailsWith<IllegalArgumentException> {
            runner().run(
                GeneratorCommand.RegionArea(boundaries, official, "53"),
            )
        }
    }

    @Test
    fun refusesBoundariesWithoutMunicipalities() {
        val empty = File(temporaryDirectory, "empty.geojsonseq").apply { writeText("") }

        assertFailsWith<IllegalArgumentException> { runner().run(GeneratorCommand.RegionArea(empty, official, null)) }
    }

    @Test
    fun signsTheJoinedIndexWithANewKeySoThatTheAppAcceptsIt() {
        val keys = File(temporaryDirectory, "keys")
        runner().run(GeneratorCommand.NewSigningKey(keys))
        val parts = indexPartsOfTwoProvinces()
        val published = File(temporaryDirectory, "published")
        val privateKey = File(keys, SigningKeys.PRIVATE_KEY_FILE_NAME).readText()
        val publicKeyFile = File(keys, SigningKeys.PUBLIC_KEY_FILE_NAME)

        runner(signingKey = privateKey).run(signCommand(parts, publicKeyFile, published))

        assertEquals(
            listOf(
                "municipios.json.gz",
                "municipios.json.gz.sig",
                "provincia-ES-20.json.gz",
                "provincia-ES-48.json.gz",
            ),
            published.list().orEmpty().sorted(),
        )
        val listBytes = File(published, "municipios.json.gz").readBytes()
        val appKey = IndexSignature.publicKeyFrom(publicKeyFile.readText().trim())
        assertTrue(IndexSignature.isValid(listBytes, File(published, "municipios.json.gz.sig").readBytes(), appKey))
        val listText = GzipBytes.decompressOrNull(listBytes, maximumBytes = 1_000_000)!!.decodeToString()
        val list = assertIs<MunicipalityListResult.Valid>(MunicipalityListParser.parse(listText)).list
        assertEquals(listOf("ES-20045", "ES-48020"), list.municipalities.map { it.id.value })
        assertEquals(listOf("https://example.org/{data_version}-ES-{province}/{file}"), list.addresses.bundles)
        assertTrue(printed.last().startsWith("packages: 2\nprovinces: 2\ndata version: 2026-12-01\nlist: "))
    }

    @Test
    fun signsTheWikipediaOfTheAppWithTheIndex() {
        val (privateKey, publicKeyFile) = signingKeys()
        val essential = File(temporaryDirectory, "wikipedia-esencial-2026-12-02.zim").apply { writeText("zim") }
        val collections =
            File(temporaryDirectory, "colecciones.json").apply {
                writeText(WikipediaIndexJson.write(WikipediaIndex(null, listOf(medicineCollection))).toString())
            }
        val published = File(temporaryDirectory, "published")
        val wikipedia = GeneratorCommand.WikipediaInputs(essential, "2026-12-02", 199, collections)

        runner(signingKey = privateKey).run(
            signCommand(indexPartsOfTwoProvinces(), publicKeyFile, published).copy(wikipedia = wikipedia),
        )

        val list = signedListIn(published)
        assertEquals(
            EssentialWikipedia(
                PublishedFile(
                    "wikipedia-esencial-2026-12-02.zim",
                    3,
                    "fbe96c8edfbfe0d97d9b4074fb1d8aec7bcd4c13c44f5291d7db0c7b637730eb",
                ),
                "2026-12-02",
                199,
            ),
            list.wikipedia?.essential,
        )
        assertEquals(listOf(medicineCollection), list.wikipedia?.collections)
        assertTrue(printed.last().endsWith("essential: wikipedia-esencial-2026-12-02.zim\ncollections: 1"))
    }

    @Test
    fun anIndexWithoutWikipediaHasNoWikipediaPart() {
        val (privateKey, publicKeyFile) = signingKeys()
        val published = File(temporaryDirectory, "published")

        runner(signingKey = privateKey).run(signCommand(indexPartsOfTwoProvinces(), publicKeyFile, published))

        assertNull(signedListIn(published).wikipedia)
        assertTrue(printed.last().endsWith("essential: none\ncollections: 0"))
    }

    @Test
    fun refusesAnEssentialWikipediaWithoutItsDateOrArticlesOrWithANameTheAppCannotDownload() {
        val (privateKey, publicKeyFile) = signingKeys()
        val essential = File(temporaryDirectory, "wikipedia-esencial.zim").apply { writeText("zim") }
        val command = signCommand(indexPartsOfTwoProvinces(), publicKeyFile, File(temporaryDirectory, "published"))
        val withoutDate = GeneratorCommand.WikipediaInputs(essential, null, 199)
        val withoutArticles = GeneratorCommand.WikipediaInputs(essential, "2026-12-02", 0)
        val withSpaces =
            GeneratorCommand.WikipediaInputs(
                File(temporaryDirectory, "wikipedia esencial.zim").apply { writeText("zim") },
                "2026-12-02",
                199,
            )

        listOf(withoutDate, withoutArticles, withSpaces).forEach { wikipedia ->
            assertFailsWith<IllegalArgumentException> {
                runner(signingKey = privateKey).run(command.copy(wikipedia = wikipedia))
            }
        }
        assertEquals(false, File(temporaryDirectory, "published").exists())
    }

    @Test
    fun refusesCollectionsThatKiwixCollectionsDidNotWrite() {
        val (privateKey, publicKeyFile) = signingKeys()
        val collections = File(temporaryDirectory, "colecciones.json").apply { writeText("[]") }
        val command = signCommand(indexPartsOfTwoProvinces(), publicKeyFile, File(temporaryDirectory, "published"))

        assertFailsWith<IllegalArgumentException> {
            runner(signingKey = privateKey).run(
                command.copy(wikipedia = GeneratorCommand.WikipediaInputs(collections = collections)),
            )
        }
    }

    @Test
    fun readsTheWikipediaOfTheLastVersionToUseItAgain() {
        val (privateKey, publicKeyFile) = signingKeys()
        val release = publishedWithWikipedia(privateKey, publicKeyFile, keepEssential = true)
        val collections = File(temporaryDirectory, "colecciones-anteriores.json")

        runner().run(GeneratorCommand.PreviousWikipedia(release, publicKeyFile, collections))

        assertEquals(
            "collections: 1\nessential: ${File(release, "wikipedia-esencial-2026-11-02.zim").path}\n" +
                "essential date: 2026-11-02\nessential articles: 199",
            printed.last(),
        )
        assertEquals(
            listOf(medicineCollection),
            WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(collections.readText()))?.collections,
        )
    }

    @Test
    fun leavesOutAnEssentialThatIsMissingOrDoesNotMatchTheList() {
        val (privateKey, publicKeyFile) = signingKeys()
        val release = publishedWithWikipedia(privateKey, publicKeyFile, keepEssential = false)
        val collections = File(temporaryDirectory, "colecciones-anteriores.json")
        val missing = "essential: none\nessential problem: wikipedia-esencial-2026-11-02.zim is missing or does not"

        runner().run(GeneratorCommand.PreviousWikipedia(release, publicKeyFile, collections))
        File(release, "wikipedia-esencial-2026-11-02.zim").writeText("otro")
        runner().run(GeneratorCommand.PreviousWikipedia(release, publicKeyFile, collections))

        assertTrue(printed[printed.size - 2].startsWith("collections: 1\n$missing"))
        assertTrue(printed.last().startsWith("collections: 1\n$missing"))
    }

    @Test
    fun aVersionWithoutWikipediaHasNothingToUseAgain() {
        val (privateKey, publicKeyFile) = signingKeys()
        val release = File(temporaryDirectory, "published")
        runner(signingKey = privateKey).run(signCommand(indexPartsOfTwoProvinces(), publicKeyFile, release))
        val collections = File(temporaryDirectory, "colecciones-anteriores.json")

        runner().run(GeneratorCommand.PreviousWikipedia(release, publicKeyFile, collections))

        assertEquals("collections: 0\nessential: none", printed.last())
        assertEquals(
            emptyList(),
            WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(collections.readText()))?.collections,
        )
    }

    @Test
    fun usesAgainOnlyAListSignedWithTheKeyOfTheApp() {
        val (privateKey, publicKeyFile) = signingKeys()
        val release = publishedWithWikipedia(privateKey, publicKeyFile, keepEssential = true)
        val anotherKey =
            File(temporaryDirectory, "otra-clave.txt").apply {
                writeText(Base64.getEncoder().encodeToString(indexSigningKeyPair().public.encoded))
            }
        val collections = File(temporaryDirectory, "colecciones-anteriores.json")

        assertFailsWith<IllegalStateException> {
            runner().run(GeneratorCommand.PreviousWikipedia(release, anotherKey, collections))
        }
        assertEquals(false, collections.exists())
    }

    @Test
    fun refusesAddressesTheAppWouldIgnore() {
        val command =
            signCommand(
                indexPartsOfTwoProvinces(),
                File(temporaryDirectory, "key.txt"),
                File(temporaryDirectory, "published"),
            )
        val privateKey = Base64.getEncoder().encodeToString(indexSigningKeyPair().private.encoded)
        File(
            temporaryDirectory,
            "key.txt",
        ).writeText(Base64.getEncoder().encodeToString(indexSigningKeyPair().public.encoded))

        assertFailsWith<IllegalArgumentException> {
            runner(signingKey = privateKey).run(command.copy(bundleAddress = "http://example.org/{file}"))
        }
        assertFailsWith<IllegalArgumentException> {
            runner(signingKey = privateKey).run(command.copy(detailsAddress = "https://example.org/always-the-same"))
        }
    }

    @Test
    fun publishesNothingWhenTheSecretDoesNotMatchTheKeyOfTheApp() {
        val keys = File(temporaryDirectory, "keys")
        runner().run(GeneratorCommand.NewSigningKey(keys))
        val anotherPrivateKey = Base64.getEncoder().encodeToString(indexSigningKeyPair().private.encoded)
        val published = File(temporaryDirectory, "published")
        val command =
            signCommand(indexPartsOfTwoProvinces(), File(keys, SigningKeys.PUBLIC_KEY_FILE_NAME), published)

        assertFailsWith<IllegalStateException> { runner(signingKey = anotherPrivateKey).run(command) }
        assertEquals(false, published.exists())
    }

    @Test
    fun refusesToSignWithoutTheKey() {
        val command =
            signCommand(temporaryDirectory, File(temporaryDirectory, "key.txt"), temporaryDirectory)

        assertFailsWith<IllegalArgumentException> { runner(signingKey = null).run(command) }
        assertFailsWith<IllegalArgumentException> { runner(signingKey = " ").run(command) }
    }

    @Test
    fun createsTheKeyPairOnceAndOnlyTheOwnerCanReadThePrivateKey() {
        val keys = File(temporaryDirectory, "keys")

        runner().run(GeneratorCommand.NewSigningKey(keys))

        val permissions = Files.getPosixFilePermissions(File(keys, SigningKeys.PRIVATE_KEY_FILE_NAME).toPath())
        assertEquals(setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), permissions)
        assertFailsWith<IllegalStateException> { runner().run(GeneratorCommand.NewSigningKey(keys)) }
    }

    private val medicineCollection =
        KiwixCollection(
            "medicine",
            "Medicina",
            KiwixFlavour.NOPIC,
            "2026-10",
            RemoteFile(
                "https://download.kiwix.org/zim/wikipedia/wikipedia_es_medicine_nopic_2026-10.zim",
                1,
                "b".repeat(64),
            ),
        )

    // A published version as the next month downloads it: the signed list and, if kept, the essential file.
    private fun publishedWithWikipedia(
        privateKey: String,
        publicKeyFile: File,
        keepEssential: Boolean,
    ): File {
        val essential = File(temporaryDirectory, "wikipedia-esencial-2026-11-02.zim").apply { writeText("zim") }
        val collections =
            File(temporaryDirectory, "colecciones.json").apply {
                writeText(WikipediaIndexJson.write(WikipediaIndex(null, listOf(medicineCollection))).toString())
            }
        val release = File(temporaryDirectory, "published")
        val wikipedia = GeneratorCommand.WikipediaInputs(essential, "2026-11-02", 199, collections)
        runner(signingKey = privateKey).run(
            signCommand(indexPartsOfTwoProvinces(), publicKeyFile, release).copy(wikipedia = wikipedia),
        )
        if (keepEssential) essential.copyTo(File(release, essential.name))
        return release
    }

    private fun signingKeys(): Pair<String, File> {
        val keys = File(temporaryDirectory, "keys")
        runner().run(GeneratorCommand.NewSigningKey(keys))
        return File(keys, SigningKeys.PRIVATE_KEY_FILE_NAME).readText() to File(keys, SigningKeys.PUBLIC_KEY_FILE_NAME)
    }

    private fun signedListIn(published: File): MunicipalityList {
        val listBytes = File(published, MunicipalityList.FILE_NAME).readBytes()
        val listText = GzipBytes.decompressOrNull(listBytes, maximumBytes = 1_000_000)!!.decodeToString()
        return assertIs<MunicipalityListResult.Valid>(MunicipalityListParser.parse(listText)).list
    }

    private fun indexPartsOfTwoProvinces(): File {
        val parts = File(temporaryDirectory, "parts").apply { mkdirs() }
        val sourceMap = sourceMapCovering(GeographicBounds(-4.0, 42.0, 0.0, 44.0))
        listOf("20", "48").forEach { province ->
            val output = File(temporaryDirectory, "out-$province")
            runner().run(buildCommand(output, sourceMap, provinces = province))
            File(output, "provincia-ES-$province.json").copyTo(File(parts, "provincia-ES-$province.json"))
        }
        File(parts, "notes.txt").writeText("not a part")
        return parts
    }

    @Test
    fun convertsThePlacesOfOnePackageForDevelopment() {
        val input =
            File(temporaryDirectory, "places.geojson").apply {
                writeText("""{"type":"FeatureCollection","features":[]}""")
            }
        val output = File(temporaryDirectory, "places.json")

        runner().run(GeneratorCommand.Places(input, output))

        assertIs<PlacesFileResult.Valid>(PlacesFileParser.parse(output.readText()))
        assertEquals("total: 0", printed.single())
    }

    private fun runner(signingKey: String? = null) =
        GeneratorCommandRunner(
            environment =
                listOfNotNull(
                    signingKey?.let { GeneratorCommand.SignIndex.SIGNING_KEY_VARIABLE to it },
                ).toMap(),
            print = { text -> printed += text },
            mapExtractorFor = { MapExtractor { _, output -> output.writeText("map") } },
        )

    private fun buildCommand(
        output: File,
        sourceMap: File,
        provinces: String? = null,
    ) = GeneratorCommand.BuildPackages(
        boundaries = boundaries,
        official = official,
        places = places,
        sourceMap = sourceMap,
        provinces = provinces,
        dataVersion = "2026-12-01",
        output = output,
    )

    private fun signCommand(
        parts: File,
        publicKey: File,
        output: File,
    ) = GeneratorCommand.SignIndex(
        parts = parts,
        publicKey = publicKey,
        output = output,
        detailsAddress = "https://example.org/{data_version}/{file}",
        bundleAddress = "https://example.org/{data_version}-ES-{province}/{file}",
    )

    private fun sourceMapCovering(bounds: GeographicBounds): File =
        File(temporaryDirectory, "source.pmtiles").apply { writeBytes(validHeader(bounds) + ByteArray(1_024)) }
}
