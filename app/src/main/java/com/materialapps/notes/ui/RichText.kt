@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.materialapps.notes.ui

import androidx.compose.foundation.text.input.ExpandPolicy
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.runtime.State
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.materialapps.notes.NotesBoldFontFamily
import com.materialapps.notes.model.NoteSpan

internal val BoldStyle = SpanStyle(
    fontWeight = FontWeight.Bold,
    fontFamily = NotesBoldFontFamily,
)
internal val ItalicStyle = SpanStyle(fontStyle = FontStyle.Italic)
internal val StrikeStyle = SpanStyle(textDecoration = TextDecoration.LineThrough)
internal val UnderlineStyle = SpanStyle(textDecoration = TextDecoration.Underline)
internal val H1Style = SpanStyle(
    fontSize = 28.sp,
    fontWeight = FontWeight.Bold,
    fontFamily = NotesBoldFontFamily,
)
internal val H2Style = SpanStyle(
    fontSize = 24.sp,
    fontWeight = FontWeight.Bold,
    fontFamily = NotesBoldFontFamily,
)
internal val H3Style = SpanStyle(
    fontSize = 20.sp,
    fontWeight = FontWeight.Bold,
    fontFamily = NotesBoldFontFamily,
)
internal val H4Style = SpanStyle(
    fontSize = 18.sp,
    fontWeight = FontWeight.Bold,
    fontFamily = NotesBoldFontFamily,
)

enum class InlineKind { BOLD, ITALIC, UNDERLINE, STRIKE }

data class InlineOverrides(
    val bold: Boolean? = null,
    val italic: Boolean? = null,
    val underline: Boolean? = null,
    val strike: Boolean? = null,
) {
    fun value(kind: InlineKind): Boolean? = when (kind) {
        InlineKind.BOLD -> bold
        InlineKind.ITALIC -> italic
        InlineKind.UNDERLINE -> underline
        InlineKind.STRIKE -> strike
    }

    fun with(kind: InlineKind, value: Boolean): InlineOverrides = when (kind) {
        InlineKind.BOLD -> copy(bold = value)
        InlineKind.ITALIC -> copy(italic = value)
        InlineKind.UNDERLINE -> copy(underline = value)
        InlineKind.STRIKE -> copy(strike = value)
    }

    val isEmpty: Boolean
        get() = bold == null && italic == null && underline == null && strike == null
}

fun styleFor(kind: InlineKind): SpanStyle = when (kind) {
    InlineKind.BOLD -> BoldStyle
    InlineKind.ITALIC -> ItalicStyle
    InlineKind.UNDERLINE -> UnderlineStyle
    InlineKind.STRIKE -> StrikeStyle
}

private const val BULLET = "• "
private const val CHECK_OPEN = "☐  "
private const val CHECK_DONE = "☑  "
private const val CHECK_OPEN_LEGACY = "☐ "
private const val CHECK_DONE_LEGACY = "☑ "
private const val QUOTE = "❝ "
private val NUMBER_PREFIX = Regex("^(\\d+)\\.\\s+")

private fun styleForType(type: String): SpanStyle? = when (type) {
    NoteSpan.BOLD -> BoldStyle
    NoteSpan.ITALIC -> ItalicStyle
    NoteSpan.STRIKE -> StrikeStyle
    NoteSpan.UNDERLINE -> UnderlineStyle
    NoteSpan.H1 -> H1Style
    NoteSpan.H2 -> H2Style
    NoteSpan.H3 -> H3Style
    NoteSpan.H4 -> H4Style
    else -> null
}

private fun headingStyle(level: Int): SpanStyle? = when (level) {
    1 -> H1Style
    2 -> H2Style
    3 -> H3Style
    4 -> H4Style
    else -> null
}

private fun isHeadingStyle(style: SpanStyle): Boolean =
    style.fontSize == H1Style.fontSize ||
        style.fontSize == H2Style.fontSize ||
        style.fontSize == H3Style.fontSize ||
        style.fontSize == H4Style.fontSize

