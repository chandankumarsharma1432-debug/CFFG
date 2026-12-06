package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.domain.CffgCalculations
import java.io.File
import java.io.FileOutputStream

data class ReportTable(
    val title: String,
    val subtitle: String,
    val summaryLines: List<String>,
    val headers: List<String>,
    val rows: List<List<String>>
)

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportCsvAndShare(context: Context, filePrefix: String, table: ReportTable): Result<Unit> {
        return runCatching {
            val file = File(reportsDir(context), "${filePrefix}_${System.currentTimeMillis()}.csv")
            val sb = StringBuilder()
            sb.appendLine(csvEscape(table.title))
            sb.appendLine(csvEscape(table.subtitle))
            table.summaryLines.forEach { sb.appendLine(csvEscape(it)) }
            sb.appendLine()
            sb.appendLine(table.headers.joinToString(",") { csvEscape(it) })
            table.rows.forEach { row ->
                sb.appendLine(row.joinToString(",") { csvEscape(it) })
            }
            file.writeText(sb.toString(), Charsets.UTF_8)
            shareFile(context, file, "text/csv", "Share ${table.title} (CSV)")
        }
    }

    fun exportPdfAndShare(context: Context, filePrefix: String, table: ReportTable): Result<Unit> {
        return runCatching {
            val file = File(reportsDir(context), "${filePrefix}_${System.currentTimeMillis()}.pdf")
            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 36f
            var pageNumber = 1

            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = drawPdfHeader(canvas, pageWidth, margin, table)

            val rowPaint = Paint().apply {
                color = Color.parseColor("#1D2B23")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val headerPaint = Paint().apply {
                color = Color.parseColor("#071A12")
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#D4AF37")
                strokeWidth = 1f
            }

            val colCount = table.headers.size.coerceAtLeast(1)
            val usableWidth = pageWidth - margin * 2
            val colWidth = usableWidth / colCount

            fun drawTableHeaders(c: Canvas, startY: Float): Float {
                table.headers.forEachIndexed { idx, h ->
                    c.drawText(h.take(18), margin + idx * colWidth, startY, headerPaint)
                }
                c.drawLine(margin, startY + 6f, pageWidth - margin, startY + 6f, linePaint)
                return startY + 20f
            }

            y = drawTableHeaders(canvas, y)

            for (row in table.rows) {
                if (y > pageHeight - 48f) {
                    doc.finishPage(page)
                    pageNumber += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                    y = drawTableHeaders(canvas, y)
                }
                row.forEachIndexed { idx, cell ->
                    canvas.drawText(cell.take(20), margin + idx * colWidth, y, rowPaint)
                }
                y += 18f
            }

            doc.finishPage(page)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()
            shareFile(context, file, "application/pdf", "Share ${table.title} (PDF)")
        }
    }

    private fun drawPdfHeader(
        canvas: Canvas,
        pageWidth: Int,
        margin: Float,
        table: ReportTable
    ): Float {
        val bgPaint = Paint().apply { color = Color.parseColor("#071A12") }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, bgPaint)

        val goldPaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            textSize = 16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val ivoryPaint = Paint().apply {
            color = Color.parseColor("#F4EFE6")
            textSize = 11f
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0C2419")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawText("CFFG – CREATE FUTURE FUND GROUP", margin, 34f, goldPaint)
        canvas.drawText(table.title, margin, 56f, ivoryPaint)
        canvas.drawText("${table.subtitle}  •  Generated ${CffgCalculations.formatShortDate(null)}", margin, 76f, ivoryPaint)

        var y = 120f
        for (line in table.summaryLines) {
            canvas.drawText(line, margin, y, bodyPaint)
            y += 16f
        }
        return y + 14f
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
