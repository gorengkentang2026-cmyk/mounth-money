package com.keuangan.bulanan.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.keuangan.bulanan.data.model.PurchasePlanDto
import com.keuangan.bulanan.data.model.SummaryResponse
import com.keuangan.bulanan.data.model.TransactionDto
import com.keuangan.bulanan.data.model.UserDto
import com.keuangan.bulanan.viewmodel.formatRupiah
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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
        val file = File(exportDir, "laporan_keuangan_${month}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E3A8A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var y = 48f
        fun ensureSpace(needed: Float = 24f) {
            if (y + needed > pageHeight - 40) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        canvas.drawText("Laporan Keuangan Bulanan ($month)", 36f, y, titlePaint)
        y += 20f
        canvas.drawText("Pengguna: ${user.name} (${user.email})", 36f, y, bodyPaint)
        y += 24f

        canvas.drawText("Ringkasan Keuangan", 36f, y, headerPaint)
        y += 16f
        listOf(
            "Saldo Keseluruhan: ${formatRupiah(summary.totalBalance)}",
            "Total Pemasukan ($month): ${formatRupiah(summary.monthIncome)}",
            "Total Pengeluaran ($month): ${formatRupiah(summary.monthExpense)}",
            "Arus Kas Bersih ($month): ${formatRupiah(summary.monthNet)}",
            "Total Planning ($month): ${formatRupiah(summary.plannedTotal)}"
        ).forEach { line ->
            canvas.drawText(line, 40f, y, bodyPaint)
            y += 15f
        }

        y += 12f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 20f

        canvas.drawText("Daftar Transaksi", 36f, y, headerPaint)
        y += 16f
        if (transactions.isEmpty()) {
            canvas.drawText("Belum ada transaksi bulan ini.", 40f, y, bodyPaint)
            y += 16f
        } else {
            transactions.forEach { tx ->
                ensureSpace(18f)
                val tipe = if (tx.type == "income") "Masuk" else "Keluar"
                val line = "${tx.txDate} | $tipe | ${tx.title.take(26)} | ${tx.category} | ${formatRupiah(tx.amount)}"
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 15f
            }
        }

        y += 12f
        ensureSpace(40f)
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 20f

        canvas.drawText("Planning Pembelian", 36f, y, headerPaint)
        y += 16f
        if (plans.isEmpty()) {
            canvas.drawText("Belum ada planning pembelian bulan ini.", 40f, y, bodyPaint)
        } else {
            plans.forEach { p ->
                ensureSpace(18f)
                val line = "${p.itemName.take(30)} | ${formatRupiah(p.estimatedPrice)} | Prioritas: ${p.priority} | ${p.status}"
                canvas.drawText(line, 40f, y, bodyPaint)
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
        val file = File(exportDir, "laporan_keuangan_${month}.xlsx")

        val sheet1Rows = listOf(
            listOf("Laporan Keuangan Bulanan", month),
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
