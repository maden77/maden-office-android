package com.maden.office

import com.maden.office.data.SheetCsv
import com.maden.office.data.SlidesCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficeCodecsTest {

    @Test
    fun sheet_parseWriteRoundTrip() {
        val rows = SheetCsv.parse("nama,usia\nBudi,12\n")
        assertEquals(SheetCsv.ROWS, rows.size)
        assertEquals(SheetCsv.COLS, rows[0].size)
        assertEquals("nama", rows[0][0])
        assertTrue(SheetCsv.write(rows).contains("Budi"))
    }

    @Test
    fun sheet_numericSumCountsOnlyNumbers() {
        val rows = SheetCsv.parse("10,5\n3,teks\n")
        assertEquals(18.0, SheetCsv.numericSum(rows), 0.001)
        assertEquals(3, SheetCsv.countNumbers(rows))
        assertEquals(6.0, SheetCsv.numericAverage(rows), 0.001)
    }

    @Test
    fun slides_parseWriteRoundTrip() {
        val list = listOf(
            SlidesCodec.Slide("Judul utama", "poin satu\nalinea dua"),
            SlidesCodec.Slide("Slide kedua", "")
        )
        val parsed = SlidesCodec.parse(SlidesCodec.write(list))
        assertEquals(2, parsed.size)
        assertEquals("Judul utama", parsed[0].title)
        assertTrue(parsed[0].body.contains("alinea dua"))
    }
}
