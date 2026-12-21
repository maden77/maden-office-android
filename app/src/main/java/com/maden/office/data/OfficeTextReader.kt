package com.maden.office.data

import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Pembaca teks ringan untuk DOCX/XLSX (tanpa library berat).
 * Hanya ekstraksi teks; bukan rendering layout penuh seperti engine ONLYOFFICE.
 */
object OfficeTextReader {
    private const val MAX_TEXT_CHARS = 200_000

    fun readDocx(input: InputStream): String = runCatching {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xml = zip.bufferedReader().use { it.readText().take(MAX_TEXT_CHARS) }
                    return@use extractWordText(xml)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        "Dokumen DOCX kosong atau struktur XML-nya tidak dikenali."
    }.getOrDefault("Gagal membaca DOCX: berkas rusak atau tidak didukung.")

    fun readXlsx(input: InputStream): String = runCatching {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "xl/sharedStrings.xml") {
                    val xml = zip.bufferedReader().use { it.readText().take(MAX_TEXT_CHARS) }
                    return@use Regex("<t[^>]*>(.*?)</t>").findAll(xml)
                        .joinToString("\n") { it.groupValues[1].unescapeXml() }
                        .trim()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        "Tidak ada teks bersama pada XLSX ini (bisa berisi angka/rumus/tabel)."
    }.getOrDefault("Gagal membaca XLSX: berkas rusak atau tidak didukung.")

    private fun extractWordText(xml: String): String {
        val withBreaks = xml.replace(Regex("</w:p>"), "\n")
        val sb = StringBuilder()
        Regex("<w:t[^>]*>(.*?)</w:t>").findAll(withBreaks).forEach { m ->
            sb.append(m.groupValues[1].unescapeXml())
            sb.append("\n")
        }
        return sb.toString().trim().ifEmpty { "Tidak ada teks yang bisa diekstrak dari DOCX ini." }
    }

    private fun String.unescapeXml(): String =
        replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
}
