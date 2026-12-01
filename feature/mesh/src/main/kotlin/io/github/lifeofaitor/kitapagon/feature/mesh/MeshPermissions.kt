package io.github.lifeofaitor.kitapagon.feature.mesh

/**
 * The permissions the mesh asks for, which depend on the Android version (decision 0020). The names are written
 * out because the constants of Android 12 and 13 do not exist on older versions.
 */
object MeshPermissions {
    private const val ANDROID_10 = 29
    private const val ANDROID_12 = 31
    private const val ANDROID_13 = 33

    /** Without these the mesh cannot work: "Nearby devices" from Android 12, the location before. */
    fun required(sdkInt: Int): List<String> =
        if (sdkInt >= ANDROID_12) {
            listOf(
                "android.permission.BLUETOOTH_SCAN",
                "android.permission.BLUETOOTH_ADVERTISE",
                "android.permission.BLUETOOTH_CONNECT",
            )
        } else {
            listOf("android.permission.ACCESS_FINE_LOCATION")
        }

    /** Only to show the notification that turns the mesh off; the mesh works if it is refused. */
    fun optional(sdkInt: Int): List<String> =
        if (sdkInt >= ANDROID_13) listOf("android.permission.POST_NOTIFICATIONS") else emptyList()

    /** Up to Android 11, Android counts a Bluetooth search as using the location, so the app explains why. */
    fun asksForLocation(sdkInt: Int): Boolean = sdkInt < ANDROID_12

    /**
     * On Android 10 and 11 searching from the background needs the location "all the time", which the app does not
     * ask for: there the mesh only searches while the app is open (decision 0020).
     */
    fun searchesOnlyWithTheAppOpen(sdkInt: Int): Boolean = sdkInt in ANDROID_10 until ANDROID_12
}
