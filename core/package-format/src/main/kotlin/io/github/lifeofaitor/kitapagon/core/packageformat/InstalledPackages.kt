package io.github.lifeofaitor.kitapagon.core.packageformat

import java.io.File

data class InstalledPackage(
    val id: PackageId,
    val mapFile: File,
    /** Optional: packages made before decision 0011 have no places file. */
    val placesFile: File,
    /** Null for packages installed by hand, such as the test packages of scripts/install-test-package.sh. */
    val info: InstalledPackageInfo?,
)

/** The package the map shows: the one the person chose if it is installed, otherwise the first one. */
fun List<InstalledPackage>.shownPackage(chosenId: PackageId?): InstalledPackage? =
    firstOrNull { it.id == chosenId } ?: firstOrNull()

/**
 * Municipal packages stored on the device, one directory per package named after its identifier:
 * `<rootDirectory>/<package id>/map-<hash>.pmtiles` (decision 0010), optionally `places.json` (decision 0011)
 * and, for packages the app downloaded, `package.json` (decision 0017). Directories whose name is not
 * a package identifier, such as the ones of downloads in progress, are not packages.
 *
 * The map carries the start of its SHA-256 in its name. MapLibre keeps the header and the directories of every
 * PMTiles file it opened, by address, until the app closes: if an update put the new map at the old address,
 * MapLibre would read the new file with the directories of the old one and draw broken, blurry tiles, as seen
 * on the A51 with the data of 2026-12-02. A new name for each version gives each version its own address.
 */
class InstalledPackages(
    private val rootDirectory: File,
) {
    /** Complete packages sorted by identifier. Unknown directories and incomplete packages are ignored. */
    fun list(): List<InstalledPackage> =
        rootDirectory
            .listFiles()
            .orEmpty()
            .filter { candidate -> candidate.isDirectory }
            .mapNotNull { directory -> toInstalledPackage(directory) }
            .sortedBy { installedPackage -> installedPackage.id.value }

    private fun toInstalledPackage(directory: File): InstalledPackage? {
        val id = PackageId.parseOrNull(directory.name)
        val mapFile = mapFileIn(directory)
        return if (id != null && mapFile != null) {
            InstalledPackage(id, mapFile, File(directory, PLACES_FILE_NAME), infoOf(File(directory, INFO_FILE_NAME)))
        } else {
            null
        }
    }

    // A package installed by an earlier version of the app, or by hand, has the map without a hash.
    private fun mapFileIn(directory: File): File? =
        directory.listFiles { file -> file.isFile && VERSIONED_MAP_FILE.matches(file.name) }?.minOrNull()
            ?: File(directory, UNVERSIONED_MAP_FILE_NAME).takeIf { it.isFile }

    private fun infoOf(infoFile: File): InstalledPackageInfo? =
        infoFile.takeIf { it.isFile }?.let { InstalledPackageInfoParser.parseOrNull(it.readText()) }

    companion object {
        /** The map of the packages installed by earlier versions of the app and of the test packages. */
        const val UNVERSIONED_MAP_FILE_NAME = "map.pmtiles"
        const val PLACES_FILE_NAME = "places.json"
        const val INFO_FILE_NAME = "package.json"
        private const val HASH_CHARACTERS = 16
        private val VERSIONED_MAP_FILE = Regex("map-[0-9a-f]{$HASH_CHARACTERS}\\.pmtiles")

        /** The name a file of a package takes on the device, from its kind and its SHA-256 in hexadecimal. */
        fun fileNameOf(
            kind: PackageFileKind,
            sha256: String,
        ): String =
            when (kind) {
                PackageFileKind.MAP -> "map-${sha256.lowercase().take(HASH_CHARACTERS)}.pmtiles"
                PackageFileKind.PLACES -> PLACES_FILE_NAME
            }
    }
}
