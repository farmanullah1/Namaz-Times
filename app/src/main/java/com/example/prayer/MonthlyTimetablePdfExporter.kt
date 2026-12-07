package com.example.prayer

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.example.core.time.formatClock
import com.example.domain.model.PrayerName
import java.io.OutputStream
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PdfTimetableSlotCell(
    val adhan: String,
    val iqamah: String
)

data class PdfTimetableRow(
    val dateText: String,
    val hijriLabel: String,
    val isFriday: Boolean,
    val slots: List<PdfTimetableSlotCell>,
    val jumuahText: String
)

data class PdfTimetablePage(
    val pageNumber: Int,
    val totalPages: Int,
    val title: String,
    val subtitle: String,
    val rows: List<PdfTimetableRow>
)

/**
 * Exports a clean printable A4 PDF from the computed 30-day timetable.
 * Unentered Iqamah or Adhan values render explicitly as "—" rather than fabricated estimates.
 */
object MonthlyTimetablePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 28f
    internal const val ROWS_PER_PAGE = 16

    fun preparePages(
        days: List<MonthlyTimetableDay>,
        mosqueTitle: String,
        zone: ZoneId,
        use24Hour: Boolean
    ): List<PdfTimetablePage> {
        val chunks = if (days.isEmpty()) listOf(emptyList()) else days.chunked(ROWS_PER_PAGE)
        val totalPages = chunks.size
        val dateFmt = DateTimeFormatter.ofPattern("EEE dd MMM", Locale.getDefault())
        val safeTitle = mosqueTitle.ifBlank { "Namaz Times Schedule" }
        val subtitle = "30-Day Prayer Timetable · Adhan / Iqamah (missing Iqamah shown as —, never invented) · Zone: ${zone.id}"

        return chunks.mapIndexed { pageIndex, pageDays ->
            val rows = pageDays.map { day ->
                val slots = PrayerName.obligatories.map { prayer ->
                    val slot = day.resolved[prayer]
                    PdfTimetableSlotCell(
                        adhan = slot?.adhan?.let { formatClock(it, zone, use24Hour) } ?: "—",
                        iqamah = slot?.iqamah?.let { formatClock(it, zone, use24Hour) } ?: "—"
                    )
                }
                PdfTimetableRow(
                    dateText = day.date.format(dateFmt),
                    hijriLabel = day.hijriLabel.take(18),
                    isFriday = day.isFriday,
                    slots = slots,
                    jumuahText = if (day.isFriday) (day.jumuahLabel ?: "Fri") else "—"
                )
            }
            PdfTimetablePage(
                pageNumber = pageIndex + 1,
                totalPages = totalPages,
                title = safeTitle,
                subtitle = subtitle,
                rows = rows
            )
        }
    }

    fun writePdf(
        days: List<MonthlyTimetableDay>,
        mosqueTitle: String,
        zone: ZoneId,
        use24Hour: Boolean,
        output: OutputStream
    ) {
        val pages = preparePages(days, mosqueTitle, zone, use24Hour)
        val document = PdfDocument()
        try {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(18, 24, 34)
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(90, 98, 112)
                textSize = 9.5f
            }
            val headerBgPaint = Paint().apply {
                color = Color.rgb(232, 240, 236)
            }
            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(16, 86, 62)
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowAltPaint = Paint().apply {
                color = Color.rgb(248, 249, 251)
            }
            val fridayBgPaint = Paint().apply {
                color = Color.rgb(252, 246, 228)
            }
            val linePaint = Paint().apply {
                color = Color.rgb(218, 223, 230)
                strokeWidth = 0.7f
            }
            val cellPrimaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(24, 30, 40)
                textSize = 8.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 108, 122)
                textSize = 7.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            val dateCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 26, 36)
                textSize = 8.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            // Column X offsets inside 539pt printable width (28..567)
            val colX = floatArrayOf(34f, 146f, 214f, 282f, 350f, 418f, 488f)
            val headers = arrayOf("Date / Hijri", "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha", "Jumu'ah")

            pages.forEach { prepared ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, prepared.pageNumber).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                val printableWidth = PAGE_WIDTH - 2f * MARGIN_X
                val safeTitle = TextUtils.ellipsize(prepared.title, titlePaint, printableWidth, TextUtils.TruncateAt.END).toString()
                val safeSubtitle = TextUtils.ellipsize(prepared.subtitle, subPaint, printableWidth, TextUtils.TruncateAt.END).toString()
                canvas.drawText(safeTitle, MARGIN_X, 42f, titlePaint)
                canvas.drawText(safeSubtitle, MARGIN_X, 58f, subPaint)

                var y = 76f
                val headerHeight = 22f
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + headerHeight, headerBgPaint)
                headers.forEachIndexed { idx, label ->
                    canvas.drawText(label, colX[idx], y + 14.5f, headerTextPaint)
                }
                y += headerHeight

                val rowHeight = 42f
                prepared.rows.forEachIndexed { rowIndex, row ->
                    val rowTop = y + rowIndex * rowHeight
                    when {
                        row.isFriday -> canvas.drawRect(MARGIN_X, rowTop, PAGE_WIDTH - MARGIN_X, rowTop + rowHeight, fridayBgPaint)
                        rowIndex % 2 == 1 -> canvas.drawRect(MARGIN_X, rowTop, PAGE_WIDTH - MARGIN_X, rowTop + rowHeight, rowAltPaint)
                    }
                    canvas.drawLine(MARGIN_X, rowTop + rowHeight, PAGE_WIDTH - MARGIN_X, rowTop + rowHeight, linePaint)

                    canvas.drawText(row.dateText, colX[0], rowTop + 16f, dateCellPaint)
                    canvas.drawText(row.hijriLabel, colX[0], rowTop + 30f, cellSubPaint)

                    row.slots.forEachIndexed { pIdx, cell ->
                        val x = colX[pIdx + 1]
                        canvas.drawText(cell.adhan, x, rowTop + 16f, cellPrimaryPaint)
                        canvas.drawText("Iq ${cell.iqamah}", x, rowTop + 30f, cellSubPaint)
                    }

                    canvas.drawText(row.jumuahText, colX[6], rowTop + 21f, cellPrimaryPaint)
                }

                canvas.drawText(
                    "Generated offline by Namaz Times · Page ${prepared.pageNumber} of ${prepared.totalPages}",
                    MARGIN_X,
                    PAGE_HEIGHT - 24f,
                    subPaint
                )
                document.finishPage(page)
            }

            document.writeTo(output)
            output.flush()
        } finally {
            document.close()
        }
    }
}
