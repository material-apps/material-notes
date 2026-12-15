@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.materialapps.notes.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.materialapps.notes.R
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.notesSheetColor
import com.materialapps.notes.sheetTop

data class SeedColorOption(val color: Color, @StringRes val nameRes: Int)

/**
 * Seed presets from light to dark, using Material palette tones: lime, yellow, amber,
 * orange, cyan, green, blue, teal, red, pink, purple, sepia, olive, ocean, rose, lavender,
 * paper, moss, slate, wisteria, sand, monochrome. Shared by the app theme picker and the
 * per-note theme picker.
 */
val SeedColorOptions = listOf(
    SeedColorOption(Color(0xFFCDDC39), R.string.color_lime),
    SeedColorOption(Color(SettingsPrefs.DEFAULT_SEED_COLOR), R.string.color_yellow),
    SeedColorOption(Color(0xFFFFB300), R.string.color_amber),
    SeedColorOption(Color(0xFFFB8C00), R.string.color_orange),
    SeedColorOption(Color(0xFF00BCD4), R.string.color_cyan),
    SeedColorOption(Color(0xFF4CAF50), R.string.color_green),
    SeedColorOption(Color(0xFF2196F3), R.string.color_blue),
    SeedColorOption(Color(0xFF009688), R.string.color_teal),
    SeedColorOption(Color(0xFFF44336), R.string.color_red),
    SeedColorOption(Color(0xFFE91E63), R.string.color_pink),
    SeedColorOption(Color(0xFF9C27B0), R.string.color_purple),
    SeedColorOption(Color(0xFF9C6644), R.string.color_sepia),
    SeedColorOption(Color(0xFF6B7F3C), R.string.color_olive),
    SeedColorOption(Color(0xFF2F6690), R.string.color_ocean),
    SeedColorOption(Color(0xFFA34462), R.string.color_rose),
    SeedColorOption(Color(0xFF7156A8), R.string.color_lavender),
    SeedColorOption(Color(0xFFC9A26B), R.string.color_paper),
    SeedColorOption(Color(0xFF8A9A5B), R.string.color_moss),
    SeedColorOption(Color(0xFF607D8B), R.string.color_slate),
    SeedColorOption(Color(0xFF9C8AC4), R.string.color_wisteria),
    SeedColorOption(Color(0xFFC2A878), R.string.color_sand),
    SeedColorOption(Color(SettingsPrefs.MONOCHROME_SEED_COLOR), R.string.color_monochrome),
)

@Composable
fun SeedSwatch(color: Color, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color, CircleShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            ),
    )
}

/** A hollow swatch with a slash, meaning "follow the app theme / no note color". */
@Composable
private fun NoColorSwatch(diameter: Dp) {
    val fill = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val slash = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(diameter)) {
        drawCircle(fill)
        drawCircle(outline, style = Stroke(width = 1.dp.toPx()))
        val extent = size.minDimension
        drawLine(
            color = slash,
            start = Offset(extent * 0.28f, extent * 0.72f),
            end = Offset(extent * 0.72f, extent * 0.28f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * One seed-color bottom sheet for both app and note themes. The presets scroll horizontally
 * as a single row of the shared [SeedColorOptions] palette.
 */
@Composable
fun ThemeColorSheet(
    title: String,
    subtitle: String?,
    selected: Color?,
    defaultSelected: Boolean = false,
    defaultLabel: String? = null,
    onSelect: (Color) -> Unit,
    onDefault: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = MaterialTheme.shapes.sheetTop,
        dragHandle = null,
        containerColor = notesSheetColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp),
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = 4.dp,
                        bottom = 12.dp,
                    ),
                )
            } else {
                Spacer(Modifier.height(12.dp))
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (defaultLabel != null && onDefault != null) {
                    item {
                        Column(
                            modifier = Modifier
                                .width(64.dp)
                                .selectable(
                                    selected = defaultSelected,
                                    role = Role.RadioButton,
                                    onClick = { onDefault?.invoke() },
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .then(
                                        if (defaultSelected) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                NoColorSwatch(36.dp)
                            }
                            Text(
                                text = defaultLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
                items(SeedColorOptions) { option ->
                    val isSelected = selected == option.color
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(option.color) },
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            SeedSwatch(color = option.color, size = 36.dp)
                        }
                        Text(
                            text = stringResource(option.nameRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
