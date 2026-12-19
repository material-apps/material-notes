package com.materialapps.notes

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialapps.notes.data.SettingsPrefs
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeTonalSpot
import java.util.Locale

/** Brand seed (#FFC107, brand yellow): default seed for the non-wallpaper scheme. */
private val Seed = Color(0xFFFFC107)

/**
 * Builds the app scheme from a user-selected seed with Material Color Utilities' official HCT
 * implementation.
 *
 * [SchemeTonalSpot] is the default Material You variant: calm, low-chroma accents around the
 * seed hue. The monochrome seed ([SettingsPrefs.MONOCHROME_SEED_COLOR]) instead uses
 * [SchemeMonochrome], which drops chroma entirely and yields a genuine black/white/gray
 * scheme. HCT maps the exact Material 3 tonal steps and stays in gamut, so the previous
 * manual tone/lerp approximation is gone. [contrastLevel] follows the Material contrast scale:
 * 0.0 standard, 0.5 medium, 1.0 high. Wallpaper-based Dynamic Color still comes from the
 * platform on Android 12+; this runs when Dynamic Color is off or unavailable.
 */
private fun schemeFromSeed(seed: Color, dark: Boolean, contrastLevel: Double): ColorScheme {
    val seedArgb = seed.toArgb()
    val scheme = if (seedArgb == SettingsPrefs.MONOCHROME_SEED_COLOR) {
        SchemeMonochrome(Hct.fromInt(seedArgb), dark, contrastLevel)
    } else {
        SchemeTonalSpot(Hct.fromInt(seedArgb), dark, contrastLevel)
    }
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
 * Inter is the readability family for UI and note content. It ships as one variable font
 * bundled unmodified; each weight entry reuses the same file and selects a real instance
 * through the `wght` axis instead of a synthetic bold. The system fallback chain covers
 * scripts it does not cover (Arabic, Bengali, Hindi, Urdu, CJK, Korean).
 */
val NotesFontFamily = FontFamily(
    Font(
        R.font.inter_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        R.font.inter_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        R.font.inter_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        R.font.inter_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

/**
 * Unbounded is the app style/chrome family. It ships as one variable font bundled unmodified;
 * each weight entry selects a real instance through the `wght` axis. Scripts it does not cover
 * (Arabic, Bengali, Greek, Hindi, Urdu, CJK, Korean) fall back to system Noto sans.
 */
val NotesDisplayFontFamily = FontFamily(
    Font(
        R.font.unbounded_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        R.font.unbounded_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        R.font.unbounded_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        R.font.unbounded_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

/**
 * Static 700-weight instance of Inter. The variable font's `wght` axis does not render bold
 * reliably on every platform text stack (notably API 26-27 variation handling), so real bold
 * spans use this dedicated instance.
 */
val NotesBoldFontFamily = FontFamily(
    Font(
        R.font.inter_bold,
        weight = FontWeight.Bold,
    ),
)

/**
 * Warm up Inter and Unbounded in every weight the UI uses once the first frame is on
 * screen, so opening search never pays for a first-time font parse. The measured text is
 * discarded.
 */
@Composable
fun PreloadNotesFont() {
    val measurer = rememberTextMeasurer()
    LaunchedEffect(measurer) {
        withFrameNanos { }
        listOf(NotesFontFamily, NotesDisplayFontFamily).forEach { family ->
            listOf(
                FontWeight.Normal,
                FontWeight.Medium,
                FontWeight.SemiBold,
                FontWeight.Bold,
            ).forEach { weight ->
                measurer.measure(
                    text = "Aa",
                    style = TextStyle(
                        fontFamily = family,
                        fontWeight = weight,
                        fontSize = 16.sp,
                    ),
                )
            }
        }
    }
}

private val BaseTypography = Typography()

/**
 * Material 3 splits the scale between two families: Unbounded carries the display, headline,
 * and titleLarge chrome slots (screen and sheet titles, empty-state headlines, the About
 * header), while Inter carries titleMedium/titleSmall, body, and label readability slots.
 * Material 3.5 adds 15 emphasized styles next to the baseline styles; each defaults to its own
 * heavier Material weight token, so copying only the family keeps those weights intact.
 * Components keep the baseline styles, so selected, action, and headline text opts into the
 * emphasized token explicitly at the call site. Note content overrides any display-derived
 * style (such as the editor title) back to NotesFontFamily at the call site.
 */
private val NotesTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = NotesDisplayFontFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = NotesDisplayFontFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = NotesDisplayFontFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = NotesDisplayFontFamily),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = NotesDisplayFontFamily),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = NotesDisplayFontFamily),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = NotesDisplayFontFamily),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = NotesFontFamily),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = NotesFontFamily),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = NotesFontFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = NotesFontFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = NotesFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = NotesFontFamily),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = NotesFontFamily),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = NotesFontFamily),
    displayLargeEmphasized = BaseTypography.displayLargeEmphasized.copy(fontFamily = NotesDisplayFontFamily),
    displayMediumEmphasized = BaseTypography.displayMediumEmphasized.copy(fontFamily = NotesDisplayFontFamily),
    displaySmallEmphasized = BaseTypography.displaySmallEmphasized.copy(fontFamily = NotesDisplayFontFamily),
    headlineLargeEmphasized = BaseTypography.headlineLargeEmphasized.copy(fontFamily = NotesDisplayFontFamily),
    headlineMediumEmphasized = BaseTypography.headlineMediumEmphasized.copy(fontFamily = NotesDisplayFontFamily),
    headlineSmallEmphasized = BaseTypography.headlineSmallEmphasized.copy(fontFamily = NotesDisplayFontFamily),
    titleLargeEmphasized = BaseTypography.titleLargeEmphasized.copy(fontFamily = NotesDisplayFontFamily),
    titleMediumEmphasized = BaseTypography.titleMediumEmphasized.copy(fontFamily = NotesFontFamily),
    titleSmallEmphasized = BaseTypography.titleSmallEmphasized.copy(fontFamily = NotesFontFamily),
    bodyLargeEmphasized = BaseTypography.bodyLargeEmphasized.copy(fontFamily = NotesFontFamily),
    bodyMediumEmphasized = BaseTypography.bodyMediumEmphasized.copy(fontFamily = NotesFontFamily),
    bodySmallEmphasized = BaseTypography.bodySmallEmphasized.copy(fontFamily = NotesFontFamily),
    labelLargeEmphasized = BaseTypography.labelLargeEmphasized.copy(fontFamily = NotesFontFamily),
    labelMediumEmphasized = BaseTypography.labelMediumEmphasized.copy(fontFamily = NotesFontFamily),
    labelSmallEmphasized = BaseTypography.labelSmallEmphasized.copy(fontFamily = NotesFontFamily),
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

