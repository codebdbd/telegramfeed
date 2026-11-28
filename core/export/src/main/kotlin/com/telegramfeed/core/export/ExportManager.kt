package com.telegramfeed.core.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class ExportMessageItem(
    val messageId: Long,
    val sourceTitle: String,
    val timestamp: Long,
    val text: String,
    val mediaUrls: List<String> = emptyList(),
)

sealed class ExportResult {
    data class Success(val uri: Uri) : ExportResult()
    data class Error(val message: String) : ExportResult()
}

@Singleton
class ExportManager @Inject constructor() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun exportToMarkdown(
        context: Context,
        uri: Uri,
        messages: List<ExportMessageItem>,
    ): ExportResult {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { os ->
                OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                    writer.write("# Telegram Feed Export\n\n")
                    writer.write("*Generated: ${dateFormat.format(Date())}*\n\n---\n\n")

                    for (msg in messages) {
                        val dateStr = dateFormat.format(Date(msg.timestamp * 1000L))
                        writer.write("### ${msg.sourceTitle}\n")
                        writer.write("**Date:** $dateStr | **ID:** ${msg.messageId}\n\n")
                        writer.write("${msg.text}\n\n")
                        if (msg.mediaUrls.isNotEmpty()) {
                            writer.write("*Attachments:* ${msg.mediaUrls.size} files\n\n")
                        }
                        writer.write("---\n\n")
                    }
                }
            } ?: return ExportResult.Error("Cannot open stream")
            ExportResult.Success(uri)
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "Export to Markdown failed")
        }
    }

    fun exportToHtml(
        context: Context,
        uri: Uri,
        messages: List<ExportMessageItem>,
    ): ExportResult {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { os ->
                OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                    writer.write("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n")
                    writer.write("<meta charset=\"UTF-8\">\n<title>Telegram Feed Export</title>\n")
                    writer.write("<style>\n")
                    writer.write("body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; max-width: 720px; margin: 40px auto; padding: 0 20px; line-height: 1.6; color: #222; }\n")
                    writer.write(".post { border: 1px solid #e0e0e0; border-radius: 12px; padding: 20px; margin-bottom: 24px; }\n")
                    writer.write(".source { font-weight: bold; font-size: 1.1em; color: #0088cc; }\n")
                    writer.write(".date { font-size: 0.85em; color: #888; margin-bottom: 12px; }\n")
                    writer.write(".content { white-space: pre-wrap; }\n")
                    writer.write("</style>\n</head>\n<body>\n")
                    writer.write("<h1>Telegram Feed Export</h1>\n")
                    writer.write("<p><em>Exported on: ${dateFormat.format(Date())}</em></p>\n")

                    for (msg in messages) {
                        val dateStr = dateFormat.format(Date(msg.timestamp * 1000L))
                        writer.write("<div class=\"post\">\n")
                        writer.write("<div class=\"source\">${escapeHtml(msg.sourceTitle)}</div>\n")
                        writer.write("<div class=\"date\">$dateStr (ID: ${msg.messageId})</div>\n")
                        writer.write("<div class=\"content\">${escapeHtml(msg.text)}</div>\n")
                        writer.write("</div>\n")
                    }

                    writer.write("</body>\n</html>")
                }
            } ?: return ExportResult.Error("Cannot open stream")
            ExportResult.Success(uri)
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "Export to HTML failed")
        }
    }

    fun exportToPdf(
        context: Context,
        uri: Uri,
        messages: List<ExportMessageItem>,
    ): ExportResult {
        return try {
            val pdfDoc = PdfDocument()
            val paint = Paint().apply {
                color = Color.BLACK
                textSize = 12f
            }
            val titlePaint = Paint().apply {
                color = Color.rgb(0, 136, 204)
                textSize = 16f
                isFakeBoldText = true
            }
            val datePaint = Paint().apply {
                color = Color.GRAY
                textSize = 10f
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create() // A4
            var page = pdfDoc.startPage(pageInfo)
            var canvas = page.canvas
            var yPos = 40f

            canvas.drawText("Telegram Feed Export", 40f, yPos, titlePaint)
            yPos += 30f

            for (msg in messages) {
                if (yPos > 750f) {
                    pdfDoc.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
                    page = pdfDoc.startPage(pageInfo)
                    canvas = page.canvas
                    yPos = 40f
                }

                canvas.drawText(msg.sourceTitle, 40f, yPos, titlePaint)
                yPos += 18f
                val dateStr = dateFormat.format(Date(msg.timestamp * 1000L))
                canvas.drawText(dateStr, 40f, yPos, datePaint)
                yPos += 20f

                // Truncate long lines for simple PDF drawing
                val lines = msg.text.lines()
                for (line in lines.take(15)) {
                    val safeLine = if (line.length > 70) line.substring(0, 67) + "..." else line
                    canvas.drawText(safeLine, 40f, yPos, paint)
                    yPos += 16f
                }
                yPos += 20f
            }

            pdfDoc.finishPage(page)

            context.contentResolver.openOutputStream(uri)?.use { os ->
                pdfDoc.writeTo(os)
            } ?: return ExportResult.Error("Cannot open stream")

            pdfDoc.close()
            ExportResult.Success(uri)
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "Export to PDF failed")
        }
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
