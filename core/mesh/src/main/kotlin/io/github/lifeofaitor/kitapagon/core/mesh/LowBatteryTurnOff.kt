package io.github.lifeofaitor.kitapagon.core.mesh

/**
 * Says when the mesh should turn itself off: the moment the battery drops to [PERCENT] without a charger while it is
 * on, so what is left goes to calling the 112 (decision 0020). It says so once. Whoever turns the mesh on with little
 * battery, before or after, has chosen to use it, so the first reading of each session never turns it off.
 */
class LowBatteryTurnOff {
    private var wasLow: Boolean? = null

    /** True only when this reading is the one that leaves the battery low. */
    fun shouldTurnOff(
        batteryPercent: Int,
        isCharging: Boolean,
    ): Boolean {
        val isLow = !isCharging && batteryPercent <= PERCENT
        val dropped = wasLow == false && isLow
        wasLow = isLow
        return dropped
    }

    companion object {
        const val PERCENT = 15
    }
}
