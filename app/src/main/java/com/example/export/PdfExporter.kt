package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.model.SpeechTalk
import com.example.model.SubNodeType
import java.io.FileOutputStream
import java.io.OutputStream

object PdfExporter {

    private const val PAGE_WIDTH = 595 // A4 in points (72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f

    fun writeSpeechPdf(talk: SpeechTalk, outputStream: OutputStream) {
        val document = createPdfDocument(talk)
        try {
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    fun printSpeechPdf(context: Context, talk: SpeechTalk) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "OrateurMind - ${talk.title}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("${talk.title}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = createPdfDocument(talk)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    private fun createPdfDocument(talk: SpeechTalk): PdfDocument {
        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = page.canvas
        var cursorY = MARGIN

        val contentWidth = (PAGE_WIDTH - MARGIN * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4338CA")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val branchPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val nodePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val verseQuotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                cursorY = MARGIN
            }
        }

        fun drawWrappedText(
            c: Canvas,
            text: String,
            paint: TextPaint,
            x: Float,
            width: Int
        ): Float {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.15f)
                .build()
            ensureSpace(layout.height.toFloat() + 6f)
            canvas.save()
            canvas.translate(x, cursorY)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        val headerMeta = buildString {
            if (talk.talkNumber.isNotBlank()) {
                append(talk.talkNumber)
                append("  •  ")
            }
            append("Durée totale : ${talk.totalDurationMinutes} min")
            append("  •  OrateurMind")
        }
        cursorY += drawWrappedText(canvas, headerMeta, metaPaint, MARGIN, contentWidth) + 6f
        cursorY += drawWrappedText(canvas, talk.title, titlePaint, MARGIN, contentWidth) + 6f

        if (talk.objective.isNotBlank()) {
            cursorY += drawWrappedText(canvas, talk.objective, subtitlePaint, MARGIN, contentWidth) + 8f
        }

        canvas.drawLine(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY, dividerPaint)
        cursorY += 14f

        talk.branches.forEachIndexed { index, branch ->
            ensureSpace(40f)
            val branchHeader = "${index + 1}. ${branch.title}  (${branch.durationMinutes} min)"
            cursorY += drawWrappedText(canvas, branchHeader, branchPaint, MARGIN, contentWidth) + 6f

            branch.subNodes.forEach { node ->
                val badge = when (node.type) {
                    SubNodeType.IDEA -> "• [Idée]"
                    SubNodeType.VERSE_READ -> "• [LIRE ${node.reference}]"
                    SubNodeType.VERSE_REF -> "• [Réf. ${node.reference}]"
                    SubNodeType.MEDIA -> "• [Média/Illus. ${node.reference}]"
                }.trim()
                val lineText = buildString {
                    append(badge)
                    if (node.text.isNotBlank()) {
                        append(" ")
                        append(node.text)
                    }
                    if (node.imagePath.isNotBlank()) {
                        append(" [Image jointe]")
                    }
                }.trim()
                cursorY += drawWrappedText(canvas, lineText, nodePaint, MARGIN + 14f, contentWidth - 14) + 4f

                if (node.verseFullText.isNotBlank()) {
                    cursorY += drawWrappedText(
                        canvas,
                        "« ${node.verseFullText} » (Traduction du monde nouveau — jw.org)",
                        verseQuotePaint,
                        MARGIN + 26f,
                        contentWidth - 26
                    ) + 4f
                }
            }
            cursorY += 10f
        }

        document.finishPage(page)
        return document
    }
}