private fun spanType(style: SpanStyle): String? = when {
    style.fontSize == H1Style.fontSize -> NoteSpan.H1
    style.fontSize == H2Style.fontSize -> NoteSpan.H2
    style.fontSize == H3Style.fontSize -> NoteSpan.H3
    style.fontSize == H4Style.fontSize -> NoteSpan.H4
    style.fontWeight == FontWeight.Bold -> NoteSpan.BOLD
    style.fontStyle == FontStyle.Italic -> NoteSpan.ITALIC
    style.textDecoration == TextDecoration.LineThrough -> NoteSpan.STRIKE
    style.textDecoration == TextDecoration.Underline -> NoteSpan.UNDERLINE
    else -> null
}

private fun spanMatches(style: SpanStyle, target: SpanStyle): Boolean = when (target) {
    BoldStyle -> style.fontWeight == FontWeight.Bold && !isHeadingStyle(style)
    ItalicStyle -> style.fontStyle == FontStyle.Italic
    StrikeStyle -> style.textDecoration == TextDecoration.LineThrough
    UnderlineStyle -> style.textDecoration == TextDecoration.Underline
    H1Style -> style.fontSize == H1Style.fontSize
    H2Style -> style.fontSize == H2Style.fontSize
    H3Style -> style.fontSize == H3Style.fontSize
    H4Style -> style.fontSize == H4Style.fontSize
    else -> style == target
}

fun createRichTextState(text: String, spans: List<NoteSpan>): TextFieldState =
    TextFieldState(text).also { state ->
        if (spans.isNotEmpty()) {
            state.edit {
                val length = text.length
                spans.forEach { span ->
                    val style = styleForType(span.type) ?: return@forEach
                    val start = span.start.coerceIn(0, length)
                    val end = span.end.coerceIn(0, length)
                    if (start >= end) return@forEach
                    addStyle(
                        spanStyle = style,
                        range = TextRange(start, end),
                        expandPolicy = ExpandPolicy.AtEnd,
                    )
                }
            }
        }
    }

val RichTextStateSaver = listSaver<TextFieldState, Any>(
    save = { state ->
        if (state.text.length > 100_000) {
            emptyList()
        } else {
            buildList {
                add(state.text.toString())
                add(state.selection.start)
                add(state.selection.end)
                serializeSpans(state).forEach { span ->
                    add("${span.type}:${span.start}:${span.end}")
                }
            }
        }
    },
    restore = { saved ->
        if (saved.isEmpty()) return@listSaver null
        val text = saved.getOrNull(0) as? String ?: return@listSaver null
        val start = saved.getOrNull(1) as? Int ?: 0
        val end = saved.getOrNull(2) as? Int ?: 0
        val spans = saved.drop(3).mapNotNull { entry ->
            val parts = (entry as? String)?.split(':') ?: return@mapNotNull null
            if (parts.size != 3) return@mapNotNull null
            val spanStart = parts[1].toIntOrNull() ?: return@mapNotNull null
            val spanEnd = parts[2].toIntOrNull() ?: return@mapNotNull null
            if (parts[0] !in NoteSpan.TYPES || spanStart >= spanEnd) {
                null
            } else {
                NoteSpan(parts[0], spanStart, spanEnd)
            }
        }
        createRichTextState(text, spans).also { state ->
            state.edit {
                if (this.length > 0) {
                    when {
                        start <= 0 -> placeCursorBeforeCharAt(0)
                        start >= this.length -> placeCursorAtEnd()
                        else -> placeCursorAfterCharAt(start - 1)
                    }
                }
            }
        }
    },
)

fun serializeSpans(state: TextFieldState): List<NoteSpan> {
    val spans = state.textStyles.getSpanStyles(TextRange(0, state.text.length))
        .mapNotNull { range ->
            spanType(range.item)?.let { NoteSpan(it, range.start, range.end) }
        }
        .distinct()
        .sortedWith(compareBy({ it.start }, { it.end }, { it.type }))
    val merged = ArrayList<NoteSpan>(spans.size)
    spans.forEach { span ->
        val last = merged.lastOrNull()
        if (last != null && last.type == span.type && last.end == span.start) {
            merged[merged.lastIndex] = NoteSpan(last.type, last.start, span.end)
        } else {
            merged.add(span)
        }
    }
    return merged
}