/**
 * True-black AMOLED variant of a dark scheme. The generated dark scheme still supplies the
 * accent, container, error, outline, inverse, and content roles, so accents from either
 * Dynamic Color or the seed scheme stay untouched; only the neutral surfaces are replaced
 * with true black and near-black tonal steps. Page background (`surfaceContainerLow`) is
 * true black, while cards/sheets (`surfaceContainerHigh`) and bars (`surfaceContainer`)
 * keep subtle separation from the page.
 */
private fun ColorScheme.forBlackTheme(): ColorScheme = copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF050505),
    surfaceContainerLow = Color(0xFF000000),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF171717),
    surfaceContainerHighest = Color(0xFF1D1D1D),
    surfaceBright = Color(0xFF222222),
    surfaceVariant = Color(0xFF141414),
    surfaceTint = primary,
)

/**
 * App theme.
 *
 * [contrastLevel] is Material's scheme contrast: 0.0 standard, 0.5 medium, 1.0 high. It only
 * affects the seed-based scheme; Dynamic Color keeps the platform's own contrast handling.
 * Android does not expose a system-wide contrast tri-state on every supported API level, so
 * the theme defaults to standard and callers can pass an explicit level when they have one.
 * [blackTheme] forces the dark scheme and applies the true-black AMOLED surface override;
 * other modes are unchanged.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    blackTheme: Boolean = false,
    dynamicColor: Boolean = true,
    seedColor: Color = Seed,
    contrastLevel: Double = 0.0,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dark = darkTheme || blackTheme
    val baseScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        // Dynamic Color unavailable (or disabled): the official HCT scheme drives the palette.
        else -> schemeFromSeed(seedColor, dark, contrastLevel)
    }
    val colorScheme = if (blackTheme) baseScheme.forBlackTheme() else baseScheme

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = NotesShapes,
        typography = NotesTypography,
        content = content,
    )
}

/**
 * True when the active scheme is dark. Compares the surface luminance instead of any single
 * role so the same check covers seed-based, monochrome, and Dynamic Color schemes.
 */
@Composable
fun isNotesDarkScheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/**
 * Page background: the low container tone in both themes. Keeping the page on the same
 * container level in dark mode means a seed change visibly shifts the background, while the
 * cards and bars stay one level above it.
 */
@Composable
fun notesPageColor(): Color = MaterialTheme.colorScheme.surfaceContainerLow

