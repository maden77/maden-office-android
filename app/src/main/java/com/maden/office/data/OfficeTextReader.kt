package com.maden.office.data

import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Pembaca teks ringan untuk DOCX/XLSX (tanpa library berat).
 * Cukup mengekstrak isi teks; bukan rendering layout penuh seperti engine ONLYOFFICE.
 */
object OfficeTextReader {

    fun readDocx(input: InputStream): String {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    return extractWordText(zip.readBytes().decodeToString())
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return ""
    }

    fun readXlsx(input: InputStream): String {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "xl/sharedStrings.xml") {
                    val xml = zip.readBytes().decodeToString()
                    return Regex("<t[^>]*>(.*?)</t>").findAll(xml)
                        .joinToString("\n") { it.groupValues[1].unescapeXml() }
                        .trim()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return ""
    }

    private fun extractWordText(xml: String): String {
        val withBreaks = xml.replace(Regex("</w:p>"), "\n")
        val sb = StringBuilder()
        Regex("<w:t[^>]*>(.*?)</w:t>").findAll(withBreaks).forEach { m ->
            sb.append(m.groupValues[1].unescapeXml())
            sb.append("\n")
        }
        return sb.toString().trim()
    }

    private fun String.unescapeXml(): String =
        replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
}
