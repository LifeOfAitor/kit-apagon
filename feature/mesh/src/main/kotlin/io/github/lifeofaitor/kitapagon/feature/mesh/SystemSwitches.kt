package io.github.lifeofaitor.kitapagon.feature.mesh

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Whether a switch of the phone, such as Bluetooth or the location, is on, kept up to date while the screen is
 * shown: it listens to the system and checks again when the screen comes back, because the person may change it
 * from the quick settings at any moment.
 */
@Composable
internal fun rememberSystemSwitch(
    changeAction: String,
    isOn: (Context) -> Boolean,
): State<Boolean> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state = remember { mutableStateOf(isOn(context)) }
    DisposableEffect(context, lifecycle) {
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    receiverContext: Context,
                    intent: Intent,
                ) {
                    state.value = isOn(context)
                }
            }
        // Exported because only the system can send these protected broadcasts, and before Android 13 a receiver
        // that is not exported requires a permission the sending system process may not hold. The receiver reads
        // the switch again instead of trusting the broadcast, so a forged one could change nothing.
        ContextCompat.registerReceiver(context, receiver, IntentFilter(changeAction), ContextCompat.RECEIVER_EXPORTED)
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) state.value = isOn(context)
            }
        lifecycle.addObserver(observer)
        onDispose {
            context.unregisterReceiver(receiver)
            lifecycle.removeObserver(observer)
        }
    }
    return state
}

/** Opens a screen of the settings, or the general one on a phone that does not have that screen. */
internal fun openSettings(
    context: Context,
    action: String,
) {
    try {
        context.startActivity(settingsIntent(action))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(settingsIntent(Settings.ACTION_SETTINGS))
    }
}

private fun settingsIntent(action: String): Intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
