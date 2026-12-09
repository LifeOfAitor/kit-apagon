package io.github.lifeofaitor.kitapagon.feature.packages

import app.cash.turbine.test
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class InstalledPackagesChangesTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val irun = PackageId.parseOrNull("ES-20045")!!
    private val bilbao = PackageId.parseOrNull("ES-48020")!!
    private val downloads = FakePackageDownloads()

    @Test
    fun announcesThePackagesOnceAReplacementCutByAPowerCutIsPutBack() =
        runTest {
            File(temporaryFolder.root, "${PackageStorage.REPLACED_DIRECTORY_NAME}/${irun.value}").mkdirs()

            changes().changes.test {
                awaitItem()
                assertTrue(File(temporaryFolder.root, irun.value).isDirectory)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun discardsTheDownloadsNobodyWillFinishBeforeAnnouncingThePackages() =
        runTest {
            val abandoned = File(temporaryFolder.root, "${PackageStorage.DOWNLOADS_DIRECTORY_NAME}/${bilbao.value}")
            abandoned.mkdirs()

            changes().changes.test {
                awaitItem()
                assertFalse(abandoned.exists())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun announcesEachInstalledPackage() =
        runTest {
            changes().changes.test {
                awaitItem()
                downloads.installations.value = 1
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun announcesEachDeletionSoNoScreenKeepsADeletedMunicipality() =
        runTest {
            install(irun)
            val changes = changes()

            changes.changes.test {
                awaitItem()
                assertTrue(changes.uninstall(irun))
                awaitItem()
                assertFalse(File(temporaryFolder.root, irun.value).exists())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun announcesADeletionEvenWhenThePhoneCouldNotFinishIt() =
        runTest {
            install(irun)
            val changes = changes()

            changes.changes.test {
                awaitItem()
                // A file where the storage needs a directory makes the deletion fail half way.
                File(temporaryFolder.root, PackageStorage.DELETED_DIRECTORY_NAME).writeText("")
                assertFalse(changes.uninstall(irun))
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun TestScope.changes() =
        InstalledPackagesChanges(PackageStorage(temporaryFolder.root), downloads, StandardTestDispatcher(testScheduler))

    private fun install(id: PackageId) {
        File(temporaryFolder.root, id.value).mkdirs()
    }
}
