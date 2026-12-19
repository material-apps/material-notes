package com.materialapps.notes.data

import com.materialapps.notes.model.Note
import com.materialapps.notes.model.NoteSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownCodecTest {

    @Test
    fun encodeDecodeRoundTripPreservesNoteFields() {
        val note = Note(
            id = "note-1_A",
            title = "Quoted \"title\" \\ slash\nsecond line\ttab",
            body = "Body line",
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_100_000L,
            labelIds = listOf("work", "home"),
            labelDates = mapOf("work" to 42L, "home" to 0L, "gone" to 99L),
            tint = "FFC107",
            images = listOf(
                "attachments/note-1_A/img.webp",
                "../evil.webp",
                "attachments/note-1_A/../x.webp",
            ),
            archived = true,
            archivedAt = 1_700_000_200_000L,
            pinned = true,
            order = 7L,
        )

        val encoded = MarkdownCodec.encode(note)
        val decoded = MarkdownCodec.decode(note.id, encoded)
        assertNotNull(decoded)
        val roundTripped = decoded!!

        assertEquals(note.id, roundTripped.id)
        assertEquals(note.title, roundTripped.title)
        assertEquals(note.body, roundTripped.body)
        assertEquals(note.createdAt, roundTripped.createdAt)
        assertEquals(note.updatedAt, roundTripped.updatedAt)
        assertEquals(note.labelIds, roundTripped.labelIds)
        assertEquals(mapOf("work" to 42L), roundTripped.labelDates)
        assertEquals(note.tint, roundTripped.tint)
        assertEquals(listOf("attachments/note-1_A/img.webp"), roundTripped.images)
        assertTrue(roundTripped.archived)
        assertEquals(note.archivedAt, roundTripped.archivedAt)
        assertTrue(roundTripped.pinned)
        assertEquals(note.order, roundTripped.order)
        assertEquals(0L, roundTripped.deletedAt)
        // Active notes keep the original frontmatter shape (no deletedAt field).
        assertFalse(encoded.contains("deletedAt:"))
    }

    @Test
    fun trashDeletedAtRoundTripsAndIsOptional() {
        val note = Note(
            id = "trash-1",
            title = "Trashed",
            body = "Body",
            createdAt = 10L,
            updatedAt = 20L,
            deletedAt = 1_700_000_300_000L,
        )

        val encoded = MarkdownCodec.encode(note)
        assertTrue(encoded.contains("deletedAt: 1700000300000"))
        val decoded = MarkdownCodec.decode(note.id, encoded)
        assertNotNull(decoded)
        assertEquals(note.deletedAt, decoded!!.deletedAt)

        val legacy = MarkdownCodec.decode("n-old", "---\ntitle: Old\n---\nBody")
        assertNotNull(legacy)
        assertEquals(0L, legacy!!.deletedAt)

        val malformed = MarkdownCodec.decode(
            "n-bad",
            "---\ntitle: Bad\ndeletedAt: nope\n---\nBody",
        )
        assertNotNull(malformed)
        assertEquals(0L, malformed!!.deletedAt)
    }

    @Test
    fun markdownRoundTripPreservesBlocksAndInlineSpans() {
        val body = "Heading\nbold italic\n☐  task\n☑  done\n• item\n❝ quote\n1. first"
        val spans = listOf(
            NoteSpan(NoteSpan.H1, 0, 7),
            NoteSpan(NoteSpan.BOLD, 8, 12),
            NoteSpan(NoteSpan.ITALIC, 13, 19),
        )

        val markdown = MarkdownCodec.bodyToMarkdown(body, spans)
        assertEquals(
            "# Heading\n**bold** *italic*\n- [ ] task\n- [x] done\n- item\n> quote\n1. first",
            markdown,
        )

        val (decodedBody, decodedSpans) = MarkdownCodec.bodyFromMarkdown(markdown)
        assertEquals(body, decodedBody)
        assertEquals(spans, decodedSpans)
    }

    @Test
    fun markdownRoundTripPreservesAllInlineStyles() {
        val body = "bold italic strike under"
        val spans = listOf(
            NoteSpan(NoteSpan.BOLD, 0, 4),
            NoteSpan(NoteSpan.ITALIC, 5, 11),
            NoteSpan(NoteSpan.STRIKE, 12, 18),
            NoteSpan(NoteSpan.UNDERLINE, 19, 24),
        )

        val markdown = MarkdownCodec.bodyToMarkdown(body, spans)
        assertEquals("**bold** *italic* ~~strike~~ <u>under</u>", markdown)

        val (decodedBody, decodedSpans) = MarkdownCodec.bodyFromMarkdown(markdown)
        assertEquals(body, decodedBody)
        assertEquals(spans, decodedSpans)
    }

    @Test
    fun markdownCheckboxPrefixesNormalizeToInternalForm() {
        val (body, spans) = MarkdownCodec.bodyFromMarkdown(
            "- [ ] open\n- [x] done\n- [X] upper",
        )
        assertEquals("☐  open\n☑  done\n☑  upper", body)
        assertTrue(spans.isEmpty())

        assertEquals(
            "- [ ] legacy\n- [x] done",
            MarkdownCodec.bodyToMarkdown("☐ legacy\n☑  done", emptyList()),
        )
    }

    @Test
    fun markdownRoundTripEscapesLiteralBlockAndInlineSyntax() {
        val body = listOf(
            "# not heading",
            "> not quote",
            "- not list",
            "+ not list",
            "1. not list",
            "---",
            "literal *star* ~tilde~ <tag> \\ slash",
        ).joinToString("\n")

        val markdown = MarkdownCodec.bodyToMarkdown(body, emptyList())
        val (decodedBody, spans) = MarkdownCodec.bodyFromMarkdown(markdown)
        assertEquals(body, decodedBody)
        assertTrue(spans.isEmpty())
    }

    @Test
    fun safeIdsAreValidatedAndUnsafeDecodeIdsAreRejected() {
        assertTrue(MarkdownCodec.isSafeId("note-1_A"))
        assertTrue(MarkdownCodec.isSafeId("A"))
        assertFalse(MarkdownCodec.isSafeId(""))
        assertFalse(MarkdownCodec.isSafeId("   "))
        assertFalse(MarkdownCodec.isSafeId("note.md"))
        assertFalse(MarkdownCodec.isSafeId("../evil"))
        assertFalse(MarkdownCodec.isSafeId("folder/note"))
        assertFalse(MarkdownCodec.isSafeId("note id"))

        assertNull(MarkdownCodec.decode("../evil", "body"))
        assertNull(MarkdownCodec.decode("", "body"))
        assertNull(MarkdownCodec.decode("folder/note", "body"))
    }

    @Test
    fun decodeHandlesMalformedMetadataAndLegacyFolderFallback() {
        val raw = """
            ---
            title: Plain
            created: not-a-number
            updated: 42
            order: nope
            labels: a, b
            labeled: a=10,b=bad,c=20
            tint: FFC107
            images: attachments/n/img.webp, ../bad.webp
            archived: true
            archivedAt: 99
            pinned: yes
            unknown: ignored
            ---
            Body
        """.trimIndent()

        val decoded = MarkdownCodec.decode("n1", raw)
        assertNotNull(decoded)
        val note = decoded!!
        assertEquals("n1", note.id)
        assertEquals("Plain", note.title)
        assertEquals("Body", note.body)
        assertTrue(note.createdAt > 0)
        assertEquals(42L, note.updatedAt)
        assertEquals(0L, note.order)
        assertEquals(listOf("a", "b"), note.labelIds)
        assertEquals(mapOf("a" to 10L), note.labelDates)
        assertEquals("FFC107", note.tint)
        assertEquals(listOf("attachments/n/img.webp"), note.images)
        assertTrue(note.archived)
        assertEquals(99L, note.archivedAt)
        assertFalse(note.pinned)
        assertEquals(0L, note.deletedAt)
        assertTrue(note.spans.isEmpty())

        val legacy = MarkdownCodec.decode(
            "n2",
            "---\ntitle: Legacy\nfolder: Work\n---\nBody",
        )
        assertNotNull(legacy)
        assertEquals(listOf("Work"), legacy!!.labelIds)

        val broken = MarkdownCodec.decode("n3", "---\ntitle: Broken\nBody")
        assertNotNull(broken)
        assertEquals("", broken!!.title)
        assertEquals("---\ntitle: Broken\nBody", broken.body)
    }
}
