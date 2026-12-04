package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.InstitutionalDocument
import com.example.model.MemberCard
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfDocumentGenerator {

    private const val NAVY = 0xFF0A172E.toInt()
    private const val GOLD = 0xFFAC8A36.toInt()
    private const val TEXT_DARK = 0xFF1E293B.toInt()
    private const val TEXT_MUTED = 0xFF64748B.toInt()

    fun generateInstitutionalDocumentPdf(context: Context, doc: InstitutionalDocument): File {
        val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
        val safeName = doc.documentNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(docsDir, "AJJ_${safeName}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint().apply {
            color = GOLD
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(24f, 24f, 571f, 818f, borderPaint)

        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.img_ajj_logo)
        if (logo != null) {
            canvas.drawBitmap(logo, null, Rect(257, 36, 337, 116), null)
        }

        val titlePaint = Paint().apply {
            color = NAVY
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint().apply {
            color = GOLD
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ASSOCIAÇÃO DE JOVENS JURISTAS — ANGOLA", 297.5f, 136f, titlePaint)
        canvas.drawText("«Juntos em prol do bem maior»", 297.5f, 152f, subtitlePaint)

        val dividerPaint = Paint().apply {
            color = NAVY
            strokeWidth = 1.5f
        }
        canvas.drawLine(48f, 166f, 547f, 166f, dividerPaint)

        val metaPaint = Paint().apply {
            color = TEXT_MUTED
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText("Documento N.º: ${doc.documentNumber}", 48f, 188f, metaPaint)
        canvas.drawText("Âmbito: ${doc.scope}  •  Província: ${doc.provinceId.uppercase()}", 48f, 204f, metaPaint)
        canvas.drawText("Código de Validação: ${doc.validationCode}", 48f, 220f, metaPaint)

        val docTitlePaint = Paint().apply {
            color = NAVY
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(doc.title, 48f, 258f, docTitlePaint)

        val bodyPaint = Paint().apply {
            color = TEXT_DARK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        var y = 290f
        for (paragraph in doc.body.split("\n")) {
            val words = paragraph.split(" ")
            var line = ""
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (bodyPaint.measureText(candidate) > 495f) {
                    canvas.drawText(line, 48f, y, bodyPaint)
                    y += 18f
                    line = word
                } else {
                    line = candidate
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, 48f, y, bodyPaint)
                y += 18f
            }
            y += 6f
            if (y > 670f) break
        }

        // Signature block
        canvas.drawLine(48f, 725f, 290f, 725f, dividerPaint)
        val sigPaint = Paint().apply {
            color = NAVY
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(doc.issuerName, 48f, 742f, sigPaint)
        canvas.drawText(doc.issuerRole.ifBlank { "Entidade Emissora Oficial" }, 48f, 757f, metaPaint)

        // QR Code verification seal
        val qrBmp = QrMatrixGenerator.toBitmap("AJJ-DOC:${doc.documentNumber}:${doc.validationCode}", 96, NAVY, Color.WHITE)
        canvas.drawBitmap(qrBmp, null, Rect(451, 690, 547, 786), null)

        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun generateMemberCardBitmap(context: Context, card: MemberCard): Bitmap {
        val width = 1020
        val height = 640
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        // Top Navy Header Band
        val navyPaint = Paint().apply { color = NAVY }
        canvas.drawRect(0f, 0f, width.toFloat(), 145f, navyPaint)

        // Gold accent bar
        val goldPaint = Paint().apply { color = GOLD }
        canvas.drawRect(0f, 145f, width.toFloat(), 155f, goldPaint)

        // Border
        val borderPaint = Paint().apply {
            color = GOLD
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(6f, 6f, width - 6f, height - 6f), 24f, 24f, borderPaint)

        // Logo
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.img_ajj_logo)
        if (logo != null) {
            canvas.drawCircle(92f, 72f, 54f, Paint().apply { color = Color.WHITE })
            canvas.drawBitmap(logo, null, Rect(44, 24, 140, 120), null)
        }

        val headerTitle = Paint().apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headerSub = Paint().apply {
            color = 0xFFC6AF72.toInt()
            textSize = 19f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        canvas.drawText("ASSOCIAÇÃO DE JOVENS JURISTAS", 170f, 66f, headerTitle)
        canvas.drawText("CARTÃO OFICIAL DE ASSOCIADO  •  «Juntos em prol do bem maior»", 170f, 102f, headerSub)

        val labelPaint = Paint().apply {
            color = TEXT_MUTED
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint().apply {
            color = NAVY
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val monoPaint = Paint().apply {
            color = NAVY
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        canvas.drawText("NOME COMPLETO", 56f, 212f, labelPaint)
        canvas.drawText(card.fullName, 56f, 248f, valuePaint)

        canvas.drawText("N.º DE ASSOCIADO", 56f, 310f, labelPaint)
        canvas.drawText(card.memberNumber, 56f, 344f, monoPaint)

        canvas.drawText("PROVÍNCIA", 420f, 310f, labelPaint)
        canvas.drawText(card.provinceName, 420f, 344f, valuePaint)

        canvas.drawText("CATEGORIA / CONDIÇÃO", 56f, 410f, labelPaint)
        canvas.drawText(card.category, 56f, 444f, valuePaint)

        canvas.drawText("ESTADO", 420f, 410f, labelPaint)
        canvas.drawText(card.status, 420f, 444f, Paint(valuePaint).apply {
            color = if (card.status == "ATIVO") 0xFF1B6B44.toInt() else 0xFF9E2A2B.toInt()
        })

        canvas.drawText("EMISSÃO: ${card.issuedDate}   •   CÓDIGO: ${card.validationCode}", 56f, 575f, labelPaint)

        val qr = QrMatrixGenerator.toBitmap("https://ajj.ao/validar/${card.validationCode}", 220, NAVY, Color.WHITE)
        canvas.drawBitmap(qr, null, Rect(744, 210, 964, 430), null)
        canvas.drawText("VALIDAÇÃO QR", 785f, 464f, labelPaint)

        return bmp
    }

    fun generateMemberCardPdf(context: Context, card: MemberCard): File {
        val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
        val safeNum = card.memberNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(docsDir, "Cartao_AJJ_${safeNum}.pdf")
        val bmp = generateMemberCardBitmap(context, card)

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 420, 1).create()
        val page = pdf.startPage(pageInfo)
        page.canvas.drawColor(Color.WHITE)
        page.canvas.drawBitmap(bmp, null, Rect(32, 46, 563, 380), null)
        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun saveMemberCardImage(context: Context, card: MemberCard): File {
        val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
        val safeNum = card.memberNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(docsDir, "Cartao_AJJ_${safeNum}.png")
        val bmp = generateMemberCardBitmap(context, card)
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return outFile
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: android.os.ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
