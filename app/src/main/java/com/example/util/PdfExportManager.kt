package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfSectionBlock(
    val heading: String,
    val body: String
)

object PdfExportManager {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 42

    fun exportStructuredPdf(
        context: Context,
        fileNamePrefix: String,
        documentTitle: String,
        metaLine: String,
        teacherName: String,
        isUrdu: Boolean,
        sections: List<PdfSectionBlock>
    ): Result<File> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safePrefix = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
            val pdfFile = File(exportDir, "${safePrefix}_${System.currentTimeMillis()}.pdf")

            val typeface: Typeface = if (isUrdu) {
                ResourcesCompat.getFont(context, R.font.noto_sans_arabic) ?: Typeface.DEFAULT
            } else {
                ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.DEFAULT
            }

            val boldTypeface = Typeface.create(typeface, Typeface.BOLD)
            val contentWidth = PAGE_WIDTH - (MARGIN * 2)

            val headerBgPaint = Paint().apply { color = Color.parseColor("#142B4D") }
            val accentPaint = Paint().apply { color = Color.parseColor("#14B8A6") }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#D6DFEB")
                strokeWidth = 1f
            }

            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                this.typeface = boldTypeface
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16f
                this.typeface = boldTypeface
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DBEAFE")
                textSize = 10f
                this.typeface = typeface
            }
            val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#142B4D")
                textSize = 12.5f
                this.typeface = boldTypeface
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 10.5f
                this.typeface = typeface
            }
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 9f
                this.typeface = typeface
            }

            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            val pdf = PdfDocument()
            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            // Draw first page header banner
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBgPaint)
            canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, accentPaint)

            val headerTitle = "AI Teacher Assistant: Lesson Plan"
            canvas.drawText(headerTitle, MARGIN.toFloat(), 26f, brandPaint)
            val titleLayout = buildLayout(documentTitle, titlePaint, contentWidth, isUrdu)
            canvas.save()
            canvas.translate(MARGIN.toFloat(), 36f)
            titleLayout.draw(canvas)
            canvas.restore()

            val subMeta = "$metaLine • $teacherName • $dateStr"
            canvas.drawText(subMeta.take(90), MARGIN.toFloat(), 84f, metaPaint)

            var cursorY = 114f
            val maxContentY = PAGE_HEIGHT - 54f

            fun finishPageWithNumber() {
                val footerText = "Page $pageNumber • Generated with AI Teacher Assistant"
                canvas.drawLine(MARGIN.toFloat(), (PAGE_HEIGHT - 36).toFloat(), (PAGE_WIDTH - MARGIN).toFloat(), (PAGE_HEIGHT - 36).toFloat(), dividerPaint)
                canvas.drawText(footerText, MARGIN.toFloat(), (PAGE_HEIGHT - 20).toFloat(), footerPaint)
                pdf.finishPage(page)
            }

            fun startNewPage() {
                finishPageWithNumber()
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                cursorY = MARGIN.toFloat()
            }

            for (section in sections) {
                val headLayout = buildLayout(section.heading, headingPaint, contentWidth, isUrdu)
                val bodyLayout = buildLayout(section.body, bodyPaint, contentWidth, isUrdu)
                val neededHeight = headLayout.height + bodyLayout.height + 20f

                if (cursorY + headLayout.height + 30f > maxContentY) {
                    startNewPage()
                } else if (cursorY + neededHeight > maxContentY && neededHeight < (maxContentY - MARGIN)) {
                    startNewPage()
                }

                canvas.save()
                canvas.translate(MARGIN.toFloat(), cursorY)
                headLayout.draw(canvas)
                canvas.restore()
                cursorY += headLayout.height + 4f

                if (cursorY + bodyLayout.height > maxContentY) {
                    // Split long bodies line-by-line across pages cleanly
                    val lines = section.body.lines()
                    for (line in lines) {
                        val lineLayout = buildLayout(line.ifBlank { " " }, bodyPaint, contentWidth, isUrdu)
                        if (cursorY + lineLayout.height > maxContentY) {
                            startNewPage()
                        }
                        canvas.save()
                        canvas.translate(MARGIN.toFloat(), cursorY)
                        lineLayout.draw(canvas)
                        canvas.restore()
                        cursorY += lineLayout.height + 2f
                    }
                } else {
                    canvas.save()
                    canvas.translate(MARGIN.toFloat(), cursorY)
                    bodyLayout.draw(canvas)
                    canvas.restore()
                    cursorY += bodyLayout.height + 10f
                }

                canvas.drawLine(MARGIN.toFloat(), cursorY, (PAGE_WIDTH - MARGIN).toFloat(), cursorY, dividerPaint)
                cursorY += 12f
            }

            finishPageWithNumber()
            FileOutputStream(pdfFile).use { out -> pdf.writeTo(out) }
            pdf.close()
            pdfFile
        }
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        isUrdu: Boolean
    ): StaticLayout {
        val dir = if (isUrdu) TextDirectionHeuristics.ANYRTL_LTR else TextDirectionHeuristics.FIRSTSTRONG_LTR
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(dir)
            .setLineSpacing(2f, 1.15f)
            .build()
    }

    fun sharePdfFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun sharePlainText(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
