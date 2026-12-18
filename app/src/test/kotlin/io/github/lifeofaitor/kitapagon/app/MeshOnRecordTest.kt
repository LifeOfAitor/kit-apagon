package io.github.lifeofaitor.kitapagon.app

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshSession
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshStatus
import io.github.lifeofaitor.kitapagon.feature.mesh.OffReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// Advancing the test scheduler is still marked experimental, but it is the documented way to let the
// store close before the next process opens it again.
@OptIn(ExperimentalCoroutinesApi::class)
class MeshOnRecordTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val file by lazy { File(temporaryFolder.root, "mesh.preferences_pb") }

    @Test
    fun afterTheAppClosedWithTheMeshOnTheNextProcessSaysSo() =
        runTest {
            process { it.turnOn("Ana") }

            assertEquals(MeshStatus.Off(OffReason.CLOSED_WITH_THE_APP), process {}.status.value)
        }

    @Test
    fun afterTurningTheMeshOffTheNextProcessSaysNothing() =
        runTest {
            process {
                it.turnOn("Ana")
                advanceUntilIdle()
                it.turnOff()
            }

            assertEquals(MeshStatus.Off(), process {}.status.value)
        }

    @Test
    fun itIsSaidOnlyByTheFirstProcessAfterwards() =
        runTest {
            process { it.turnOn("Ana") }
            process {}

            assertEquals(MeshStatus.Off(), process {}.status.value)
        }

    @Test
    fun aFileItCannotReadSaysNothing() =
        runTest {
            file.writeText("not preferences")

            assertEquals(MeshStatus.Off(), process {}.status.value)
        }

    // One process of the app: its own session and its own store on the same file, which close with the process.
    private fun TestScope.process(whileOpen: TestScope.(MeshSession) -> Unit): MeshSession {
        val processScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val session = MeshSession()
        MeshOnRecord(PreferenceDataStoreFactory.create(scope = processScope) { file }, session).start(processScope)
        advanceUntilIdle()
        whileOpen(session)
        advanceUntilIdle()
        processScope.cancel()
        advanceUntilIdle()
        return session
    }
}
