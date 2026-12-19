package com.materialapps.notes.model

data class Note(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long,
    val spans: List<NoteSpan> = emptyList(),
    val labelIds: List<String> = emptyList(),
    val labelDates: Map<String, Long> = emptyMap(),
    val tint: String = "",
    val images: List<String> = emptyList(),
    val archived: Boolean = false,
    val archivedAt: Long = 0L,
    val pinned: Boolean = false,
    val order: Long = 0L,
    /** Non-zero only for notes stored in the Bin; cleared when restored. */
    val deletedAt: Long = 0L,
)

data class NoteSpan(
    val type: String,
    val start: Int,
    val end: Int,
) {
    companion object {
        const val BOLD = "bold"
        const val ITALIC = "italic"
        const val STRIKE = "strike"
        const val UNDERLINE = "underline"
        const val H1 = "h1"
        const val H2 = "h2"
        const val H3 = "h3"
        const val H4 = "h4"

        val TYPES = setOf(BOLD, ITALIC, STRIKE, UNDERLINE, H1, H2, H3, H4)
    }
}

data class Folder(
    val id: String,
    val name: String,
)
