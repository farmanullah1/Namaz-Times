package com.example.ui.today

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.core.design.AppColors
import com.example.core.design.findActivity
import com.example.prayer.TodayContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimetableCardSharer {

    suspend fun shareAsImageCardAsync(
        context: Context,
        colors: AppColors,
        today: TodayContext?,
        prayerRows: List<PrayerRowUi>,
        hijriFormatted: String?,
        sunriseLabel: String? = null
    ): Result<Unit> {
        val fileResult = withContext(Dispatchers.IO) {
            try {
                val bitmap = renderBitmap(colors, today, prayerRows, hijriFormatted, sunriseLabel)
                try {
                    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                    val outFile = File(dir, "namaz-timetable.png")
                    FileOutputStream(outFile).use { stream ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)) {
                            error("Could not encode timetable image card.")
                        }
                    }
                    Result.success(outFile)
                } finally {
                    bitmap.recycle()
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                Result.failure(error)
            }
        }
        val file = fileResult.getOrElse { return Result.failure(it) }
        return launchShareChooser(context, file, today, hijriFormatted)
    }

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
            try {
                val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                val outFile = File(dir, "namaz-timetable.png")
                FileOutputStream(outFile).use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)) {
                        error("Could not encode timetable image card.")
                    }
                }
                outFile
            } finally {
                bitmap.recycle()
            }
        }
        val file = fileResult.getOrElse { return Result.failure(it) }
        return launchShareChooser(context, file, today, hijriFormatted)
    }

    private fun launchShareChooser(
        context: Context,
        file: File,
        today: TodayContext?,
        hijriFormatted: String?
    ): Result<Unit> {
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
        val chooser = Intent.createChooser(intent, "Share timetable card").apply {
            if (context.findActivity() == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            context.startActivity(chooser)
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
        val visibleRows = prayerRows.take(6)
        val width = 1080
        val extraRows = (visibleRows.size - 5).coerceAtLeast(0)
        val height = 1380 + extraRows * 164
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

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextInt
            textSize = 58f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val accentPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextInt
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val leftX = 112f
        val maxContentWidth = width - leftX * 2f
        var cursorY = 160f

        val mosqueTitle = TextUtils.ellipsize(
            today?.mosque?.name ?: "Calculated Prayer Times",
            titlePaint,
            maxContentWidth,
            TextUtils.TruncateAt.END
        ).toString()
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
        val metaLine = TextUtils.ellipsize(
            metaParts.joinToString("  ·  "),
            subtitlePaint,
            maxContentWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(metaLine, leftX, cursorY, subtitlePaint)
        cursorY += 56f

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderInt
            strokeWidth = 2f
        }
        canvas.drawLine(leftX, cursorY, width - leftX, cursorY, dividerPaint)
        cursorY += 52f

        val rowTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextInt
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rowArabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 36f
        }
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextInt
            textSize = 42f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val iqamahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextInt
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }

        val rowHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softAccentInt }

        visibleRows.forEach { row ->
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
            val adhanText = row.adhanFormatted ?: "Not entered"
            val iqamahText = row.iqamahFormatted?.let { "Iqamah $it" } ?: "Iqamah not entered"
            val rightColWidth = maxOf(
                timePaint.measureText(adhanText),
                iqamahPaint.measureText(iqamahText)
            ) + 32f
            val leftColWidth = (maxContentWidth - rightColWidth).coerceAtLeast(180f)

            val rawNameLine = if (row.isFridayJumuah) "${row.name} (Jumu'ah)" else row.name
            val nameLine = TextUtils.ellipsize(rawNameLine, rowTitlePaint, leftColWidth, TextUtils.TruncateAt.END).toString()
            canvas.drawText(nameLine, leftX, rowTop + 62f, rowTitlePaint)
            canvas.drawText(row.arabicName, leftX, rowTop + 108f, rowArabicPaint)

            canvas.drawText(adhanText, width - leftX, rowTop + 62f, timePaint)
            canvas.drawText(iqamahText, width - leftX, rowTop + 106f, iqamahPaint)

            cursorY += 164f
        }

        cursorY += 20f
        canvas.drawLine(leftX, cursorY, width - leftX, cursorY, dividerPaint)
        cursorY += 54f
        val rawFooterText = if (today?.mosque != null) {
            "Mosque timetable priority · Empty slots always marked Not entered"
        } else {
            "Astronomical calculation estimate (${today?.calculationLabel ?: "Local"})"
        }
        val footerText = TextUtils.ellipsize(rawFooterText, subtitlePaint, maxContentWidth, TextUtils.TruncateAt.END).toString()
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
