package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue

/**
 * Whether "Dónde estoy" is on, which is all that is remembered when the phone turns or Android closes the app:
 * never the position itself (decision 0025).
 */
@Stable
internal class MyPositionSwitch(
    isOn: Boolean = false,
) {
    var isOn by mutableStateOf(isOn)
        private set

    /** From a tap on "Dónde estoy" until the map has moved to the position. */
    var isCentreWanted by mutableStateOf(false)
        private set

    fun turnOnAndCentre() {
        isOn = true
        isCentreWanted = true
    }

    fun turnOff() {
        isOn = false
        isCentreWanted = false
    }

    fun centred() {
        isCentreWanted = false
    }

    companion object {
        val Saver: Saver<MyPositionSwitch, Boolean> = Saver(save = { it.isOn }, restore = ::MyPositionSwitch)
    }
}
