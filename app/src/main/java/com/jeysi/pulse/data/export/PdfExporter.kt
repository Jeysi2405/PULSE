package com.jeysi.pulse.data.export

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

object PdfExporter {

    fun generatePdfReport(context: Context, uri: Uri, uiState: PulseUiState): Boolean {
        val pdfDocument = PdfDocument()
        return try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint().apply {
                isAntiAlias = true
            }

            var y = 50f

            // Header Title
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 22f
            paint.color = AndroidColor.rgb(0xF9, 0x33, 0x5D)
            canvas.drawText("PULSE — Cycle & Health Summary", 40f, y, paint)

            y += 24f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 11f
            paint.color = AndroidColor.DKGRAY
            canvas.drawText("Generated on ${LocalDate.now()}", 40f, y, paint)

            y += 20f
            paint.color = AndroidColor.LTGRAY
            canvas.drawLine(40f, y, 555f, y, paint)

            // Section 1: Cycle Overview
            y += 30f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 14f
            paint.color = AndroidColor.BLACK
            canvas.drawText("Cycle Overview", 40f, y, paint)

            y += 20f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 12f
            canvas.drawText("Average Cycle Length: ${uiState.cycleSummary.averageCycleLength} days", 50f, y, paint)
            y += 18f
            canvas.drawText("Average Period Length: ${uiState.cycleSummary.averagePeriodLength} days", 50f, y, paint)

            // Section 2: Energy & Top Symptoms
            y += 30f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText("Energy & Symptoms Summary", 40f, y, paint)

            y += 20f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 12f
            val totalDailyLogs = uiState.dailyLogs.size
            val avgEnergy = if (totalDailyLogs > 0) uiState.dailyLogs.map { it.energyLevel }.average() else 0.0
            canvas.drawText("Average Energy Rating: ${if (totalDailyLogs > 0) String.format(Locale.getDefault(), "%.1f / 5.0", avgEnergy) else "No data"}", 50f, y, paint)

            val topSymptoms = uiState.dailyLogs
                .flatMap { it.symptoms.split(",") }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(5)

            y += 18f
            val symptomsText = if (topSymptoms.isNotEmpty()) {
                topSymptoms.joinToString(", ") { "${it.key} (${it.value}x)" }
            } else {
                "None logged"
            }
            canvas.drawText("Top Reported Symptoms: $symptomsText", 50f, y, paint)

            // Section 3: Recent Cycle History (Last 6 Months)
            y += 35f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText("Cycle History (Recent Logs)", 40f, y, paint)

            y += 20f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 11f
            paint.color = AndroidColor.DKGRAY
            canvas.drawText("Start Date", 50f, y, paint)
            canvas.drawText("End Date", 180f, y, paint)
            canvas.drawText("Duration", 310f, y, paint)

            y += 10f
            canvas.drawLine(40f, y, 555f, y, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 11f
            paint.color = AndroidColor.BLACK

            if (uiState.periodLogs.isEmpty()) {
                y += 20f
                canvas.drawText("No period records available.", 50f, y, paint)
            } else {
                uiState.periodLogs.take(10).forEach { log ->
                    y += 20f
                    if (y > 780f) return@forEach

                    val duration = try {
                        val s = LocalDate.parse(log.startDate)
                        val e = log.endDate?.let { LocalDate.parse(it) }
                        if (e != null && !e.isBefore(s)) "${ChronoUnit.DAYS.between(s, e) + 1} days" else "Ongoing"
                    } catch (_: Exception) {
                        "N/A"
                    }

                    canvas.drawText(log.startDate, 50f, y, paint)
                    canvas.drawText(log.endDate ?: "Ongoing", 180f, y, paint)
                    canvas.drawText(duration, 310f, y, paint)
                }
            }

            // Footer
            paint.textSize = 9f
            paint.color = AndroidColor.GRAY
            canvas.drawText("PULSE Mobile App — Offline Personal Cycle Tracker", 40f, 810f, paint)

            pdfDocument.finishPage(page)

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                pdfDocument.writeTo(outputStream)
            } ?: return false
            true
        } catch (_: Exception) {
            false
        } finally {
            pdfDocument.close()
        }
    }
}
