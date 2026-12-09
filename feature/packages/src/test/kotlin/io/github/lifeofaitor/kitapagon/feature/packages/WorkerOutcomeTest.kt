package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadFailure
import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaInstall
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageInstallResult
import io.github.lifeofaitor.kitapagon.core.packageformat.installedPackageInfo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class WorkerOutcomeTest {
    @Test
    fun anInstalledPackageIsASuccessAndAStopIsResumedLater() {
        assertEquals(
            WorkerOutcome.Success,
            WorkerOutcome.of(PackageInstallResult.Installed(installedPackageInfo()), attempt = 0),
        )
        assertEquals(WorkerOutcome.Retry, WorkerOutcome.of(PackageInstallResult.Stopped, attempt = 0))
    }

    @Test
    fun aCutConnectionOrABusyServerIsTriedFiveTimes() {
        val cut = PackageInstallResult.Failed(DownloadFailure.NETWORK)
        val busy = PackageInstallResult.Failed(DownloadFailure.SERVER)

        assertEquals(WorkerOutcome.Retry, WorkerOutcome.of(cut, attempt = 3))
        assertEquals(WorkerOutcome.Failure(DownloadProblem.NO_CONNECTION), WorkerOutcome.of(cut, attempt = 4))
        assertEquals(WorkerOutcome.Retry, WorkerOutcome.of(busy, attempt = 0))
        assertEquals(WorkerOutcome.Failure(DownloadProblem.SERVER), WorkerOutcome.of(busy, attempt = 4))
    }

    @Test
    fun whatWouldOnlySpendDataAgainIsNotRetried() {
        assertEquals(
            WorkerOutcome.Failure(DownloadProblem.DAMAGED),
            WorkerOutcome.of(PackageInstallResult.Failed(DownloadFailure.DAMAGED), attempt = 0),
        )
        assertEquals(
            WorkerOutcome.Failure(DownloadProblem.STORAGE),
            WorkerOutcome.of(PackageInstallResult.Failed(DownloadFailure.STORAGE), attempt = 0),
        )
        assertEquals(
            WorkerOutcome.Failure(DownloadProblem.NOT_ENOUGH_SPACE, neededBytes = 30_000_000),
            WorkerOutcome.of(PackageInstallResult.NotEnoughSpace(30_000_000, 1_000), attempt = 0),
        )
    }

    @Test
    fun theEssentialWikipediaFollowsTheSameRulesAsAMap() {
        val cut = EssentialWikipediaInstall.Failed(DownloadFailure.NETWORK)

        assertEquals(WorkerOutcome.Success, WorkerOutcome.of(EssentialWikipediaInstall.Installed(File("a.zim")), 0))
        assertEquals(WorkerOutcome.Retry, WorkerOutcome.of(EssentialWikipediaInstall.Stopped, attempt = 0))
        assertEquals(WorkerOutcome.Retry, WorkerOutcome.of(cut, attempt = 3))
        assertEquals(WorkerOutcome.Failure(DownloadProblem.NO_CONNECTION), WorkerOutcome.of(cut, attempt = 4))
        assertEquals(
            WorkerOutcome.Failure(DownloadProblem.DAMAGED),
            WorkerOutcome.of(EssentialWikipediaInstall.Failed(DownloadFailure.DAMAGED), attempt = 0),
        )
        assertEquals(
            WorkerOutcome.Failure(DownloadProblem.NOT_ENOUGH_SPACE, neededBytes = 24_000_000),
            WorkerOutcome.of(EssentialWikipediaInstall.NotEnoughSpace(24_000_000), attempt = 0),
        )
    }
}
