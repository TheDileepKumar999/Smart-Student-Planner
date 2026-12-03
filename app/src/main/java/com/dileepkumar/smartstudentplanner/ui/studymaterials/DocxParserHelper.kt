package com.dileepkumar.smartstudentplanner.ui.studymaterials

import android.text.TextUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

sealed class DocxParseResult {
    data class Success(
        val htmlContent: String,
        val wordCount: Int,
        val paragraphCount: Int
    ) : DocxParseResult()

    data class Error(val message: String) : DocxParseResult()
}

object DocxParserHelper {

    suspend fun parseDocxToHtml(file: File, isDarkMode: Boolean = false): DocxParseResult =
        withContext(Dispatchers.IO) {
            if (!file.exists() || file.length() == 0L) {
                return@withContext DocxParseResult.Error("The document file is missing or empty.")
            }

            var zip: ZipFile? = null
            try {
                zip = ZipFile(file)
                val docEntry = zip.getEntry("word/document.xml")
                    ?: return@withContext DocxParseResult.Error("Not a valid DOCX file (missing word/document.xml).")

                zip.getInputStream(docEntry).use { stream ->
                    parseDocumentXml(stream, isDarkMode)
                }
            } catch (e: Exception) {
                DocxParseResult.Error("Unable to read DOCX format: ${e.message ?: "corrupted archive"}")
            } finally {
                try {
                    zip?.close()
                } catch (_: Exception) {}
            }
        }

    private fun parseDocumentXml(inputStream: InputStream, isDarkMode: Boolean): DocxParseResult {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(inputStream, "UTF-8")

        val bodyHtml = StringBuilder()
        var paragraphCount = 0
        var totalWordCount = 0

        var inParagraph = false
        var inRun = false
        var currentHeadingLevel = 0
        var isBold = false
        var isItalic = false
        var isUnderline = false
        var isStrike = false
        var isListItem = false

        val currentParagraphHtml = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tagName = parser.name ?: ""

            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (tagName) {
                        "tbl" -> {
                            bodyHtml.append("<table class=\"docx-table\">\n")
                        }
                        "tr" -> {
                            bodyHtml.append("<tr>\n")
                        }
                        "tc" -> {
                            bodyHtml.append("<td>\n")
                        }
                        "p" -> {
                            inParagraph = true
                            currentHeadingLevel = 0
                            isListItem = false
                            currentParagraphHtml.clear()
                        }
                        "pStyle" -> {
                            val styleVal = parser.getAttributeValue(null, "val") ?: ""
                            if (styleVal.startsWith("Heading1", ignoreCase = true)) {
                                currentHeadingLevel = 1
                            } else if (styleVal.startsWith("Heading2", ignoreCase = true)) {
                                currentHeadingLevel = 2
                            } else if (styleVal.startsWith("Heading3", ignoreCase = true)) {
                                currentHeadingLevel = 3
                            }
                        }
                        "numPr" -> {
                            isListItem = true
                        }
                        "r" -> {
                            inRun = true
                            isBold = false
                            isItalic = false
                            isUnderline = false
                            isStrike = false
                        }
                        "b", "bCs" -> {
                            val bVal = parser.getAttributeValue(null, "val")
                            isBold = bVal == null || bVal == "1" || bVal.equals("true", ignoreCase = true)
                        }
                        "i", "iCs" -> {
                            val iVal = parser.getAttributeValue(null, "val")
                            isItalic = iVal == null || iVal == "1" || iVal.equals("true", ignoreCase = true)
                        }
                        "u" -> {
                            isUnderline = true
                        }
                        "strike" -> {
                            isStrike = true
                        }
                        "t" -> {
                            val text = parser.nextText()
                            if (text.isNotEmpty()) {
                                totalWordCount += text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                                val escaped = TextUtils.htmlEncode(text)

                                var formatted = escaped
                                if (isBold) formatted = "<strong>$formatted</strong>"
                                if (isItalic) formatted = "<em>$formatted</em>"
                                if (isUnderline) formatted = "<u>$formatted</u>"
                                if (isStrike) formatted = "<s>$formatted</s>"

                                currentParagraphHtml.append(formatted)
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (tagName) {
                        "r" -> {
                            inRun = false
                        }
                        "p" -> {
                            inParagraph = false
                            val textContent = currentParagraphHtml.toString().trim()
                            if (textContent.isNotEmpty()) {
                                paragraphCount++
                                when (currentHeadingLevel) {
                                    1 -> bodyHtml.append("<h1>$textContent</h1>\n")
                                    2 -> bodyHtml.append("<h2>$textContent</h2>\n")
                                    3 -> bodyHtml.append("<h3>$textContent</h3>\n")
                                    else -> {
                                        if (isListItem) {
                                            bodyHtml.append("<div class=\"list-item\"><span class=\"bullet\">•</span> $textContent</div>\n")
                                        } else {
                                            bodyHtml.append("<p>$textContent</p>\n")
                                        }
                                    }
                                }
                            }
                        }
                        "tc" -> {
                            bodyHtml.append("</td>\n")
                        }
                        "tr" -> {
                            bodyHtml.append("</tr>\n")
                        }
                        "tbl" -> {
                            bodyHtml.append("</table>\n")
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        val fullHtml = buildHtmlDocument(bodyHtml.toString(), isDarkMode)
        return DocxParseResult.Success(
            htmlContent = fullHtml,
            wordCount = totalWordCount,
            paragraphCount = paragraphCount
        )
    }

    private fun buildHtmlDocument(bodyContent: String, isDarkMode: Boolean): String {
        val bgColor = if (isDarkMode) "#0F172A" else "#FFFFFF"
        val textColor = if (isDarkMode) "#E2E8F0" else "#1E293B"
        val cardBg = if (isDarkMode) "#1E293B" else "#F8FAFC"
        val borderColor = if (isDarkMode) "#334155" else "#E2E8F0"
        val primaryColor = "#4F46E5"

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=yes">
                <style>
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
                        background-color: $bgColor;
                        color: $textColor;
                        padding: 16px 20px 48px 20px;
                        margin: 0;
                        line-height: 1.65;
                        font-size: 16px;
                    }
                    h1 {
                        font-size: 24px;
                        color: $primaryColor;
                        margin-top: 24px;
                        margin-bottom: 12px;
                        border-bottom: 2px solid $borderColor;
                        padding-bottom: 6px;
                    }
                    h2 {
                        font-size: 20px;
                        color: $primaryColor;
                        margin-top: 20px;
                        margin-bottom: 10px;
                    }
                    h3 {
                        font-size: 17px;
                        font-weight: bold;
                        margin-top: 16px;
                        margin-bottom: 8px;
                    }
                    p {
                        margin-top: 0;
                        margin-bottom: 12px;
                        text-align: justify;
                    }
                    .list-item {
                        margin-left: 16px;
                        margin-bottom: 6px;
                    }
                    .bullet {
                        color: $primaryColor;
                        font-weight: bold;
                        margin-right: 6px;
                    }
                    .docx-table {
                        width: 100%;
                        border-collapse: collapse;
                        margin: 16px 0;
                        background-color: $cardBg;
                        border-radius: 8px;
                        overflow: hidden;
                    }
                    .docx-table td {
                        border: 1px solid $borderColor;
                        padding: 10px 12px;
                        font-size: 14px;
                    }
                    .docx-table tr:first-child td {
                        font-weight: bold;
                        background-color: ${if (isDarkMode) "#334155" else "#EEF2FF"};
                        color: $primaryColor;
                    }
                </style>
            </head>
            <body>
                $bodyContent
            </body>
            </html>
        """.trimIndent()
    }
}
