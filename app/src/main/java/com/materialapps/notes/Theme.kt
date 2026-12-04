package com.materialapps.notes

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/** Brand seed (#5B3DF5): the default manual palette and pre-Android 12 fallback. */
private val Seed = Color(0xFF5B3DF5)

private val LightColors = lightColorScheme(
    primary = Seed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5DEFF),
    onPrimaryContainer = Color(0xFF170065),
    inversePrimary = Color(0xFFC7BFFF),
    secondary = Color(0xFF5F5C71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5DFF9),
    onSecondaryContainer = Color(0xFF1C1B2E),
    tertiary = Color(0xFF7C5266),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8E8),
    onTertiaryContainer = Color(0xFF31101F),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFEFBFF),
    onBackground = Color(0xFF1B1B1F),
    surface = Color(0xFFFEFBFF),
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFE5E0EC),
    onSurfaceVariant = Color(0xFF47464F),
    surfaceDim = Color(0xFFDFD9E2),
    surfaceBright = Color(0xFFFEFBFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF2ECF4),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E1E9),
    outline = Color(0xFF787680),
    outlineVariant = Color(0xFFC9C5D0),
    inverseSurface = Color(0xFF303034),
    inverseOnSurface = Color(0xFFF3EFF7),
    surfaceTint = Seed,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC7BFFF),
    onPrimary = Color(0xFF2A0091),
    primaryContainer = Color(0xFF4326CC),
    onPrimaryContainer = Color(0xFFE5DEFF),
    inversePrimary = Seed,
    secondary = Color(0xFFC9C3DD),
    onSecondary = Color(0xFF313042),
    secondaryContainer = Color(0xFF474559),
    onSecondaryContainer = Color(0xFFE5DFF9),
    tertiary = Color(0xFFEFB8D0),
    onTertiary = Color(0xFF4A2538),
    tertiaryContainer = Color(0xFF633C50),
    onTertiaryContainer = Color(0xFFFFD8E8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    // Window plate only. Screens paint surfaceContainerLow; surfaceContainerLowest is the
    // base the tinted card/pill surface is derived from. The deepest step keeps the
    // status/navigation insets from reading as pure black.
    background = Color(0xFF0F0D13),
    onBackground = Color(0xFFE5E1E9),
    surface = Color(0xFF1B1B1F),
    onSurface = Color(0xFFE5E1E9),
    surfaceVariant = Color(0xFF47464F),
    onSurfaceVariant = Color(0xFFC9C5D0),
    surfaceDim = Color(0xFF1B1B1F),
    surfaceBright = Color(0xFF3B383E),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1B1B1F),
    surfaceContainer = Color(0xFF1F1D24),
    surfaceContainerHigh = Color(0xFF2A2830),
    surfaceContainerHighest = Color(0xFF35333B),
    outline = Color(0xFF92909A),
    outlineVariant = Color(0xFF47464F),
    inverseSurface = Color(0xFFE5E1E9),
    inverseOnSurface = Color(0xFF303034),
    surfaceTint = Color(0xFFC7BFFF),
)

/**
 * Small HSL helper used by [seedScheme]. HSL is a dependency-free stand-in for HCT.
 */
private data class Hsl(val hue: Float, val saturation: Float, val lightness: Float)

/**
 * RGB -> HSL conversion matching the platform colorToHSL without relying on
 * platform desugaring (that API is not available below API 26).
 */
private fun Color.toHsl(): Hsl {
    val argb = toArgb()
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f

    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val lightness = (max + min) / 2f

    if (delta == 0f) {
        return Hsl(0f, 0f, lightness.coerceIn(0f, 1f))
    }

    val hue = when (max) {
        r -> ((g - b) / delta) % 6f
        g -> ((b - r) / delta) + 2f
        else -> ((r - g) / delta) + 4f
    } * 60f

    val saturation = delta / (1f - abs(2f * lightness - 1f))

    return Hsl(
        hue = (if (hue < 0f) hue + 360f else hue).coerceIn(0f, 360f),
        saturation = saturation.coerceIn(0f, 1f),
        lightness = lightness.coerceIn(0f, 1f),
    )
}

private fun tone(
    hsl: Hsl,
    lightness: Float,
    saturation: Float = hsl.saturation,
    hueShift: Float = 0f,
): Color = Color.hsl(
    hue = (hsl.hue + hueShift + 360f) % 360f,
    saturation = saturation.coerceIn(0f, 1f),
    lightness = lightness.coerceIn(0f, 1f),
)

/**
 * Neutral surface tone carrying a 3% trace of the seed hue. Keeps backgrounds close to
 * grey while letting a green seed read green-grey and a violet seed read violet-grey
 * instead of inheriting the bundled violet fallback.
 */
private fun neutral(hsl: Hsl, lightness: Float): Color = tone(
    hsl,
    lightness = lightness,
    saturation = hsl.saturation * 0.03f,
)

/**
 * Content color for a light-theme seed. Mid-tone seeds (orange, amber) read better with
 * dark content; darker seeds keep white. 0.25 is where white drops below ~4.5:1.
 */
