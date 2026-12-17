package com.liquidtext.editor.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

object SearchHelper {

    fun findAllMatches(
        text: String,
        query: String,
        caseSensitive: Boolean
    ): List<IntRange> {
        if (query.isEmpty() || text.isEmpty()) return emptyList()
        val matches = mutableListOf<IntRange>()
        var startIndex = 0
        while (startIndex <= text.length - query.length) {
            val found = text.indexOf(query, startIndex = startIndex, ignoreCase = !caseSensitive)
            if (found < 0) break
            matches.add(found until (found + query.length))
            startIndex = found + query.length.coerceAtLeast(1)
        }
        return matches
    }
}

class SearchHighlightTransformation(
    private val matches: List<IntRange>,
    private val activeIndex: Int,
    private val matchBackground: Color,
    private val activeBackground: Color,
    private val activeTextColor: Color
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        if (matches.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val length = text.length
        val highlighted = buildAnnotatedString {
            append(text.text)
            matches.forEachIndexed { idx, range ->
                val start = range.first.coerceIn(0, length)
                val end = (range.last + 1).coerceIn(start, length)
                if (start < end) {
                    if (idx == activeIndex) {
                        addStyle(
                            style = SpanStyle(
                                background = activeBackground,
                                color = activeTextColor
                            ),
                            start = start,
                            end = end
                        )
                    } else {
                        addStyle(
                            style = SpanStyle(background = matchBackground),
                            start = start,
                            end = end
                        )
                    }
                }
            }
        }

        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
