package com.keuangan.bulanan.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.keuangan.bulanan.BuildConfig
import com.keuangan.bulanan.data.model.PurchasePlanDto
import com.keuangan.bulanan.data.model.SummaryResponse
import com.keuangan.bulanan.data.model.TransactionDto
import com.keuangan.bulanan.data.model.UserDto
import com.keuangan.bulanan.viewmodel.formatRupiah
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max

object LocalExportService {

    fun exportPdf(
        context: Context,
        user: UserDto,
        month: String,
        summary: SummaryResponse,
        transactions: List<TransactionDto>,
        plans: List<PurchasePlanDto>
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "slip_finansialku_${month}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val bannerPaint = Paint().apply { color = Color.parseColor("#1E3A8A") }
        val incomeHeaderPaint = Paint().apply { color = Color.parseColor("#166534") }
        val expenseHeaderPaint = Paint().apply { color = Color.parseColor("#991B1B") }
        val boxBorderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val netBoxPaint = Paint().apply { color = Color.parseColor("#EFF6FF") }

        val whiteTitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSubPaint = Paint().apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 10f
        }
        val sectionTitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelBoldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 9.5f
        }
        val rightBodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val rightBoldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        // Top Payslip Banner
        canvas.drawRect(32f, 32f, pageWidth - 32f, 84f, bannerPaint)
        canvas.drawText("FINANSIALKU - SLIP LAPORAN KEUANGAN", 44f, 56f, whiteTitlePaint)
        canvas.drawText("Periode: $month   |   Versi ${BuildConfig.VERSION_NAME}", 44f, 73f, whiteSubPaint)

        // User Info Box
        canvas.drawRect(32f, 92f, pageWidth - 32f, 134f, boxBorderPaint)
        canvas.drawText("Nama   : ${user.name}", 44f, 109f, labelBoldPaint)
        canvas.drawText("Email  : ${user.email}", 44f, 124f, bodyPaint)
        canvas.drawText("Saldo Keseluruhan: ${formatRupiah(summary.totalBalance)}", pageWidth - 44f, 117f, rightBoldPaint)

        val incomes = transactions.filter { it.type == "income" }
        val expenses = transactions.filter { it.type == "expense" }

        val leftX = 32f
        val leftRightX = 290f
        val rightX = 305f
        val rightRightX = 563f

        var y = 148f

        fun drawColumnHeaders(topY: Float) {
            canvas.drawRect(leftX, topY, leftRightX, topY + 22f, incomeHeaderPaint)
            canvas.drawText("A. PEMASUKAN (PENDAPATAN)", leftX + 8f, topY + 15f, sectionTitlePaint)

            canvas.drawRect(rightX, topY, rightRightX, topY + 22f, expenseHeaderPaint)
            canvas.drawText("B. PENGELUARAN (BIAYA)", rightX + 8f, topY + 15f, sectionTitlePaint)
        }

        drawColumnHeaders(y)
        y += 34f

        val maxRows = max(max(incomes.size, expenses.size), 1)
        for (i in 0 until maxRows) {
            if (y > pageHeight - 130f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 40f
                drawColumnHeaders(y)
                y += 34f
            }

            if (i < incomes.size) {
                val inc = incomes[i]
                canvas.drawText("${inc.txDate.takeLast(5)} ${inc.title.take(20)}", leftX + 6f, y, bodyPaint)
                canvas.drawText(formatRupiah(inc.amount), leftRightX - 6f, y, rightBodyPaint)
            } else if (i == 0 && incomes.isEmpty()) {
                canvas.drawText("- Tidak ada pemasukan -", leftX + 6f, y, bodyPaint)
            }

            if (i < expenses.size) {
                val exp = expenses[i]
                canvas.drawText("${exp.txDate.takeLast(5)} ${exp.title.take(20)}", rightX + 6f, y, bodyPaint)
                canvas.drawText(formatRupiah(exp.amount), rightRightX - 6f, y, rightBodyPaint)
            } else if (i == 0 && expenses.isEmpty()) {
                canvas.drawText("- Tidak ada pengeluaran -", rightX + 6f, y, bodyPaint)
            }

            y += 16f
        }

        // Subtotals row like a payslip
        y += 4f
        canvas.drawLine(leftX, y, leftRightX, y, boxBorderPaint)
        canvas.drawLine(rightX, y, rightRightX, y, boxBorderPaint)
        y += 15f

        canvas.drawText("TOTAL PEMASUKAN", leftX + 6f, y, labelBoldPaint)
        canvas.drawText(formatRupiah(summary.monthIncome), leftRightX - 6f, y, rightBoldPaint)

        canvas.drawText("TOTAL PENGELUARAN", rightX + 6f, y, labelBoldPaint)
        canvas.drawText(formatRupiah(summary.monthExpense), rightRightX - 6f, y, rightBoldPaint)

        // Net Cashflow Summary Box
        y += 18f
        if (y > pageHeight - 110f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = 40f
        }

        canvas.drawRect(32f, y, pageWidth - 32f, y + 40f, netBoxPaint)
        canvas.drawRect(32f, y, pageWidth - 32f, y + 40f, boxBorderPaint)
        canvas.drawText("PENERIMAAN BERSIH BULAN $month (Pemasukan - Pengeluaran)", 44f, y + 16f, labelBoldPaint)
        canvas.drawText(formatRupiah(summary.monthNet), pageWidth - 44f, y + 16f, rightBoldPaint)
        canvas.drawText("Saldo Akhir Keseluruhan: ${formatRupiah(summary.totalBalance)}", 44f, y + 32f, bodyPaint)

        // Purchase Planning Section
        y += 58f
        if (y > pageHeight - 80f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = 40f
        }
        canvas.drawText("C. PLANNING PEMBELIAN ($month)", 32f, y, labelBoldPaint)
        y += 16f
        if (plans.isEmpty()) {
            canvas.drawText("- Belum ada planning pembelian bulan ini -", 36f, y, bodyPaint)
        } else {
            plans.forEach { p ->
                if (y > pageHeight - 40f) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 40f
                }
                canvas.drawText("• ${p.itemName.take(36)} (${p.priority} / ${p.status})", 36f, y, bodyPaint)
                canvas.drawText(formatRupiah(p.estimatedPrice), pageWidth - 36f, y, rightBodyPaint)
                y += 15f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun exportExcel(
        context: Context,
        user: UserDto,
        month: String,
        summary: SummaryResponse,
        transactions: List<TransactionDto>,
        plans: List<PurchasePlanDto>
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "finansialku_${month}.xlsx")

        val sheet1Rows = listOf(
            listOf("Finansialku - Laporan Keuangan Bulanan", month),
            listOf("Pengguna", "${user.name} (${user.email})"),
            listOf("Keterangan", "Nilai (Rp)"),
            listOf("Saldo Keseluruhan", summary.totalBalance),
            listOf("Total Pemasukan ($month)", summary.monthIncome),
            listOf("Total Pengeluaran ($month)", summary.monthExpense),
            listOf("Arus Kas Bersih ($month)", summary.monthNet),
            listOf("Total Planning ($month)", summary.plannedTotal)
        )

        val sheet2Rows = mutableListOf<List<Any>>(
            listOf("Tanggal", "Tipe", "Judul", "Kategori", "Nominal (Rp)", "Catatan")
        )
        transactions.forEach { tx ->
            sheet2Rows.add(
                listOf(
                    tx.txDate,
                    if (tx.type == "income") "Pemasukan" else "Pengeluaran",
                    tx.title,
                    tx.category,
                    tx.amount,
                    tx.notes
                )
            )
        }

        val sheet3Rows = mutableListOf<List<Any>>(
            listOf("Barang", "Estimasi Harga (Rp)", "Bulan Target", "Prioritas", "Status", "Catatan")
        )
        plans.forEach { p ->
            sheet3Rows.add(
                listOf(p.itemName, p.estimatedPrice, p.targetMonth, p.priority, p.status, p.notes)
            )
        }

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            writeZipEntry(
                zip, "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            )
            writeZipEntry(
                zip, "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            writeZipEntry(
                zip, "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Ringkasan" sheetId="1" r:id="rId1"/>
    <sheet name="Transaksi" sheetId="2" r:id="rId2"/>
    <sheet name="Planning" sheetId="3" r:id="rId3"/>
  </sheets>
</workbook>"""
            )
            writeZipEntry(
                zip, "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
</Relationships>"""
            )
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildSheetXml(sheet1Rows))
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", buildSheetXml(sheet2Rows))
            writeZipEntry(zip, "xl/worksheets/sheet3.xml", buildSheetXml(sheet3Rows))
        }

        return file
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildSheetXml(rows: List<List<Any>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cellVal ->
                val colRef = ('A' + cIdx).toString() + rNum
                when (cellVal) {
                    is Number -> sb.append("""<c r="$colRef" t="n"><v>$cellVal</v></c>""")
                    else -> {
                        val escaped = cellVal.toString()
                            .replace("&", "&amp;")
                            .replace("<", "&lt;")
                            .replace(">", "&gt;")
                        sb.append("""<c r="$colRef" t="inlineStr"><is><t>$escaped</t></is></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }
}
