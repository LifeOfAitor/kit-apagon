package io.github.lifeofaitor.kitapagon.feature.mesh

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.ui.system.openAppSettings

/**
 * The mesh screen joined to the session, the permissions, Bluetooth and the service. Turning on asks for the
 * permissions the Android version needs and then, if Bluetooth is off, for Bluetooth; the session and the service
 * only start once both are granted.
 */
@Composable
fun MeshRoute(session: MeshSession) {
    val context = LocalContext.current
    val status by session.status.collectAsStateWithLifecycle()
    var nickname by rememberNickname()
    val (chat, chatActions) = rememberChat(session)
    val bluetooth = rememberBluetoothState(session)
    val sdkInt = Build.VERSION.SDK_INT
    val radioLimits = rememberRadioLimits(session, sdkInt)
    val meshTurnOn = rememberMeshTurnOn(session, sdkInt, bluetooth) { turnOn(context, session, nickname) }
    MeshScreen(
        state = MeshScreenState(status, nickname, bluetooth, meshTurnOn.progress, chat, sdkInt, radioLimits),
        actions =
            MeshScreenActions(
                onNicknameChange = { nickname = it },
                onTurnOn = meshTurnOn.turnOn,
                onTurnOff = { turnOff(context, session) },
                bluetooth = BluetoothActions(meshTurnOn.askForBluetooth) { openBluetoothSettings(context) },
                settings = SettingsActions({ openLocationSettings(context) }) { openAppSettings(context) },
                chat = chatActions,
            ),
    )
}

/** The nickname being written, which starts as a suggestion with a different number each time. */
@Composable
private fun rememberNickname(): MutableState<String> {
    val suggestionNumber = rememberSaveable { MeshNicknames.suggestionNumber() }
    val suggestion = stringResource(R.string.mesh_nickname_suggestion, suggestionNumber)
    return rememberSaveable { mutableStateOf(suggestion) }
}

/** The location, up to Android 11, and the advertising of this phone, kept up to date. */
@Composable
private fun rememberRadioLimits(
    session: MeshSession,
    sdkInt: Int,
): RadioLimits {
    val isAdvertisingFailing by session.isAdvertisingFailing.collectAsStateWithLifecycle()
    return RadioLimits(rememberLocationOffForTheSearch(sdkInt), isAdvertisingFailing)
}

/** The chat of the session and the message being written, which survives turning the phone. */
@Composable
private fun rememberChat(session: MeshSession): Pair<MeshChatState, MeshChatActions> {
    var draft by rememberSaveable { mutableStateOf("") }
    val nearbyPhones by session.nearbyPhones.collectAsStateWithLifecycle()
    val messages by session.publicMessages.collectAsStateWithLifecycle()
    val actions =
        MeshChatActions(onDraftChange = { draft = it }) {
            session.sendPublicMessage(draft)
            draft = ""
        }
    return MeshChatState(nearbyPhones, messages, draft) to actions
}

private fun turnOn(
    context: Context,
    session: MeshSession,
    nickname: String,
) {
    session.turnOn(nickname)
    MeshService.start(context)
}

private fun turnOff(
    context: Context,
    session: MeshSession,
) {
    session.turnOff()
    MeshService.stop(context)
}
