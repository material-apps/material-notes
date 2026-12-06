@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.materialapps.notes.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.materialapps.notes.R
import com.materialapps.notes.data.SettingsPrefs

data class SeedColorOption(val color: Color, @StringRes val nameRes: Int)

/**
 * Seed presets in spectrum order: red, orange, amber, yellow, lime, green, teal, cyan, blue,
 * purple, pink, monochrome. Shared by the app theme picker and the per-note theme picker.
 */
val SeedColorOptions = listOf(
    SeedColorOption(Color(0xFFB3261E), R.string.color_red),
    SeedColorOption(Color(0xFF8B5000), R.string.color_orange),
    SeedColorOption(Color(0xFF7D5700), R.string.color_amber),
    SeedColorOption(Color(SettingsPrefs.DEFAULT_SEED_COLOR), R.string.color_yellow),
    SeedColorOption(Color(0xFF4C662B), R.string.color_lime),
    SeedColorOption(Color(0xFF386A20), R.string.color_green),
    SeedColorOption(Color(0xFF006A6A), R.string.color_teal),
    SeedColorOption(Color(0xFF006874), R.string.color_cyan),
    SeedColorOption(Color(0xFF0061A4), R.string.color_blue),
    SeedColorOption(Color(0xFF6750A4), R.string.color_purple),
    SeedColorOption(Color(0xFF984061), R.string.color_pink),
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

/**
 * One seed-color bottom sheet for both app and note themes. The optional Default row lets a
 * note fall back to the app theme; the grid is the shared [SeedColorOptions] spectrum.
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
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
            if (defaultLabel != null && onDefault != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .selectable(
                            selected = defaultSelected,
                            role = Role.RadioButton,
                            onClick = { onDefault?.invoke() },
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                        SeedSwatch(MaterialTheme.colorScheme.primary, 36.dp)
                    }
                    Spacer(Modifier.size(12.dp))
                    Text(
                        text = defaultLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            SeedColorOptions.chunked(4).forEach { rowOptions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowOptions.forEach { option ->
                        val isSelected = !defaultSelected && selected == option.color
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 72.dp)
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
                    repeat(4 - rowOptions.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
