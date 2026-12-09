package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update

/**
 * Tells every screen that lists the downloaded municipalities when to read them again (decision 0017):
 * once they can be listed, each time a download installs one, and each time one is deleted, so the map
 * never stays on a municipality that is gone.
 */
class InstalledPackagesChanges(
    private val packageStorage: PackageStorage,
    private val packageDownloads: PackageDownloads,
    ioDispatcher: CoroutineDispatcher,
) {
    private val deletions = MutableStateFlow(0)

    val changes: Flow<Any?> =
        combine(listableAndInstalled(), deletions) { installed, deleted -> installed to deleted }.flowOn(ioDispatcher)

    /** Deletes a package and announces it, also when the phone could delete only part of it. Blocks. */
    fun uninstall(id: PackageId): Boolean {
        val deleted = packageStorage.uninstall(id)
        deletions.update { count -> count + 1 }
        return deleted
    }

    // First puts back any package whose replacement was cut and discards the downloads nobody will finish.
    // If WorkManager failed, the screens would still show what is installed.
    private fun listableAndInstalled(): Flow<Any?> =
        flow {
            packageStorage.finishInterruptedOperations()
            packageDownloads.packagesBeingDownloaded()?.let(packageStorage::discardDownloadsExcept)
            emit(Unit)
            packageDownloads.installedCount.catch { }.collect { installed -> emit(installed) }
        }
}
