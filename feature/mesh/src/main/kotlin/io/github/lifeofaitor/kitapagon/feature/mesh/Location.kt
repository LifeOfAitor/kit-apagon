package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import io.github.lifeofaitor.kitapagon.core.ui.system.rememberLocationOn

/**
 * Whether the search is missing the location, kept up to date; from Android 12 it never is. Up to Android 11 a
 * Bluetooth search finds no phone while the location of the phone is switched off, although the mesh never reads
 * where it is (decision 0020). Android does not say so: the search simply stays empty.
 */
@Composable
internal fun rememberLocationOffForTheSearch(sdkInt: Int): Boolean {
    val isLocationOn by rememberLocationOn()
    return MeshPermissions.asksForLocation(sdkInt) && !isLocationOn
}
