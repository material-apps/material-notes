package com.materialapps.notes

import androidx.compose.ui.graphics.Color
import com.materialapps.notes.data.AttachmentStore
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.model.Note
import com.materialapps.notes.model.NoteSpan
import com.materialapps.notes.ui.SeedColorOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PureHelpersTest {

    @Test
    fun attachmentPathsMustStayUnderAttachmentsRoot() {
        assertTrue(AttachmentStore.isSafePath("attachments/note-1_A/img.webp"))
        assertTrue(AttachmentStore.isSafePath("attachments/n/.hidden"))

        assertFalse(AttachmentStore.isSafePath(""))
        assertFalse(AttachmentStore.isSafePath("attachments/n/img.webp/"))
        assertFalse(AttachmentStore.isSafePath("attachments/n"))
        assertFalse(AttachmentStore.isSafePath("/attachments/n/img.webp"))
        assertFalse(AttachmentStore.isSafePath("attachments//img.webp"))
        assertFalse(AttachmentStore.isSafePath("attachments/n/a/b.webp"))
        assertFalse(AttachmentStore.isSafePath("attachments/n/../img.webp"))
        assertFalse(AttachmentStore.isSafePath("attachments/n\\img.webp"))
        assertFalse(AttachmentStore.isSafePath("attachments/n/img webp"))
        assertFalse(AttachmentStore.isSafePath("other/n/img.webp"))
        assertFalse(AttachmentStore.isSafePath("attachments/n/" + "a".repeat(200)))
    }

    @Test
    fun seedPresetsHaveUniqueColorsAndNames() {
        assertEquals(22, SeedColorOptions.size)
        val colors = SeedColorOptions.map { it.color.value }
        assertEquals(colors.size, colors.distinct().size)
        val names = SeedColorOptions.map { it.nameRes }
        assertEquals(names.size, names.distinct().size)
    }

    @Test
    fun seedPresetsKeepDefaultYellowFirstAndMonochromeLast() {
        assertEquals(Color(SettingsPrefs.DEFAULT_SEED_COLOR), SeedColorOptions[1].color)
        assertEquals(Color(SettingsPrefs.MONOCHROME_SEED_COLOR), SeedColorOptions.last().color)
        assertTrue(SeedColorOptions.any { it.color == Color(SettingsPrefs.DEFAULT_SEED_COLOR) })
        assertTrue(SeedColorOptions.any { it.color == Color(SettingsPrefs.MONOCHROME_SEED_COLOR) })
    }

    @Test
    fun noteDefaultsAndSpanTypesAreStable() {
        val note = Note(
            id = "n",
            title = "t",
            body = "b",
            createdAt = 1L,
            updatedAt = 2L,
        )
        assertTrue(note.spans.isEmpty())
        assertTrue(note.labelIds.isEmpty())
        assertTrue(note.labelDates.isEmpty())
        assertEquals("", note.tint)
        assertTrue(note.images.isEmpty())
        assertFalse(note.archived)
        assertEquals(0L, note.archivedAt)
        assertFalse(note.pinned)
        assertEquals(0L, note.order)
        assertEquals(
            setOf(
                NoteSpan.BOLD,
                NoteSpan.ITALIC,
                NoteSpan.STRIKE,
                NoteSpan.UNDERLINE,
                NoteSpan.H1,
                NoteSpan.H2,
                NoteSpan.H3,
                NoteSpan.H4,
            ),
            NoteSpan.TYPES,
        )
    }
}