private fun hasFullCoverage(state: TextFieldState, range: TextRange, target: SpanStyle): Boolean {
    if (range.collapsed) return false
    val styles = state.textStyles.getSpanStyles(range)
        .filter { spanMatches(it.item, target) }
        .sortedBy { it.start }
    var covered = 0
    var reach = range.min
    styles.forEach { style ->
        val start = maxOf(style.start, range.min)
        val end = minOf(style.end, range.max)
        if (end > start) {
            covered += (end - maxOf(start, reach)).coerceAtLeast(0)
            reach = maxOf(reach, end)
        }
    }
    return covered >= range.length
}

private fun queryRange(state: TextFieldState): TextRange {
    val selection = state.selection
    if (!selection.collapsed) return selection
    val cursor = selection.start.coerceIn(0, state.text.length)
    return if (cursor > 0) TextRange(cursor - 1, cursor) else TextRange(0, 0)
}

fun isInlineStyleActive(state: TextFieldState, style: SpanStyle): Boolean =
    hasFullCoverage(state, queryRange(state), style)

private fun TextFieldBuffer.removeStyles(range: TextRange, predicate: (SpanStyle) -> Boolean) {
    getSpanStyles(range)
        .filter { predicate(it.spanStyle) }
        .forEach { tracked ->
            val current = tracked.textRange
            when {
                current.start >= range.min && current.end <= range.max ->
                    removeStyle(tracked)

                current.start < range.min && current.end > range.max -> {
                    val oldEnd = current.end
                    tracked.textRange = TextRange(current.start, range.min)
                    addStyle(tracked.spanStyle, TextRange(range.max, oldEnd), ExpandPolicy.AtEnd)
                }

                current.start < range.min ->
                    tracked.textRange = TextRange(current.start, range.min)

                else ->
                    tracked.textRange = TextRange(range.max, current.end)
            }
        }
}

private fun TextFieldBuffer.addMergedStyle(
    range: TextRange,
    style: SpanStyle,
    expandPolicy: ExpandPolicy = ExpandPolicy.AtEnd,
) {
    val query = TextRange(
        (range.min - 1).coerceAtLeast(0),
        (range.max + 1).coerceAtMost(length),
    )
    val matches = getSpanStyles(query).filter { spanMatches(it.spanStyle, style) }
    var start = range.min
    var end = range.max
    matches.forEach {
        start = minOf(start, it.textRange.start)
        end = maxOf(end, it.textRange.end)
        removeStyle(it)
    }
    if (start < end) {
        addStyle(style, TextRange(start, end), expandPolicy)
    }
}

fun toggleInlineStyle(state: TextFieldState, style: SpanStyle) {
    val range = if (state.selection.collapsed) {
        wordRange(state.text, state.selection.start)
    } else {
        state.selection
    }
    if (range.collapsed) return
    val active = hasFullCoverage(state, range, style)
    state.edit {
        if (active) {
            removeStyles(range) { spanMatches(it, style) }
        } else {
            addMergedStyle(range, style)
        }
    }
}

fun toggleHeading(state: TextFieldState, level: Int) {
    val text = state.text
    val lines = selectedLineBounds(text, state.selection)
    if (lines.isEmpty()) return
    val nonEmpty = lines.filter { it.first < it.second }
    if (nonEmpty.isEmpty()) return
    val target = headingStyle(level)
    val active = if (target == null) {
        nonEmpty.none { lineHasHeading(state, it) }
    } else {
        nonEmpty.all { hasFullCoverage(state, TextRange(it.first, it.second), target) }
    }
    val range = TextRange(lines.first().first, lines.last().second)
    state.edit {
        removeStyles(range) { isHeadingStyle(it) }
        if (!active && target != null) {
            nonEmpty.forEach { (start, end) ->
                addStyle(target, TextRange(start, end), ExpandPolicy.AtEnd)
            }
        }
    }
}

fun isHeadingActive(state: TextFieldState, level: Int): Boolean {
    val lines = selectedLineBounds(state.text, state.selection)
    val nonEmpty = lines.filter { it.first < it.second }
    val style = headingStyle(level)
    return if (style == null) {
        nonEmpty.none { lineHasHeading(state, it) }
    } else {
        nonEmpty.isNotEmpty() &&
            nonEmpty.all { hasFullCoverage(state, TextRange(it.first, it.second), style) }
    }
}

