package com.alex.gestor3d.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.alex.gestor3d.R
import com.alex.gestor3d.data.local.entity.OrcamentoEntity
import com.alex.gestor3d.domain.model.Moeda
import java.io.File
import java.io.FileOutputStream

object PdfQuoteGenerator {
    fun generateQuotePdf(
        context: Context,
        orcamento: OrcamentoEntity,
        moeda: Moeda,
        storeName: String,
        storeFooter: String
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.parseColor("#12151B") }
        val accentPaint = Paint().apply { color = Color.parseColor("#38BDF8") }
        val cardBgPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
        }

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subHeaderPaint = Paint().apply {
            color = Color.parseColor("#38BDF8")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            isAntiAlias = true
        }
        val boldValuePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val totalPaint = Paint().apply {
            color = Color.parseColor("#0284C7")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Cabeçalho
        canvas.drawRect(0f, 0f, 595f, 110f, headerBgPaint)
        canvas.drawRect(0f, 106f, 595f, 110f, accentPaint)

        val businessTitle = storeName.trim().ifBlank { context.getString(R.string.app_name) }
        canvas.drawText(businessTitle, 40f, 50f, titlePaint)
        canvas.drawText(context.getString(R.string.pdf_title), 40f, 76f, subHeaderPaint)

        val dateText = context.getString(R.string.pdf_date, orcamento.data)
        val dateWidth = subHeaderPaint.measureText(dateText)
        canvas.drawText(dateText, 555f - dateWidth, 76f, subHeaderPaint)

        // Dados do Cliente
        var y = 150f
        canvas.drawRect(40f, y, 555f, y + 54f, cardBgPaint)
        canvas.drawRect(40f, y, 555f, y + 54f, borderPaint)
        canvas.drawText(context.getString(R.string.pdf_client, orcamento.cliente), 56f, y + 32f, boldValuePaint)

        // Tabela de Item
        y = 235f
        canvas.drawRect(40f, y, 555f, y + 32f, headerBgPaint)
        val tableHeaderPaint = Paint().apply {
            color = Color.WHITE
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(context.getString(R.string.pdf_item), 52f, y + 21f, tableHeaderPaint)
        canvas.drawText(context.getString(R.string.pdf_qty), 330f, y + 21f, tableHeaderPaint)
        canvas.drawText(context.getString(R.string.pdf_unit), 395f, y + 21f, tableHeaderPaint)
        canvas.drawText(context.getString(R.string.pdf_total), 480f, y + 21f, tableHeaderPaint)

        val unitCliente = orcamento.valor / orcamento.qtd.coerceAtLeast(1)
        val rowY = y + 32f
        canvas.drawRect(40f, rowY, 555f, rowY + 46f, borderPaint)

        val itemDisplay = if (orcamento.item.length > 36) orcamento.item.take(33) + "..." else orcamento.item
        canvas.drawText(itemDisplay, 52f, rowY + 28f, valuePaint)
        canvas.drawText("${orcamento.qtd}x", 332f, rowY + 28f, valuePaint)
        canvas.drawText(CurrencyFormatter.format(unitCliente, moeda), 395f, rowY + 28f, valuePaint)
        canvas.drawText(CurrencyFormatter.format(orcamento.valor, moeda), 480f, rowY + 28f, boldValuePaint)

        // Valor Total
        val totalBoxY = rowY + 76f
        canvas.drawRect(290f, totalBoxY, 555f, totalBoxY + 56f, cardBgPaint)
        canvas.drawRect(290f, totalBoxY, 555f, totalBoxY + 56f, borderPaint)
        canvas.drawText(context.getString(R.string.pdf_grand_total), 306f, totalBoxY + 34f, labelPaint)
        val totalStr = CurrencyFormatter.format(orcamento.valor, moeda)
        val totalW = totalPaint.measureText(totalStr)
        canvas.drawText(totalStr, 540f - totalW, totalBoxY + 36f, totalPaint)

        // Rodapé / Observações
        if (storeFooter.isNotBlank()) {
            val footerY = totalBoxY + 95f
            canvas.drawText(context.getString(R.string.pdf_notes_title), 40f, footerY, labelPaint)
            val lines = storeFooter.lines().take(5)
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, 40f, footerY + 22f + (idx * 18f), valuePaint)
            }
        }

        document.finishPage(page)

        val outFile = File(context.cacheDir, "orcamento_${orcamento.id}.pdf")
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile
    }
}
