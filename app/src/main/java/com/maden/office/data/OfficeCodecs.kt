package com.maden.office.data

/** Penyimpanan sheet memakai CSV biasa sehingga kompatibel dibuka di aplikasi spreadsheet lain. */
object SheetCsv {
    const val ROWS = 8
    const val COLS = 6

    fun parse(csv: String): List<MutableList<String>> {
        val raw = csv.lineSequence().filter { it.isNotBlank() || csv.isBlank() }.map { line ->
            line.split(",").map { it.trim().removeSurrounding("\"").replace("\"\"", "\"") }
                .toMutableList()
        }.toMutableList()

        while (raw.size < ROWS) raw.add(MutableList(COLS) { "" })
        return raw.take(ROWS).map { row ->
            (0 until COLS).map { row.getOrElse(it) { "" } }.toMutableList()
        }
    }

    fun write(rows: List<List<String>>): String =
        rows.take(ROWS).joinToString("\n") { row ->
            row.take(COLS).joinToString(",") { value ->
                if (value.contains(",") || value.contains("\"") || value.contains("\n"))
                    "\"" + value.replace("\"", "\"\"") + "\""
                else value
            }
        }

    private fun numbers(rows: List<List<String>>): List<Double> =
        rows.flatten().mapNotNull { it.trim().toDoubleOrNull() }

    fun numericSum(rows: List<List<String>>): Double = numbers(rows).sum()

    fun countNumbers(rows: List<List<String>>): Int = numbers(rows).size

    fun numericAverage(rows: List<List<String>>): Double {
        val values = numbers(rows)
        return if (values.isEmpty()) 0.0 else values.average()
    }
}

/** Penyimpanan presentasi: satu blok slide = judul satu baris, lalu isi sampai penanda berikutnya. */
object SlidesCodec {
    data class Slide(val title: String, val body: String)

    private const val MARK = "@@SLIDE@@"

    fun parse(text: String): MutableList<Slide> {
        val out = mutableListOf<Slide>()
        var title = ""
        val body = StringBuilder()
        var open = false

        text.lineSequence().forEach { line ->
            if (line.trim() == MARK) {
                if (open) out.add(Slide(title, body.toString().trim()))
                title = ""
                body.clear()
                open = true
            } else if (open) {
                if (title.isEmpty()) title = line.trim() else body.appendLine(line)
            }
        }
        if (open) out.add(Slide(title, body.toString().trim()))
        if (out.isEmpty()) out.add(Slide("", ""))
        return out
    }

    fun write(slides: List<Slide>): String =
        slides.joinToString("\n") { "$MARK\n${it.title}\n${it.body.trimEnd()}" }

    fun toHtml(slides: List<Slide>): String = buildString {
        append("<!doctype html><html><head><meta charset=\"utf-8\"><title>Presentasi</title>")
        append("<style>body{font-family:sans-serif;max-width:760px;margin:auto}")
        append(".s{page-break-after:always;padding:48px}h1{color:#2E6DA4}</style></head><body>")
        slides.forEach { s ->
            append("<section class=\"s\"><h1>").append(escape(s.title))
            append("</h1><p>").append(escape(s.body).replace("\n", "<br>")).append("</p></section>")
        }
        append("</body></html>")
    }

    private fun escape(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