private fun onSeed(seed: Color): Color =
    if (seed.luminance() > 0.25f) Color(0xFF1B1B1F) else Color.White

/**
 * Builds an approximated Material 3 scheme from a user-selected seed.
 *
 * No new dependency is allowed, so Material Color Utilities' HCT tonal palettes are not
 * available. Accent roles (primary/secondary/tertiary) are instead rebuilt from the seed
 * in HSL, while neutral and error roles are inherited from the bundled fallback schemes.
 * This is an approximation rather than a full tonal-palette implementation: hues and
 * containers follow the seed, but exact M3 contrast/tone steps are not guaranteed.
 *
 * Material You wallpaper colors take precedence whenever they are enabled; this is only
 * used when Dynamic Color is off (or unavailable below Android 12).
 */
private fun seedScheme(seed: Color, dark: Boolean): ColorScheme {
    val hsl = seed.toHsl()
    val primary = if (dark) tone(hsl, lightness = 0.80f) else seed
    val primaryContainer = if (dark) {
        tone(hsl, lightness = 0.40f)
    } else {
        tone(hsl, lightness = 0.92f, saturation = hsl.saturation * 0.9f)
    }

    return (if (dark) DarkColors else LightColors).copy(
        primary = primary,
        onPrimary = if (dark) tone(hsl, lightness = 0.20f) else onSeed(seed),
        primaryContainer = primaryContainer,
        onPrimaryContainer = if (dark) {
            tone(hsl, lightness = 0.90f)
        } else {
            tone(hsl, lightness = 0.16f)
        },
        inversePrimary = if (dark) seed else tone(hsl, lightness = 0.80f),
        secondary = tone(
            hsl,
            lightness = if (dark) 0.80f else 0.42f,
            saturation = hsl.saturation * 0.30f,
        ),
        onSecondary = if (dark) {
            tone(hsl, lightness = 0.20f, saturation = hsl.saturation * 0.30f)
        } else {
            Color.White
        },
        secondaryContainer = tone(
            hsl,
            lightness = if (dark) 0.30f else 0.92f,
            saturation = hsl.saturation * 0.25f,
        ),
        onSecondaryContainer = tone(
            hsl,
            lightness = if (dark) 0.90f else 0.16f,
            saturation = hsl.saturation * 0.30f,
        ),
        tertiary = tone(
            hsl,
            lightness = if (dark) 0.80f else 0.38f,
            saturation = hsl.saturation * 0.35f,
            hueShift = 60f,
        ),
        onTertiary = if (dark) {
            tone(hsl, lightness = 0.20f, saturation = hsl.saturation * 0.35f, hueShift = 60f)
        } else {
            Color.White
        },
        tertiaryContainer = tone(
            hsl,
            lightness = if (dark) 0.30f else 0.90f,
            saturation = hsl.saturation * 0.45f,
            hueShift = 60f,
        ),
        onTertiaryContainer = tone(
            hsl,
            lightness = if (dark) 0.90f else 0.16f,
            saturation = hsl.saturation * 0.45f,
            hueShift = 60f,
        ),
        // Neutral roles are rebuilt from the seed as well, at a 3% trace of its saturation.
        // Otherwise every seed would keep the violet-grey neutrals of the bundled fallback
        // scheme (for example #F7F2FA), which reads as a purple ghost under green or orange.
        background = neutral(hsl, if (dark) 0.06f else 0.99f),
        onBackground = neutral(hsl, if (dark) 0.90f else 0.11f),
        surface = neutral(hsl, if (dark) 0.11f else 0.99f),
        onSurface = neutral(hsl, if (dark) 0.90f else 0.11f),
        surfaceVariant = neutral(hsl, if (dark) 0.28f else 0.90f),
        onSurfaceVariant = neutral(hsl, if (dark) 0.78f else 0.28f),
        surfaceDim = neutral(hsl, if (dark) 0.11f else 0.88f),
        surfaceBright = neutral(hsl, if (dark) 0.23f else 0.99f),
        surfaceContainerLowest = neutral(hsl, if (dark) 0.06f else 1.00f),
        surfaceContainerLow = neutral(hsl, if (dark) 0.11f else 0.96f),
        surfaceContainer = neutral(hsl, if (dark) 0.13f else 0.94f),
        surfaceContainerHigh = neutral(hsl, if (dark) 0.17f else 0.92f),
        surfaceContainerHighest = neutral(hsl, if (dark) 0.21f else 0.90f),
        outline = neutral(hsl, if (dark) 0.58f else 0.47f),
        outlineVariant = neutral(hsl, if (dark) 0.28f else 0.79f),
        inverseSurface = neutral(hsl, if (dark) 0.90f else 0.19f),
        inverseOnSurface = neutral(hsl, if (dark) 0.19f else 0.94f),
        surfaceTint = primary,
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

        // Dynamic Color unavailable (or disabled): the manual seed drives the scheme.
        else -> seedScheme(seedColor, darkTheme)
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = NotesTypography,
        content = content,
    )
}