private fun lineHasHeading(state: TextFieldState, line: Pair<Int, Int>): Boolean {
    val range = TextRange(line.first, line.second)
    if (range.collapsed) return false
    return (1..4).any { hasFullCoverage(state, range, headingStyle(it)!!) }
}

fun currentLineBounds(state: TextFieldState): TextRange =
    lineRange(state.text, state.selection.min)

fun setHeadingOnCurrentLine(state: TextFieldState, level: Int) {
    val line = currentLineBounds(state)
    if (line.collapsed) return
    val target = headingStyle(level)
    state.edit {
        removeStyles(line) { isHeadingStyle(it) }
        if (level > 0 && target != null) {
            addStyle(target, line, ExpandPolicy.AtEnd)
        }
    }
}

fun clearHeadingAtCursor(state: TextFieldState) {
    val cursor = state.selection.start.coerceIn(0, state.text.length)
    val range = TextRange(
        (cursor - 1).coerceAtLeast(0),
        (cursor + 1).coerceAtMost(state.text.length),
    )
    if (range.collapsed) return
    state.edit {
        removeStyles(range) { isHeadingStyle(it) }
    }
}

enum class PrefixKind { BULLET, NUMBER, CHECK, QUOTE }

fun togglePrefix(state: TextFieldState, kind: PrefixKind) {
    val text = state.text
    val lines = selectedLineBounds(text, state.selection)
    if (lines.isEmpty()) return
    val allActive = lines.all { (start, end) ->
        isPrefixFor(kind, splitLinePrefix(text.substring(start, end)).first)
    }
    val replacements = ArrayList<String>(lines.size)
    if (allActive) {
        lines.forEach { (start, end) ->
            replacements.add(splitLinePrefix(text.substring(start, end)).second)
        }
    } else {
        var number = if (kind == PrefixKind.NUMBER) {
            nextNumber(text, lines.first().first)
        } else {
            1
        }
        lines.forEach { (start, end) ->
            val line = text.substring(start, end)
            val (oldPrefix, content) = splitLinePrefix(line)
            val replacement = when (kind) {
                PrefixKind.BULLET -> BULLET + content
                PrefixKind.QUOTE -> QUOTE + content
                PrefixKind.CHECK -> if (isCheckPrefix(oldPrefix)) {
                    oldPrefix + content
                } else {
                    CHECK_OPEN + content
                }

                PrefixKind.NUMBER -> {
                    val prefix = "$number. "
                    number++
                    prefix + content
                }
            }
            replacements.add(replacement)
        }
    }
    val lastLineEnd = lines.last().second
    var delta = 0
    lines.forEachIndexed { index, (start, end) ->
        delta += replacements[index].length - (end - start)
    }
    state.edit {
        for (index in lines.indices.reversed()) {
            val (start, end) = lines[index]
            replace(start, end, replacements[index])
        }
        placeCursor(this, lastLineEnd + delta)
    }
}

fun isPrefixActive(state: TextFieldState, kind: PrefixKind): Boolean {
    val text = state.text
    val lines = selectedLineBounds(text, state.selection)
    if (lines.isEmpty()) return false
    return lines.all { (start, end) ->
        isPrefixFor(kind, splitLinePrefix(text.substring(start, end)).first)
    }
}

private fun isPrefixFor(kind: PrefixKind, prefix: String): Boolean = when (kind) {
    PrefixKind.BULLET -> prefix == BULLET
    PrefixKind.QUOTE -> prefix == QUOTE
    PrefixKind.CHECK -> isCheckPrefix(prefix)
    PrefixKind.NUMBER -> numberOf(prefix) != null
}

private fun isCheckPrefix(prefix: String): Boolean =
    prefix == CHECK_OPEN ||
        prefix == CHECK_DONE ||
        prefix == CHECK_OPEN_LEGACY ||
        prefix == CHECK_DONE_LEGACY

fun toggleCheckAt(state: TextFieldState, lineStart: Int, lineEnd: Int) {
    val text = state.text
    if (lineStart < 0 || lineEnd > text.length || lineStart >= lineEnd) return
    if (lineStart + 1 >= text.length || text[lineStart + 1] != ' ') return
    val replacement = when (text[lineStart]) {
        '☐' -> "☑"
        '☑' -> "☐"
        else -> return
    }
    state.edit {
        replace(lineStart, lineStart + 1, replacement)
    }
}

