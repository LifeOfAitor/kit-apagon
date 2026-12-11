package io.github.lifeofaitor.kitapagon.app

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshSession
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Writes on the phone whether the mesh is on, and nothing else about it: neither the nickname, nor the identity,
 * nor the messages (decision 0020). A process that starts and finds it on knows that the app closed with the mesh
 * on, so the mesh screen can say why it is off. If the phone cannot read or write it, the screen just does not say.
 */
class MeshOnRecord(
    private val dataStore: DataStore<Preferences>,
    private val session: MeshSession,
) {
    /** Reads what the previous process left and then follows the session, in a [scope] as long as the process. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            if (wasLeftOn()) session.noteClosedWithTheApp()
            session.status
                .map { it is MeshStatus.On }
                .distinctUntilChanged()
                .collect(::save)
        }
    }

    private suspend fun wasLeftOn(): Boolean =
        try {
            dataStore.data.first()[MESH_ON] == true
        } catch (expectedWhenThePhoneCannotRead: IOException) {
            false
        }

    private suspend fun save(isOn: Boolean) {
        try {
            dataStore.edit { preferences -> preferences[MESH_ON] = isOn }
        } catch (expectedWhenThePhoneCannotWrite: IOException) {
            // The next process may then say the mesh closed with the app; nothing else depends on it.
        }
    }

    companion object {
        const val FILE_NAME = "malla-encendida"
        private val MESH_ON = booleanPreferencesKey("mesh_on")
    }
}
