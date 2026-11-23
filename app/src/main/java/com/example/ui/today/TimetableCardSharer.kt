package com.example.ui.today

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.core.design.AppColors
import com.example.prayer.TodayContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimetableCardSharer {

    fun shareAsImageCard(
        context: Context,
        colors: AppColors,
        today: TodayContext?,
        prayerRows: List<PrayerRowUi>,
        hijriFormatted: String?,
        sunriseLabel: String? = null
    ): Result<Unit> {
        val fileResult = runCatching {
            val bitmap = renderBitmap(colors, today, prayerRows, hijriFormatted, sunriseLabel)
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, "namaz-timetable.png")
            FileOutputStream(outFile).use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)) {
                    error("Could not encode timetable image card.")
                }
            }
            bitmap.recycle()
            outFile
        }
        val file = fileResult.getOrElse { return Result.failure(it) }

        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrElse { return Result.failure(IllegalStateException("Could not prepare shareable image URI.", it)) }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${today?.mosque?.name ?: "Namaz Times"} · ${hijriFormatted ?: ""}".trim()
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(Intent.createChooser(intent, "Share timetable card"))
        }.recoverCatching { err ->
            throw IllegalStateException("No app available to share this image card.", err)
        }
    }

    internal fun renderBitmap(
        colors: AppColors,
        today: TodayContext?,
        prayerRows: List<PrayerRowUi>,
        hijriFormatted: String?,
        sunriseLabel: String? = null
    ): Bitmap {
        val width = 1080
        val height = 1380
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgInt = colors.background.toArgbCompat()
        val surfaceInt = colors.glassSurfaceStrong.toArgbCompat()
        val borderInt = colors.glassBorder.toArgbCompat()
        val accentInt = colors.accent.toArgbCompat()
        val primaryTextInt = colors.textPrimary.toArgbCompat()
        val secondaryTextInt = colors.textSecondary.toArgbCompat()
        val softAccentInt = colors.accentSoft.toArgbCompat()

        canvas.drawColor(bgInt)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softAccentInt }
        canvas.drawCircle(width * 0.85f, height * 0.12f, 360f, glowPaint)
        canvas.drawCircle(width * 0.14f, height * 0.88f, 320f, glowPaint)

        val cardRect = RectF(56f, 64f, width - 56f, height - 64f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surfaceInt }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderInt
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextInt
            textSize = 58f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextInt
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val leftX = 112f
        var cursorY = 160f

        val mosqueTitle = today?.mosque?.name ?: "Calculated Prayer Times"
        canvas.drawText("NAMAZ TIMES · مواقيت الصلاة", leftX, cursorY, accentPaint)
        cursorY += 68f
        canvas.drawText(mosqueTitle, leftX, cursorY, titlePaint)
        cursorY += 48f

        val date = today?.today ?: LocalDate.now()
        val dateText = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
        val metaParts = buildList {
            add(dateText)
            hijriFormatted?.takeIf { it.isNotBlank() }?.let { add(it) }
            sunriseLabel?.takeIf { it.isNotBlank() }?.let { label ->
                add(if (label.startsWith("Sunrise", ignoreCase = true)) label else "Sunrise $label")
            }
        }
        canvas.drawText(metaParts.joinToString("  ·  "), leftX, cursorY, subtitlePaint)
        cursorY += 56f

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderInt
            strokeWidth = 2f
        }
        canvas.drawLine(leftX, cursorY, width - leftX, cursorY, dividerPaint)
        cursorY += 52f

        val rowTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextInt
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rowArabicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 36f
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextInt
            textSize = 42f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val iqamahPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextInt
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }

        val rowHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softAccentInt }

        prayerRows.forEach { row ->
            val rowTop = cursorY - 12f
            val rowBottom = rowTop + 148f
            if (row.state == PrayerRowState.CURRENT) {
                canvas.drawRoundRect(
                    RectF(leftX - 24f, rowTop, width - leftX + 24f, rowBottom),
                    28f,
                    28f,
                    rowHighlightPaint
                )
            }
            val nameLine = if (row.isFridayJumuah) "${row.name} (Jumu'ah)" else row.name
            canvas.drawText(nameLine, leftX, rowTop + 62f, rowTitlePaint)
            canvas.drawText(row.arabicName, leftX, rowTop + 108f, rowArabicPaint)

            val adhanText = row.adhanFormatted ?: "Not entered"
            val iqamahText = row.iqamahFormatted?.let { "Iqamah $it" } ?: "Iqamah not entered"
            canvas.drawText(adhanText, width - leftX, rowTop + 62f, timePaint)
            canvas.drawText(iqamahText, width - leftX, rowTop + 106f, iqamahPaint)

            cursorY += 164f
        }

        cursorY += 20f
        canvas.drawLine(leftX, cursorY, width - leftX, cursorY, dividerPaint)
        cursorY += 54f
        val footerText = if (today?.mosque != null) {
            "Mosque timetable priority · Empty slots always marked Not entered"
        } else {
            "Astronomical calculation estimate (${today?.calculationLabel ?: "Local"})"
        }
        canvas.drawText(footerText, leftX, cursorY, subtitlePaint)

        return bitmap
    }

    private fun androidx.compose.ui.graphics.Color.toArgbCompat(): Int {
        val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
