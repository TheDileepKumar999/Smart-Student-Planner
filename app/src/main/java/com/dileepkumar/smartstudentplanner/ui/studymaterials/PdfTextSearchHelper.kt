package com.dileepkumar.smartstudentplanner.ui.studymaterials

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.util.zip.InflaterInputStream

sealed class PdfSearchOutcome {
    data class Matches(val query: String, val pages: List<Int>) : PdfSearchOutcome()
    data class NoMatches(val query: String) : PdfSearchOutcome()
    object ScannedOrNoText : PdfSearchOutcome()
}

object PdfTextSearchHelper {

    suspend fun searchKeyword(pdfFile: File, query: String): PdfSearchOutcome = withContext(Dispatchers.IO) {
        if (!pdfFile.exists() || query.isBlank()) {
            return@withContext PdfSearchOutcome.NoMatches(query)
        }

        try {
            val bytes = FileInputStream(pdfFile).use { it.readBytes() }
            val rawString = String(bytes, Charsets.ISO_8859_1)

            // Split into object streams or locate page content streams
            val pageTexts = extractPageTexts(bytes, rawString)

            val totalTextLength = pageTexts.values.sumOf { it.length }
            if (totalTextLength < 10) {
                // If practically no text layer was extracted, it's a scanned/image PDF
                return@withContext PdfSearchOutcome.ScannedOrNoText
            }

            val matchingPages = mutableListOf<Int>()
            val lowerQuery = query.lowercase().trim()

            for ((pageNum, text) in pageTexts) {
                if (text.lowercase().contains(lowerQuery)) {
                    matchingPages.add(pageNum)
                }
            }

            if (matchingPages.isNotEmpty()) {
                PdfSearchOutcome.Matches(query, matchingPages.sorted())
            } else {
                PdfSearchOutcome.NoMatches(query)
            }
        } catch (e: Exception) {
            PdfSearchOutcome.ScannedOrNoText
        }
    }

    private fun extractPageTexts(bytes: ByteArray, rawString: String): Map<Int, String> {
        val pageTexts = mutableMapOf<Int, String>()

        // 1. Locate streams
        val streamMatches = Regex("stream[\\r\\n]+([\\s\\S]*?)[\\r\\n]+endstream").findAll(rawString).toList()

        var pageIndex = 1
        for (match in streamMatches) {
            val streamContent = match.groupValues[1]
            val decompressed = tryDecompress(streamContent.toByteArray(Charsets.ISO_8859_1))
            val text = extractTextFromStream(decompressed ?: streamContent)
            if (text.isNotBlank()) {
                val existing = pageTexts[pageIndex] ?: ""
                pageTexts[pageIndex] = if (existing.isEmpty()) text else "$existing $text"
                pageIndex++
            }
        }

        // Fallback: If no delimited streams extracted text, search raw literal strings
        if (pageTexts.isEmpty()) {
            val literalMatches = Regex("\\(([^)]+)\\)\\s*Tj").findAll(rawString)
            val allRaw = literalMatches.map { it.groupValues[1] }.joinToString(" ")
            if (allRaw.isNotBlank()) {
                pageTexts[1] = allRaw
            }
        }

        return pageTexts
    }

    private fun tryDecompress(data: ByteArray): String? {
        return try {
            InflaterInputStream(ByteArrayInputStream(data)).use { inflater ->
                val buffer = ByteArray(4096)
                val out = ByteArrayOutputStream()
                var read: Int
                while (inflater.read(buffer).also { read = it } != -1) {
                    out.write(buffer, 0, read)
                }
                out.toString("ISO-8859-1")
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractTextFromStream(content: String): String {
        val sb = StringBuilder()
        // Extract strings in Tj or TJ operators: e.g. (Some text) Tj or [(Some) 10 (text)] TJ
        val tjRegex = Regex("\\(([^)]*)\\)\\s*(?:Tj|')")
        for (m in tjRegex.findAll(content)) {
            sb.append(m.groupValues[1]).append(" ")
        }

        val arrayTjRegex = Regex("\\[([^\\]]*)\\]\\s*TJ")
        for (m in arrayTjRegex.findAll(content)) {
            val inner = m.groupValues[1]
            val innerMatches = Regex("\\(([^)]*)\\)").findAll(inner)
            for (im in innerMatches) {
                sb.append(im.groupValues[1]).append(" ")
            }
        }

        return sb.toString().trim()
    }
}
