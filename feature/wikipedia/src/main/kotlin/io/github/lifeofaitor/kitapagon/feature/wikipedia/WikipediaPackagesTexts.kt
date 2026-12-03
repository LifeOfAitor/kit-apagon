package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishMonthOf
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishSizeOf

// The words of the packages screen, kept apart from its layout.

@Composable
internal fun flavourOf(collection: KiwixCollection): String =
    stringResource(
        when (collection.flavour) {
            KiwixFlavour.NOPIC -> R.string.wikipedia_flavour_nopic
            KiwixFlavour.MAXI -> R.string.wikipedia_flavour_maxi
            KiwixFlavour.MINI -> R.string.wikipedia_flavour_mini
        },
    )

/** Such as "Sin imágenes · 171 MB · octubre de 2026". */
@Composable
internal fun descriptionOf(collection: KiwixCollection): String =
    listOfNotNull(flavourOf(collection), spanishSizeOf(collection.file.sizeBytes), spanishMonthOf(collection.period))
        .joinToString(" · ")

@Composable
internal fun placeOf(volumeId: String): String =
    when {
        volumeId == WikipediaPackageVolumes.PHONE -> stringResource(R.string.wikipedia_volume_phone)
        volumeId == WikipediaPackageVolumes.CARD -> stringResource(R.string.wikipedia_volume_card)
        else -> stringResource(R.string.wikipedia_volume_other_card, volumeId.substringAfterLast('-'))
    }

@Composable
internal fun problemOf(problem: PackageProblem): String =
    stringResource(
        when (problem) {
            PackageProblem.NO_CONNECTION -> R.string.wikipedia_problem_no_connection
            PackageProblem.SERVER -> R.string.wikipedia_problem_server
            PackageProblem.DAMAGED -> R.string.wikipedia_problem_damaged
            PackageProblem.STORAGE -> R.string.wikipedia_problem_storage
            PackageProblem.NO_ROOM -> R.string.wikipedia_problem_no_room
        },
    )