fun checkboxPrefixAt(state: TextFieldState, offset: Int): Pair<Int, Int>? {
    val (start, end) = fullLineBounds(state.text, offset)
    val text = state.text
    return if (start + 1 < end &&
        (text[start] == '☐' || text[start] == '☑') &&
        text[start + 1] == ' '
    ) {
        start to end
    } else {
        null
    }
}

fun normalizeCheckboxPrefixes(state: TextFieldState) {
    repeat(20) {
        val text = state.text
        var lineStart = 0
        var target = -1
        while (lineStart < text.length) {
            val newline = text.indexOf('\n', lineStart)
            val lineEnd = if (newline < 0) text.length else newline
            if (lineStart < lineEnd) {
                val first = text[lineStart]
                val malformed = (first == '☐' || first == '☑') &&
                    (lineStart + 1 >= lineEnd || text[lineStart + 1] != ' ')
                if (malformed) {
                    target = lineStart
                    break
                }
            }
            if (newline < 0) break
            lineStart = newline + 1
        }
        if (target < 0) return

        val selection = state.selection
        state.edit {
            replace(target, target + 1, "")
            val cursor = if (selection.start > target) {
                selection.start - 1
            } else {
                selection.start
            }
            placeCursor(this, cursor.coerceIn(0, length))
        }
    }
}

fun placeCursorAt(state: TextFieldState, offset: Int) {
    state.edit {
        placeCursor(this, offset.coerceIn(0, length))
    }
}

private data class OutputLine(
    val start: Int,
    val end: Int,
    val hasNewline: Boolean,
    val prefix: String,
    val indent: TextUnit?,
)

fun checkboxOutputTransformation(
    highlight: TextRange? = null,
    highlightColor: Color = Color.Unspecified,
): OutputTransformation = OutputTransformation {
    val buffer = asCharSequence()
    val lines = ArrayList<OutputLine>()
    var lineStart = 0
    while (lineStart <= length) {
        val newline = buffer.indexOf('\n', lineStart)
        val lineEnd = if (newline < 0) length else newline
        val line = buffer.subSequence(lineStart, lineEnd).toString()
        val prefix = splitLinePrefix(line).first
        lines.add(
            OutputLine(
                start = lineStart,
                end = lineEnd,
                hasNewline = newline >= 0,
                prefix = prefix,
                indent = if (prefix.isEmpty()) null else blockIndent(prefix),
            ),
        )
        if (newline < 0) break
        lineStart = newline + 1
    }

    val styleCache = mutableMapOf<TextUnit, ParagraphStyle>()
    val styles = lines.map { line ->
        line.indent?.let { indent ->
            styleCache.getOrPut(indent) {
                ParagraphStyle(
                    textIndent = TextIndent(firstLine = indent, restLine = indent),
                )
            }
        }
    }

    // Plain ParagraphStyle in this text field splits paragraphs at style boundaries
    // and adds an extra empty line at a trailing newline. Replacing only boundary
    // newlines with U+FEFF keeps the style break without the extra line; the 1:1
    // replacement leaves every offset unchanged.
    for (index in 0 until lines.lastIndex) {
        // Keep the real newline before an empty line. Replacing it with U+FEFF would
        // make the caret merge back into the list item when the item is exited.
        if (lines[index + 1].start == lines[index + 1].end) continue
        if (styles[index] != styles[index + 1]) {
            val newline = lines[index].end
            replace(newline, newline + 1, "\uFEFF")
        }
    }

    lines.forEachIndexed { index, line ->
        // Keep the separator inside the styled paragraph so the style range itself
        // supplies the break instead of starting a default-style paragraph here.
        val style = styles[index]
        if (style != null) {
            // Exclude the separator before an empty line: the real newline must stay
            // visible, and a styled trailing newline would add a duplicate blank line.
            val nextIsEmpty = index + 1 < lines.size &&
                lines[index + 1].start == lines[index + 1].end
            val styleEnd = if (line.hasNewline && !nextIsEmpty) line.end + 1 else line.end
            addStyle(style, line.start, styleEnd)
        }

        if (line.prefix.isNotEmpty()) {
            val prefixEnd = line.start + line.prefix.length
            // The marker characters stay in the buffer for Markdown round-trips, but
            // render at zero size. The paragraph text indent carries the alignment for
            // both first and wrapped lines; the prefix only hides the marker glyphs.
            addStyle(
                SpanStyle(fontSize = 0.sp, color = Color.Transparent),
                line.start,
                prefixEnd,
            )
        }
    }

    // Compose does not lay out a completely empty trailing paragraph after a
    // ParagraphStyle boundary, so the caret stays on the previous line and Backspace
    // deletes a character there. Give that final empty line a zero-width character;
    // the real newline remains, so Backspace still collapses the line normally.
    if (lines.size > 1) {
        val last = lines.last()
        if (last.start == last.end && styles[lines.lastIndex - 1] != null) {
            append("\u200B")
        }
    }

    if (highlight != null && !highlight.collapsed && highlightColor != Color.Unspecified) {
        val start = highlight.min.coerceIn(0, length)
        val end = highlight.max.coerceIn(0, length)
        if (start < end) {
            addStyle(SpanStyle(background = highlightColor), start, end)
        }
    }
}

