package io.github.lifeofaitor.kitapagon.app

import android.app.Application
import androidx.work.Configuration
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshSession
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshSessionProvider

/**
 * Holds the objects of the app for the whole process, and gives WorkManager the factory of the
 * download job, which needs them (decision 0008). WorkManager starts the first time it is used. The mesh service,
 * which the system creates, finds the mesh session here.
 */
class KitApagonApplication :
    Application(),
    Configuration.Provider,
    MeshSessionProvider {
    val container: AppContainer by lazy { AppContainer(this) }

    override val meshSession: MeshSession get() = container.meshSession

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(container.packageDownloadWorkerFactory).build()
}
