package io.github.lifeofaitor.kitapagon.core.mesh

/**
 * The mesh turns itself off when the battery reaches [PERCENT] without a charger, so what is left goes to calling
 * the 112 (decision 0020). It never turns itself on again: that is up to the person.
 */
object LowBatteryTurnOff {
    const val PERCENT = 15

    fun applies(
        batteryPercent: Int,
        isCharging: Boolean,
    ): Boolean = !isCharging && batteryPercent <= PERCENT
}