private fun hasUnderlineOrStrike(style: SpanStyle): Boolean =
    style.textDecoration?.contains(TextDecoration.Underline) == true ||
        style.textDecoration?.contains(TextDecoration.LineThrough) == true

private fun TextFieldBuffer.hasDecorationBefore(offset: Int, decoration: TextDecoration): Boolean {
    if (offset <= 0 || offset > length) return false
    return getSpanStyles(TextRange(offset - 1, offset))
        .any { it.spanStyle.textDecoration?.contains(decoration) == true }
}

private fun TextFieldBuffer.applyInlineOverrides(range: TextRange, overrides: InlineOverrides) {
    overrides.bold?.let { bold ->
        removeStyles(range) { spanMatches(it, BoldStyle) }
        // AtEnd keeps the typing style consistent: after the override is cleared the
        // preceding character still styles the next character, as it did before.
        if (bold) addMergedStyle(range, BoldStyle)
    }
    overrides.italic?.let { italic ->
        removeStyles(range) { spanMatches(it, ItalicStyle) }
        if (italic) addMergedStyle(range, ItalicStyle)
    }
    if (overrides.underline != null || overrides.strike != null) {
        val anchor = range.min
        val effectiveUnderline = hasDecorationBefore(anchor, TextDecoration.Underline)
        val effectiveStrike = hasDecorationBefore(anchor, TextDecoration.LineThrough)
        val underline = overrides.underline ?: effectiveUnderline
        val strike = overrides.strike ?: effectiveStrike
        removeStyles(range) { hasUnderlineOrStrike(it) }
        // Keep the two decorations as separate spans: NoteSpan has no combined
        // underline+strike type, so a combined TextDecoration would not survive save.
        if (underline) addMergedStyle(range, UnderlineStyle)
        if (strike) addMergedStyle(range, StrikeStyle)
    }
}

private fun blockIndent(prefix: String) = when {
    prefix == CHECK_OPEN ||
        prefix == CHECK_DONE ||
        prefix == CHECK_OPEN_LEGACY ||
        prefix == CHECK_DONE_LEGACY -> 34.sp

    else -> numberOf(prefix)
        ?.let { (24 + 8 * (it.toString().length - 1)).sp }
        ?: 24.sp
}

/** Keeps the caret out of the hidden marker characters. */
fun clampPrefixSelection(state: TextFieldState) {
    val text = state.text
    if (text.isEmpty()) return

    fun clamp(position: Int): Int {
        val pos = position.coerceIn(0, text.length)
        val line = lineRange(text, pos)
        val lineText = text.subSequence(line.min, line.max).toString()
        val prefix = splitLinePrefix(lineText).first
        if (prefix.isEmpty()) return pos
        val contentStart = line.min + prefix.length
        return if (pos < contentStart) contentStart else pos
    }

    val selection = state.selection
    val start = clamp(selection.start)
    val end = clamp(selection.max)
    if (start != selection.start || end != selection.max) {
        state.edit { this.selection = TextRange(start, end) }
    }
}

