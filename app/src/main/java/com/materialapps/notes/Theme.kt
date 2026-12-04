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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp

/** Brand fallback seed, used when Dynamic Color is unavailable. */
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
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = NotesTypography,
        content = content,
    )
}
