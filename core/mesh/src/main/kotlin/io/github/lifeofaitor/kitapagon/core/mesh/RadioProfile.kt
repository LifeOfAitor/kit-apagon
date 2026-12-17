package io.github.lifeofaitor.kitapagon.core.mesh

/**
 * How hard the radio works. Each mode has its own scan and advertising settings in the Bluetooth layer and
 * ignores phones whose signal is weaker than [minimumSignalDbm], which would hardly keep a connection.
 */
enum class RadioMode(
    val minimumSignalDbm: Int,
) {
    PERFORMANCE(minimumSignalDbm = -95),
    BALANCED(minimumSignalDbm = -85),
    POWER_SAVER(minimumSignalDbm = -75),
    ULTRA_LOW_POWER(minimumSignalDbm = -65),
}

/** What the radio profile depends on. */
data class RadioConditions(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isAppOpen: Boolean,
    val hasDirectLinks: Boolean,
)

/**
 * When the radio searches for other phones and how often this phone announces itself. The values are those of
 * BitChat for Android (`PowerManager.kt`), as decision 0020 says, until the consumption is measured on real
 * phones (investigación 14, apartados 5 y 8). The exception is the background without links: there BitChat searches
 * one second each minute, but the timer of those pauses stops while the phone sleeps, and so did the search.
 */
data class RadioProfile(
    val mode: RadioMode,
    /** How long each search lasts; [Long.MAX_VALUE] when it never stops. */
    val scanOnMillis: Long,
    /** The pause between two searches; 0 when it never stops. */
    val scanOffMillis: Long,
    val announceIntervalMillis: Long,
) {
    val scansContinuously: Boolean get() = scanOffMillis == 0L

    val maxConnections: Int get() = MAX_CONNECTIONS

    companion object {
        private const val MAX_CONNECTIONS = 8
        private const val CRITICAL_BATTERY_PERCENT = 10
        private const val LOW_BATTERY_PERCENT = 20

        private const val SECOND = 1_000L
        private const val BALANCED_SCAN_ON = 8 * SECOND
        private const val BALANCED_SCAN_OFF = 2 * SECOND
        private const val SAVER_SCAN_ON = 2 * SECOND
        private const val SHORT_SCAN_ON = 1 * SECOND
        private const val HALF_MINUTE_CYCLE = 30 * SECOND

        private val NEVER_STOPS = Long.MAX_VALUE to 0L

        private const val ANNOUNCE_OPEN = 30 * SECOND
        private const val ANNOUNCE_SAVING = 60 * SECOND
        private const val ANNOUNCE_LOW = 120 * SECOND
        private const val ANNOUNCE_CRITICAL_IN_BACKGROUND = 300 * SECOND

        fun of(conditions: RadioConditions): RadioProfile {
            val band = BatteryBand.of(conditions.batteryPercent)
            val mode = modeOf(conditions, band)
            val (scanOn, scanOff) = scanWindow(conditions, mode)
            return RadioProfile(mode, scanOn, scanOff, announceInterval(conditions.isAppOpen, band, mode))
        }

        private fun modeOf(
            conditions: RadioConditions,
            band: BatteryBand,
        ): RadioMode =
            when {
                !conditions.isAppOpen && band == BatteryBand.CRITICAL -> RadioMode.ULTRA_LOW_POWER
                !conditions.isAppOpen -> RadioMode.POWER_SAVER
                conditions.isCharging -> RadioMode.PERFORMANCE
                band == BatteryBand.CRITICAL -> RadioMode.ULTRA_LOW_POWER
                band == BatteryBand.LOW -> RadioMode.POWER_SAVER
                else -> RadioMode.BALANCED
            }

        // Alone in the background the search never stops: the Bluetooth chip goes on with it while the phone sleeps.
        // With links, which wake the phone when a message comes, a short search each half minute is enough: a search
        // that never stops would also wake it for every advertisement of the phones already linked.
        private fun scanWindow(
            conditions: RadioConditions,
            mode: RadioMode,
        ): Pair<Long, Long> =
            if (!conditions.isAppOpen) {
                if (conditions.hasDirectLinks) SHORT_SCAN_ON to HALF_MINUTE_CYCLE - SHORT_SCAN_ON else NEVER_STOPS
            } else {
                when (mode) {
                    RadioMode.PERFORMANCE -> NEVER_STOPS
                    RadioMode.BALANCED -> BALANCED_SCAN_ON to BALANCED_SCAN_OFF
                    RadioMode.POWER_SAVER -> SAVER_SCAN_ON to HALF_MINUTE_CYCLE - SAVER_SCAN_ON
                    RadioMode.ULTRA_LOW_POWER -> SHORT_SCAN_ON to HALF_MINUTE_CYCLE - SHORT_SCAN_ON
                }
            }

        private fun announceInterval(
            isAppOpen: Boolean,
            band: BatteryBand,
            mode: RadioMode,
        ): Long =
            if (!isAppOpen) {
                when (band) {
                    BatteryBand.NORMAL -> ANNOUNCE_SAVING
                    BatteryBand.LOW -> ANNOUNCE_LOW
                    BatteryBand.CRITICAL -> ANNOUNCE_CRITICAL_IN_BACKGROUND
                }
            } else {
                when (mode) {
                    RadioMode.POWER_SAVER -> ANNOUNCE_SAVING
                    RadioMode.ULTRA_LOW_POWER -> ANNOUNCE_LOW
                    RadioMode.PERFORMANCE, RadioMode.BALANCED -> ANNOUNCE_OPEN
                }
            }
    }

    private enum class BatteryBand {
        NORMAL,
        LOW,
        CRITICAL,
        ;

        companion object {
            fun of(batteryPercent: Int): BatteryBand =
                when {
                    batteryPercent <= CRITICAL_BATTERY_PERCENT -> CRITICAL
                    batteryPercent <= LOW_BATTERY_PERCENT -> LOW
                    else -> NORMAL
                }
        }
    }
}