/**
 * Backspace inside a list marker removes the whole block formatting for the line
 * instead of deleting one hidden character. The text is left untouched.
 */
private fun TextFieldBuffer.removePrefixOnDelete(): Boolean {
    if (changes.changeCount != 1) return false
    val inserted = changes.getRange(0)
    val original = changes.getOriginalRange(0)
    if (inserted.length != 0 || original.length != 1) return false
    val source = originalText
    val deletedAt = original.start
    if (deletedAt < 0 || deletedAt >= source.length) return false
    val lineStart = source.lastIndexOf('\n', (deletedAt - 1).coerceAtLeast(0))
        .let { if (it < 0) 0 else it + 1 }
    val lineEnd = source.indexOf('\n', lineStart).let {
        if (it < 0) source.length else it
    }
    val prefix = splitLinePrefix(source.subSequence(lineStart, lineEnd).toString()).first
    if (prefix.isEmpty()) return false
    val contentStart = lineStart + prefix.length
    if (deletedAt < lineStart || deletedAt >= contentStart) return false
    val remaining = prefix.length - 1
    if (remaining > 0) replace(lineStart, lineStart + remaining, "")
    placeCursor(this, lineStart)
    return true
}

fun noteInputTransformation(overrides: State<InlineOverrides>): InputTransformation = InputTransformation {
    if (removePrefixOnDelete()) return@InputTransformation
    val current = overrides.value
    if (!current.isEmpty) {
        for (index in 0 until changes.changeCount) {
            val inserted = changes.getRange(index)
            if (inserted.length == 0) continue
            applyInlineOverrides(inserted, current)
        }
    }

    val buffer = asCharSequence()
    // The new line starts as Body: strip heading styles that expanded through the newline.
    for (index in 0 until changes.changeCount) {
        val inserted = changes.getRange(index)
        if (inserted.length != 1) continue
        if (inserted.start >= length || buffer[inserted.start] != '\n') continue
        removeStyles(TextRange(inserted.start, length)) { isHeadingStyle(it) }
    }

    if (changes.changeCount != 1) return@InputTransformation
    val inserted = changes.getRange(0)
    val original = changes.getOriginalRange(0)
    if (!original.collapsed || inserted.length != 1) return@InputTransformation
    if (inserted.start >= length || buffer[inserted.start] != '\n') return@InputTransformation

    val cursor = inserted.start
    val lineStart = buffer.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0))
        .let { if (it < 0) 0 else it + 1 }
    if (lineStart >= cursor) return@InputTransformation
    val previousLine = buffer.subSequence(lineStart, cursor).toString()
    val (prefix, content) = splitLinePrefix(previousLine)
    if (prefix.isEmpty()) return@InputTransformation

    if (content.isBlank()) {
        // Second Enter on an empty list item: keep the line, drop its formatting.
        revertAllChanges()
        val currentCursor = selection.start.coerceIn(0, length)
        val text = asCharSequence()
        val currentStart = text.lastIndexOf(
            '\n',
            (currentCursor - 1).coerceAtLeast(0),
        ).let { if (it < 0) 0 else it + 1 }
        val currentPrefix = splitLinePrefix(
            text.subSequence(currentStart, currentCursor).toString(),
        ).first
        val currentLineEnd = text.indexOf('\n', currentStart).let {
            if (it < 0) text.length else it
        }
        val currentContent = splitLinePrefix(
            text.subSequence(currentStart, currentLineEnd).toString(),
        ).second
        val insertBlankLine = selection.collapsed &&
            currentPrefix.isNotEmpty() &&
            currentCursor in (currentStart + currentPrefix.length)..currentLineEnd &&
            currentContent.isBlank()
        if (insertBlankLine) {
            replace(currentStart, currentCursor, "\n")
            placeCursor(this, currentStart + 1)
        } else {
            if (currentPrefix.isNotEmpty()) {
                replace(currentStart, currentCursor, "")
            }
            placeCursor(this, currentStart)
        }
        return@InputTransformation
    }

    val next = when {
        prefix == BULLET -> BULLET
        prefix == CHECK_OPEN ||
            prefix == CHECK_DONE ||
            prefix == CHECK_OPEN_LEGACY ||
            prefix == CHECK_DONE_LEGACY -> CHECK_OPEN

        prefix == QUOTE -> QUOTE
        numberOf(prefix) != null -> "${(numberOf(prefix) ?: 0) + 1}. "
        else -> return@InputTransformation
    }
    val at = cursor + 1
    insert(at, next)
    placeCursor(this, at + next.length)
}

