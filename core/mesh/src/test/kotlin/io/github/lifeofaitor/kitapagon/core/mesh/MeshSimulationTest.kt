package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertEquals

class MeshSimulationTest {
    @Test
    fun aMessageCrossesAChainAndEachPhoneReadsItOnce() {
        val mesh = SimulatedMesh()
        mesh.chain("A", "B", "C", "D")

        mesh.phone("A").sendPublicMessage("Agua en el portal 3")
        mesh.scheduler.runUntilIdle()

        assertEquals(listOf(0, 1, 1, 1), listOf("A", "B", "C", "D").map { mesh.phone(it).read.size })
        val received = mesh.phone("D").read.single()
        assertEquals("Agua en el portal 3", String(received.body.wireBytes))
    }

    @Test
    fun aMessageReachesSevenHopsAndNoFurther() {
        val mesh = SimulatedMesh()
        val names = (0..8).map { "P$it" }
        mesh.chain(*names.toTypedArray())

        mesh.phone("P0").sendPublicMessage("Hola")
        mesh.scheduler.runUntilIdle()

        assertEquals(listOf(0) + List(7) { 1 } + 0, names.map { mesh.phone(it).read.size })
        val lastReceived = mesh.phone("P7").read.single()
        assertEquals(1, lastReceived.header.timeToLive)
    }

    @Test
    fun inAGroupWhereEveryoneSeesEveryoneEachPhoneReadsTheMessageOnce() {
        val mesh = SimulatedMesh()
        val names = listOf("A", "B", "C", "D", "E")
        names.forEachIndexed { index, first -> names.drop(index + 1).forEach { mesh.link(first, it) } }

        mesh.phone("A").sendPublicMessage("Hay un herido en la plaza")
        mesh.scheduler.runUntilIdle()

        assertEquals(listOf(0, 1, 1, 1, 1), names.map { mesh.phone(it).read.size })
    }

    // Two neighbourhoods joined by a single phone: everything has to cross it, and nothing comes back twice.
    @Test
    fun aMessageCrossesTheOnlyBridgeBetweenTwoNeighbourhoods() {
        val mesh = SimulatedMesh()
        listOf("A", "B", "C").forEach { mesh.link("Bridge", it) }
        listOf("X", "Y", "Z").forEach { mesh.link("Bridge", it) }
        mesh.link("A", "B")
        mesh.link("X", "Y")

        mesh.phone("A").sendPublicMessage("Punto de encuentro en el polideportivo")
        mesh.scheduler.runUntilIdle()

        val phones = listOf("A", "Bridge", "B", "C", "X", "Y", "Z")
        assertEquals(listOf(0, 1, 1, 1, 1, 1, 1), phones.map { mesh.phone(it).read.size })
    }

    @Test
    fun eachPhoneRelaysAMessageOnceHoweverManyCopiesReachIt() {
        val mesh = SimulatedMesh()
        val names = listOf("A", "B", "C", "D", "E", "F")
        names.forEachIndexed { index, first -> names.drop(index + 1).forEach { mesh.link(first, it) } }

        mesh.phone("A").sendPublicMessage("Hola")
        mesh.scheduler.runUntilIdle()

        // A sends to its 5 neighbours, and each of them relays once to the 4 phones it did not hear it from.
        assertEquals(5 + 5 * 4, mesh.framesSent)
    }
}