/**
 * Card and search-pill surface: a high container tone in dark mode for tonal separation from
 * the page, and the lowest container tone in light mode as before.
 */
@Composable
fun notesCardColor(): Color = if (isNotesDarkScheme()) {
    MaterialTheme.colorScheme.surfaceContainerHigh
} else {
    MaterialTheme.colorScheme.surfaceContainerLowest
}

/** Bottom-sheet surface: high container in dark mode, lowest container in light mode. */
@Composable
fun notesSheetColor(): Color = if (isNotesDarkScheme()) {
    MaterialTheme.colorScheme.surfaceContainerHigh
} else {
    MaterialTheme.colorScheme.surfaceContainerLowest
}

/**
 * Parses a note tint into a seed color. The empty string means default (the app theme), and
 * anything that is not a 6- or 8-digit hex value (optional leading `#`) is treated the same
 * way, so legacy values such as `primary` never crash and simply fall back to the app theme.
 */
fun noteSeedColor(tint: String): Color? {
    val hex = tint.trim().removePrefix("#")
    if (hex.length != 6 && hex.length != 8) return null
    val rgb = if (hex.length == 8) hex.substring(2) else hex
    val value = rgb.toIntOrNull(16) ?: return null
    return Color(0xFF000000.toInt() or value)
}

/** Encodes a note seed as an uppercase 6-digit RGB hex string, with no `#`. */
fun noteSeedString(color: Color): String =
    String.format(Locale.US, "%06X", color.toArgb() and 0xFFFFFF)

/**
 * Full scheme derived from a note's seed, or the app scheme when the note has no valid seed.
 * Uses the same HCT pipeline as [NotesTheme], so a note page, its content, and its card share
 * the tonal relationships of the app while changing hue with the seed.
 */
@Composable
fun noteColorScheme(tint: String): ColorScheme {
    val seed = noteSeedColor(tint)
    val dark = isNotesDarkScheme()
    return if (seed == null) {
        MaterialTheme.colorScheme
    } else {
        remember(seed, dark) { schemeFromSeed(seed, dark, 0.0) }
    }
}

/**
 * Note page background under the note scheme: the seed's container when tinted, otherwise the
 * low container tone.
 */
@Composable
fun notePageColor(tint: String): Color {
    val scheme = noteColorScheme(tint)
    return if (noteSeedColor(tint) != null) {
        scheme.primaryContainer
    } else {
        scheme.surfaceContainerLow
    }
}

/** Note card surface under the note scheme, matching [notesCardColor]'s light/dark rule. */
@Composable
fun noteCardColor(tint: String): Color {
    val scheme = noteColorScheme(tint)
    return when {
        noteSeedColor(tint) != null -> scheme.primaryContainer
        isNotesDarkScheme() -> scheme.surfaceContainerHigh
        else -> scheme.surfaceContainerLowest
    }
}

/**
 * Re-themes note content with a seed-based scheme while leaving app chrome outside this
 * wrapper on the app theme. The empty or invalid tint keeps the app scheme.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NoteContentTheme(tint: String, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = noteColorScheme(tint),
        motionScheme = MotionScheme.expressive(),
        shapes = NotesShapes,
        typography = NotesTypography,
        content = content,
    )
}

/** Container, primary content, muted content, and hairline roles for a note's seed theme. */
data class NotePalette(
    val container: Color,
    val content: Color,
    val muted: Color,
    val outline: Color,
)

/**
 * Per-note roles under the note's seed scheme. A tinted page and card both sit on the seed's
 * pastel container, so their content follows it; the default tint falls back to the app scheme
 * and keeps the established page and card surfaces.
 */
@Composable
fun notePalette(tint: String, page: Boolean): NotePalette {
    val scheme = noteColorScheme(tint)
    val tinted = noteSeedColor(tint) != null
    return NotePalette(
        container = if (page) notePageColor(tint) else noteCardColor(tint),
        // Tinted pages and cards use the seed's pastel container; text roles must follow it.
        content = if (tinted) scheme.onPrimaryContainer else scheme.onSurface,
        muted = if (tinted) {
            scheme.onPrimaryContainer.copy(alpha = 0.76f)
        } else {
            scheme.onSurfaceVariant
        },
        outline = scheme.outlineVariant,
    )
}

/**
 * Top app bar surface: one tonal step above the dark page so the bar separates from content,
 * and the low container tone in light mode as before.
 */
@Composable
fun notesBarColor(): Color = if (isNotesDarkScheme()) {
    MaterialTheme.colorScheme.surfaceContainer
} else {
    MaterialTheme.colorScheme.surfaceContainerLow
}