private fun wordRange(text: CharSequence, cursor: Int): TextRange {
    if (text.isEmpty()) return TextRange(0, 0)
    val position = cursor.coerceIn(0, text.length)
    var start = position
    var end = position
    while (start > 0 && !text[start - 1].isWhitespace()) start--
    while (end < text.length && !text[end].isWhitespace()) end++
    return TextRange(start, end)
}

private fun lineRange(text: CharSequence, cursor: Int): TextRange {
    val position = cursor.coerceIn(0, text.length)
    val start = if (position <= 0) {
        0
    } else {
        text.lastIndexOf('\n', position - 1).let { if (it < 0) 0 else it + 1 }
    }
    val end = text.indexOf('\n', position).let { if (it < 0) text.length else it }
    return TextRange(start, end)
}

private fun fullLineBounds(text: CharSequence, cursor: Int): Pair<Int, Int> {
    val range = lineRange(text, cursor)
    return range.min to range.max
}

private fun selectedLineBounds(text: CharSequence, selection: TextRange): List<Pair<Int, Int>> {
    val first = lineRange(text, selection.min)
    val last = if (selection.collapsed) {
        first
    } else {
        lineRange(text, selection.max - 1)
    }
    if (first.min == last.min) return listOf(first.min to first.max)
    val bounds = mutableListOf<Pair<Int, Int>>()
    var lineStart = first.min
    while (lineStart <= last.min) {
        val newline = text.indexOf('\n', lineStart)
        val lineEnd = when {
            newline < 0 -> text.length
            newline > last.max -> last.max
            else -> newline
        }
        bounds.add(lineStart to lineEnd)
        if (lineEnd >= last.max) break
        lineStart = lineEnd + 1
    }
    return bounds.distinct()
}

internal fun splitLinePrefix(line: String): Pair<String, String> {
    for (prefix in listOf(
        BULLET,
        CHECK_OPEN,
        CHECK_DONE,
        CHECK_OPEN_LEGACY,
        CHECK_DONE_LEGACY,
        QUOTE,
    )) {
        if (line.startsWith(prefix)) return prefix to line.substring(prefix.length)
    }
    NUMBER_PREFIX.find(line)?.let { return it.value to line.substring(it.value.length) }
    return "" to line
}

internal fun numberOf(prefix: String): Int? =
    NUMBER_PREFIX.find(prefix)?.groupValues?.getOrNull(1)?.toIntOrNull()

private fun nextNumber(text: CharSequence, lineStart: Int): Int {
    if (lineStart <= 0) return 1
    val previousEnd = lineStart - 1
    if (previousEnd <= 0) return 1
    val previousStart = text.lastIndexOf('\n', previousEnd - 1)
        .let { if (it < 0) 0 else it + 1 }
    val previous = text.substring(previousStart, previousEnd)
    return (numberOf(splitLinePrefix(previous).first) ?: 0) + 1
}

private fun placeCursor(buffer: TextFieldBuffer, index: Int) {
    if (buffer.length == 0) return
    val position = index.coerceIn(0, buffer.length)
    when {
        position <= 0 -> buffer.placeCursorBeforeCharAt(0)
        position >= buffer.length -> buffer.placeCursorAtEnd()
        else -> buffer.placeCursorAfterCharAt(position - 1)
    }
}

fun previewFor(body: String): String {
    // A card gets two lines of preview. Gather a few source lines and strip list/check/quote
    // markers so a checklist or short list reads as content instead of one isolated line.
    val lines = body.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { splitLinePrefix(it).second.trim() }
        .filter { it.isNotEmpty() }
        .take(3)
        .toList()
    return lines.joinToString(" · ").take(240)
}

fun countWords(text: CharSequence): Int {
    var count = 0
    var inWord = false
    text.forEach { char ->
        if (char.isLetterOrDigit()) {
            if (!inWord) {
                count++
                inWord = true
            }
        } else {
            inWord = false
        }
    }
    return count
}
