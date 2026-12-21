package com.materialapps.notes.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.materialapps.notes.data.AttachmentStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared photo strip for note cards: up to three images laid out side by side by aspect ratio
 * inside the card's top corners. Active notes read `filesDir/attachments`; Bin cards read the
 * note's `filesDir/trash-attachments/<noteId>` folder instead.
 */
@Composable
internal fun NoteCardImages(
    noteId: String,
    images: List<String>,
    fromTrash: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val aspects by produceState<Map<String, Float>>(
        initialValue = emptyMap(),
        key1 = images to noteId,
        key2 = fromTrash,
    ) {
        value = withContext(Dispatchers.IO) {
            images.associateWith { path ->
                if (fromTrash) {
                    AttachmentStore.trashAspect(context, noteId, path) ?: 1f
                } else {
                    AttachmentStore.aspect(context, path) ?: 1f
                }
            }
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = 2.dp
        val totalAspect = images.sumOf { (aspects[it] ?: 1f).toDouble() }.toFloat()
        val usable = maxWidth - gap * (images.size - 1)
        val height = usable / totalAspect
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            images.forEach { path ->
                val ratio = (aspects[path] ?: 1f) / totalAspect
                val bitmap by produceState<Bitmap?>(
                    initialValue = null,
                    key1 = path,
                    key2 = noteId to fromTrash,
                ) {
                    value = withContext(Dispatchers.IO) {
                        if (fromTrash) {
                            AttachmentStore.trashLoad(context, noteId, path, 512)
                        } else {
                            AttachmentStore.load(context, path, 512)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .width(usable * ratio)
                        .height(height)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    val image = bitmap
                    if (image != null) {
                        Image(
                            bitmap = image.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
