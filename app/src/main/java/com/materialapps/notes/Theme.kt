package com.materialapps.notes

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeTonalSpot

/** Brand seed (#5B3DF5): default seed for the non-wallpaper scheme. */
private val Seed = Color(0xFF5B3DF5)

/**
 * Builds the app scheme from a user-selected seed with Material Color Utilities' official HCT
 * implementation.
 *
 * [SchemeTonalSpot] is the default Material You variant: calm, low-chroma accents around the
 * seed hue. HCT maps the exact Material 3 tonal steps and stays in gamut, so the previous
 * manual tone/lerp approximation is gone. Wallpaper-based Dynamic Color still comes from the
 * platform on Android 12+; this runs when Dynamic Color is off or unavailable.
 */
private fun schemeFromSeed(seed: Color, dark: Boolean): ColorScheme {
    val scheme = SchemeTonalSpot(Hct.fromInt(seed.toArgb()), dark, 0.0)
    val colors = MaterialDynamicColors()
    fun role(color: DynamicColor): Color = Color(color.getArgb(scheme))

    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = role(colors.primary()),
        onPrimary = role(colors.onPrimary()),
        primaryContainer = role(colors.primaryContainer()),
        onPrimaryContainer = role(colors.onPrimaryContainer()),
        inversePrimary = role(colors.inversePrimary()),
        secondary = role(colors.secondary()),
        onSecondary = role(colors.onSecondary()),
        secondaryContainer = role(colors.secondaryContainer()),
        onSecondaryContainer = role(colors.onSecondaryContainer()),
        tertiary = role(colors.tertiary()),
        onTertiary = role(colors.onTertiary()),
        tertiaryContainer = role(colors.tertiaryContainer()),
        onTertiaryContainer = role(colors.onTertiaryContainer()),
        error = role(colors.error()),
        onError = role(colors.onError()),
        errorContainer = role(colors.errorContainer()),
        onErrorContainer = role(colors.onErrorContainer()),
        background = role(colors.background()),
        onBackground = role(colors.onBackground()),
        surface = role(colors.surface()),
        onSurface = role(colors.onSurface()),
        surfaceVariant = role(colors.surfaceVariant()),
        onSurfaceVariant = role(colors.onSurfaceVariant()),
        surfaceDim = role(colors.surfaceDim()),
        surfaceBright = role(colors.surfaceBright()),
        surfaceContainerLowest = role(colors.surfaceContainerLowest()),
        surfaceContainerLow = role(colors.surfaceContainerLow()),
        surfaceContainer = role(colors.surfaceContainer()),
        surfaceContainerHigh = role(colors.surfaceContainerHigh()),
        surfaceContainerHighest = role(colors.surfaceContainerHighest()),
        outline = role(colors.outline()),
        outlineVariant = role(colors.outlineVariant()),
        inverseSurface = role(colors.inverseSurface()),
        inverseOnSurface = role(colors.inverseOnSurface()),
        scrim = role(colors.scrim()),
        surfaceTint = role(colors.surfaceTint()),
        primaryFixed = role(colors.primaryFixed()),
        primaryFixedDim = role(colors.primaryFixedDim()),
        onPrimaryFixed = role(colors.onPrimaryFixed()),
        onPrimaryFixedVariant = role(colors.onPrimaryFixedVariant()),
        secondaryFixed = role(colors.secondaryFixed()),
        secondaryFixedDim = role(colors.secondaryFixedDim()),
        onSecondaryFixed = role(colors.onSecondaryFixed()),
        onSecondaryFixedVariant = role(colors.onSecondaryFixedVariant()),
        tertiaryFixed = role(colors.tertiaryFixed()),
        tertiaryFixedDim = role(colors.tertiaryFixedDim()),
        onTertiaryFixed = role(colors.onTertiaryFixed()),
        onTertiaryFixedVariant = role(colors.onTertiaryFixedVariant()),
    )
}

/**
 * Roboto Flex is packaged as a single variable font for now. Android's font
 * fallback chain supplies glyphs the font does not cover (CJK, Arabic, ...).
 *
 * TODO: latin-subset the font and ship static weight instances to cut APK size.
 */
val NotesFontFamily = FontFamily(
    Font(R.font.roboto_flex, weight = FontWeight.Normal),
    Font(R.font.roboto_flex, weight = FontWeight.Medium),
    Font(R.font.roboto_flex, weight = FontWeight.SemiBold),
    Font(R.font.roboto_flex, weight = FontWeight.Bold),
)

/**
 * Warm up Roboto Flex in every weight the UI uses once the first frame is on screen, so
 * opening search never pays for a first-time font parse. The measured text is discarded.
 */
@Composable
fun PreloadNotesFont() {
    val measurer = rememberTextMeasurer()
    LaunchedEffect(measurer) {
        withFrameNanos { }
        listOf(
            FontWeight.Normal,
            FontWeight.Medium,
            FontWeight.SemiBold,
            FontWeight.Bold,
        ).forEach { weight ->
            measurer.measure(
                text = "Aa",
                style = TextStyle(
                    fontFamily = NotesFontFamily,
                    fontWeight = weight,
                    fontSize = 16.sp,
                ),
            )
        }
    }
}

private val BaseTypography = Typography()

private val NotesTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = NotesFontFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = NotesFontFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = NotesFontFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = NotesFontFamily),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = NotesFontFamily),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = NotesFontFamily),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = NotesFontFamily),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = NotesFontFamily),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = NotesFontFamily),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = NotesFontFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = NotesFontFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = NotesFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = NotesFontFamily),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = NotesFontFamily),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = NotesFontFamily),
)

/**
 * App shape scale. All steps follow the M3 Expressive tokens: 4/8/12/16dp for the
 * baseline slots, 20dp large-increased, 28dp extra-large (cards, dialogs), 32dp
 * extra-large-increased, and 48dp extra-extra-large. Components read these through
 * [MaterialTheme.shapes], so cards and dialogs stay on the 28dp extra-large step.
 */
private val NotesShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    largeIncreased = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(48.dp),
)

/**
 * M3 Full token. Compose Material3 1.5's [Shapes] exposes the baseline and increased
 * steps but not Full, which is [CircleShape]. Keeping it next to the other scale steps
 * avoids raw 50% radii at call sites (search pill, selected sort row).
 */
val Shapes.full: CornerBasedShape
    get() = CircleShape

/**
 * Bottom-sheet top corners use the 28dp extra-large step only; the bottom edge stays
 * flush with the window. Top-start/top-end keeps the token RTL-safe.
 */
val Shapes.sheetTop: CornerBasedShape
    get() = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    seedColor: Color = Seed,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        // Dynamic Color unavailable (or disabled): the official HCT scheme drives the palette.
        else -> schemeFromSeed(seedColor, darkTheme)
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = NotesShapes,
        typography = NotesTypography,
        content = content,
    )
}
