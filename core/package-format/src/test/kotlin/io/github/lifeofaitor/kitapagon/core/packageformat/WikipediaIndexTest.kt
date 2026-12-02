package io.github.lifeofaitor.kitapagon.core.packageformat

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class WikipediaIndexTest {
    private val hash = "a".repeat(64)
    private val essential =
        EssentialWikipedia(PublishedFile("wikipedia-esencial-2026-12-02.zim", 4_256_998, hash), "2026-12-02", 199)
    private val medicine =
        KiwixCollection(
            topic = "medicine",
            title = "Medicina",
            flavour = KiwixFlavour.NOPIC,
            period = "2026-10",
            file =
                RemoteFile(
                    "https://download.kiwix.org/zim/wikipedia/wikipedia_es_medicine_nopic_2026-10.zim",
                    171_000_000,
                    hash,
                ),
        )
    private val wikipedia = WikipediaIndex(essential, listOf(medicine))

    private fun parsed(list: MunicipalityList): MunicipalityList =
        assertIs<MunicipalityListResult.Valid>(MunicipalityListParser.parse(MunicipalityListWriter.write(list))).list

    @Test
    fun theWikipediaOfTheListReadsBackExactlyAsItWasWritten() {
        val list = municipalityList().copy(wikipedia = wikipedia)

        assertEquals(wikipedia, parsed(list).wikipedia)
    }

    @Test
    fun aListWithoutWikipediaStillReadsAsBefore() {
        val list = municipalityList()

        assertEquals(list, parsed(list))
        assertNull(parsed(list).wikipedia)
    }

    @Test
    fun aDamagedWikipediaNeverInvalidatesTheListOfMunicipalities() {
        val written = MunicipalityListWriter.write(municipalityList())
        val damaged = written.removeSuffix("}") + ",\"wikipedia\":\"not an object\"}"

        val list = assertIs<MunicipalityListResult.Valid>(MunicipalityListParser.parse(damaged)).list

        assertNull(list.wikipedia)
        assertEquals(municipalityList().municipalities, list.municipalities)
    }

    @Test
    fun aDamagedEssentialOrCollectionIsLeftOutAndTheRestKept() {
        val json =
            WikipediaIndexJson
                .write(wikipedia)
                .toString()
                .replace("\"generated_on\":\"2026-12-02\"", "\"generated_on\":\"diciembre\"")
                .replace("\"flavour\":\"nopic\"", "\"flavour\":\"sepia\"")
        val withSecondCollection =
            WikipediaIndexJson.write(
                WikipediaIndex(null, listOf(medicine, medicine.copy(topic = "history", title = "Historia"))),
            )

        val read = WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(json))
        val second = WikipediaIndexJson.parseOrNull(withSecondCollection)

        assertEquals(WikipediaIndex(null, emptyList()), read)
        assertEquals(listOf("medicine", "history"), second?.collections?.map { it.topic })
    }

    @Test
    fun aCollectionOutsideAnEncryptedConnectionIsRefused() {
        val unencrypted = medicine.copy(file = medicine.file.copy(url = "http://download.kiwix.org/zim/x.zim"))

        val read = WikipediaIndexJson.parseOrNull(WikipediaIndexJson.write(WikipediaIndex(null, listOf(unencrypted))))

        assertEquals(emptyList(), read?.collections)
    }

    @Test
    fun knowsTheFlavoursKiwixPublishes() {
        assertEquals(listOf("nopic", "maxi", "mini"), KiwixFlavour.entries.map { it.wireName })
        assertEquals(KiwixFlavour.MAXI, KiwixFlavour.ofWireName("maxi"))
        assertNull(KiwixFlavour.ofWireName("full"))
    }

    @Test
    fun anEssentialWithoutArticlesIsNotAnEssential() {
        val json = WikipediaIndexJson.write(wikipedia).toString().replace("\"articles\":199", "\"articles\":0")

        assertNull(WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(json))?.essential)
    }
}
