package io.github.lifeofaitor.kitapagon.feature.map

import android.location.GnssStatus

/**
 * What the GPS says it hears: one GPS satellite for each signal strength, where 0 is a satellite only expected from
 * the almanac. GnssStatus.Builder exists from Android 11, so the tests that use it run only on the target version;
 * the code they check reads the status with what Android 7 already has.
 */
internal fun gnssStatusOf(vararg cn0DbHz: Float): GnssStatus =
    cn0DbHz
        .foldIndexed(GnssStatus.Builder()) { index, builder, signal ->
            builder.addSatellite(
                GnssStatus.CONSTELLATION_GPS,
                index + 1,
                signal,
                ELEVATION_DEGREES,
                AZIMUTH_DEGREES,
                signal > 0f,
                true,
                false,
                false,
                0f,
                false,
                0f,
            )
        }.build()

private const val ELEVATION_DEGREES = 45f
private const val AZIMUTH_DEGREES = 90f
