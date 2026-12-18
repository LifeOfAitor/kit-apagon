package io.github.lifeofaitor.kitapagon.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Each colour has one meaning across the app: blue to move around, amber to warn, red only for the 112 and what is
// urgent (decision 0024). Tertiary is the amber of the warnings, a role Material leaves free. Every role Material could
// use is set, so none of its own colours shows up in a dialog or a notice at the bottom.
internal val RiceColors: ColorScheme =
    darkColorScheme(
        primary = RicePalette.blue,
        onPrimary = RicePalette.crust,
        primaryContainer = RicePalette.deepBlue,
        onPrimaryContainer = RicePalette.text,
        inversePrimary = DioramaPalette.blue,
        secondary = RicePalette.subtext,
        onSecondary = RicePalette.crust,
        secondaryContainer = RicePalette.deepBlue,
        onSecondaryContainer = RicePalette.text,
        tertiary = RicePalette.yellow,
        onTertiary = RicePalette.crust,
        tertiaryContainer = RicePalette.deepYellow,
        onTertiaryContainer = RicePalette.text,
        error = RicePalette.red,
        onError = RicePalette.crust,
        errorContainer = RicePalette.deepRed,
        onErrorContainer = RicePalette.text,
        background = Color.Black,
        onBackground = RicePalette.text,
        surface = Color.Black,
        onSurface = RicePalette.text,
        surfaceVariant = RicePalette.surface0,
        onSurfaceVariant = RicePalette.subtext,
        surfaceTint = RicePalette.blue,
        inverseSurface = RicePalette.text,
        inverseOnSurface = RicePalette.crust,
        outline = RicePalette.overlay,
        outlineVariant = RicePalette.surface1,
        scrim = Color.Black,
        surfaceBright = RicePalette.surface2,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = RicePalette.crust,
        surfaceContainer = RicePalette.mantle,
        surfaceContainerHigh = RicePalette.base,
        surfaceContainerHighest = RicePalette.surface0,
    )

internal val DioramaColors: ColorScheme =
    lightColorScheme(
        primary = DioramaPalette.blue,
        onPrimary = Color.White,
        primaryContainer = DioramaPalette.pastelBlue,
        onPrimaryContainer = DioramaPalette.deepBlue,
        inversePrimary = RicePalette.blue,
        secondary = DioramaPalette.softInk,
        onSecondary = Color.White,
        secondaryContainer = DioramaPalette.pastelBlue,
        onSecondaryContainer = DioramaPalette.deepBlue,
        tertiary = DioramaPalette.amber,
        onTertiary = Color.White,
        tertiaryContainer = DioramaPalette.pastelAmber,
        onTertiaryContainer = DioramaPalette.deepAmber,
        error = DioramaPalette.red,
        onError = Color.White,
        errorContainer = DioramaPalette.pastelRed,
        onErrorContainer = DioramaPalette.deepRed,
        background = DioramaPalette.paper,
        onBackground = DioramaPalette.ink,
        surface = DioramaPalette.paper,
        onSurface = DioramaPalette.ink,
        surfaceVariant = DioramaPalette.sand,
        onSurfaceVariant = DioramaPalette.softInk,
        surfaceTint = DioramaPalette.blue,
        inverseSurface = DioramaPalette.ink,
        inverseOnSurface = DioramaPalette.paper,
        outline = DioramaPalette.pencil,
        outlineVariant = DioramaPalette.seam,
        scrim = Color.Black,
        surfaceBright = DioramaPalette.card,
        surfaceDim = DioramaPalette.seam,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = DioramaPalette.card,
        surfaceContainer = DioramaPalette.card,
        surfaceContainerHigh = DioramaPalette.card,
        surfaceContainerHighest = DioramaPalette.sand,
    )
