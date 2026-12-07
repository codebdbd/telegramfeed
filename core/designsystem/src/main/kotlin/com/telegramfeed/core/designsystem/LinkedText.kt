package com.telegramfeed.core.designsystem

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

data class LinkMatch(
    val start: Int,
    val end: Int,
    val displayText: String,
    val targetUrl: String,
)

object LinkHandler {
    private val LINK_REGEX = Regex(
        """(?i)\b(?:https?://|www\.|t\.me/)[^\s<>"'()]+(?<![.,:;?!'"])|(?<=^|\s)@([a-zA-Z0-9_]{4,32})"""
    )

    fun extractLinks(text: String): List<LinkMatch> {
        return LINK_REGEX.findAll(text).map { match ->
            val value = match.value
            val targetUrl = when {
                value.startsWith("@") -> "https://t.me/${value.removePrefix("@")}"
                value.startsWith("http://", ignoreCase = true) || value.startsWith("https://", ignoreCase = true) -> value
                value.startsWith("t.me/", ignoreCase = true) -> "https://$value"
                value.startsWith("www.", ignoreCase = true) -> "https://$value"
                else -> "https://$value"
            }
            LinkMatch(
                start = match.range.first,
                end = match.range.last + 1,
                displayText = value,
                targetUrl = targetUrl,
            )
        }.toList()
    }

    fun openUrl(context: Context, rawUrl: String) {
        val normalizedUrl = when {
            rawUrl.startsWith("@") -> "https://t.me/${rawUrl.removePrefix("@")}"
            rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true) -> rawUrl
            rawUrl.startsWith("t.me/", ignoreCase = true) -> "https://$rawUrl"
            rawUrl.startsWith("www.", ignoreCase = true) -> "https://$rawUrl"
            else -> "https://$rawUrl"
        }

        val uri = try {
            Uri.parse(normalizedUrl)
        } catch (e: Exception) {
            return
        }

        // Try Custom Tabs protocol first (standard Android extra recognized by Custom Tabs providers e.g. Chrome)
        val customTabIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            val extras = Bundle()
            extras.putBinder("android.support.customtabs.extra.SESSION", null)
            putExtras(extras)
            putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1) // 1 = SHOW_PAGE_TITLE
            putExtra("android.support.customtabs.extra.ENABLE_URLBAR_HIDING", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(customTabIntent)
        } catch (e: ActivityNotFoundException) {
            try {
                val genericIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(genericIntent)
            } catch (e2: Exception) {
                Toast.makeText(context, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            try {
                val genericIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(genericIntent)
            } catch (e2: Exception) {
                Toast.makeText(context, "Ошибка при открытии ссылки", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private val PARAGRAPH_BREAK_REGEX = Regex("""\r?\n(?:[ \t]*\r?\n)+""")

@Composable
fun LinkedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onUrlClick: ((String) -> Unit)? = null,
) {
    val paragraphs = remember(text) { text.split(PARAGRAPH_BREAK_REGEX) }

    if (paragraphs.size > 1 && maxLines == Int.MAX_VALUE) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            paragraphs.forEach { paragraph ->
                LinkedParagraph(
                    text = paragraph,
                    style = style,
                    color = color,
                    linkColor = linkColor,
                    maxLines = maxLines,
                    overflow = overflow,
                    onUrlClick = onUrlClick,
                )
            }
        }
    } else {
        val normalizedText = remember(text) {
            if (paragraphs.size > 1) paragraphs.joinToString("\n") else text
        }
        LinkedParagraph(
            text = normalizedText,
            modifier = modifier,
            style = style,
            color = color,
            linkColor = linkColor,
            maxLines = maxLines,
            overflow = overflow,
            onUrlClick = onUrlClick,
        )
    }
}

@Composable
private fun LinkedParagraph(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onUrlClick: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val linkMatches = remember(text) { LinkHandler.extractLinks(text) }

    if (linkMatches.isEmpty()) {
        Text(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
        )
        return
    }

    val annotatedString = remember(text, linkColor) {
        buildAnnotatedString {
            var lastIndex = 0
            for (link in linkMatches) {
                if (link.start > lastIndex) {
                    append(text.substring(lastIndex, link.start))
                }

                pushStringAnnotation(tag = "URL", annotation = link.targetUrl)
                withStyle(
                    style = SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.Medium,
                    )
                ) {
                    append(link.displayText)
                }
                pop()

                lastIndex = link.end
            }
            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }
        }
    }

    ClickableText(
        text = annotatedString,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = overflow,
        onClick = { offset ->
            val annotation = annotatedString
                .getStringAnnotations(tag = "URL", start = offset, end = offset)
                .firstOrNull()

            if (annotation != null) {
                if (onUrlClick != null) {
                    onUrlClick(annotation.item)
                } else {
                    LinkHandler.openUrl(context, annotation.item)
                }
            }
        }
    )
}
