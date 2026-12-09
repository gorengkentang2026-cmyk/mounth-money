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
        val file = File(exportDir, "laporan_finansialku_${month}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val leftM = 30f
        val rightM = pageWidth - 30f
        val contentW = rightM - leftM
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 30f

        val darkBanner = Paint().apply { color = Color.parseColor("#0F172A") }
        val accentStripe = Paint().apply { color = Color.parseColor("#0284C7") }
        val cardBg = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val zebraBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val incomeHdr = Paint().apply { color = Color.parseColor("#166534") }
        val expenseHdr = Paint().apply { color = Color.parseColor("#991B1B") }
        val catHdr = Paint().apply { color = Color.parseColor("#1E293B") }
        val planHdr = Paint().apply { color = Color.parseColor("#334155") }
        val greenBar = Paint().apply { color = Color.parseColor("#16A34A") }
        val redBar = Paint().apply { color = Color.parseColor("#DC2626") }
        val trackBar = Paint().apply { color = Color.parseColor("#E2E8F0") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        val whiteTitle = Paint().apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val whiteSub = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val hdrWhite = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val hdrWhiteRight = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val boldDark = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val boldDarkRight = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 9f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val bodyRight = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 9f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        fun drawFooter() {
            canvas.drawText(
                "Finansialku v${BuildConfig.VERSION_NAME} • Halaman $pageNum",
                leftM,
                pageHeight - 18f,
                mutedPaint
            )
        }

        fun newPage() {
            drawFooter()
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = 32f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 36f) newPage()
        }

        // 1. Modern Header Banner
        canvas.drawRect(leftM, y, rightM, y + 58f, darkBanner)
        canvas.drawRect(leftM, y + 54f, rightM, y + 58f, accentStripe)
        canvas.drawText("FINANSIALKU — LAPORAN KEUANGAN RINCI", leftM + 14f, y + 24f, whiteTitle)
        canvas.drawText("Periode: $month   |   ${user.name} (${user.email})", leftM + 14f, y + 42f, whiteSub)
        y += 68f

        // 2. 4 KPI Summary Cards
        val gap = 8f
        val cardW = (contentW - gap * 3f) / 4f
        val kpis = listOf(
            Triple("Saldo Total", formatRupiah(summary.totalBalance), "#0F172A"),
            Triple("Pemasukan", formatRupiah(summary.monthIncome), "#166534"),
            Triple("Pengeluaran", formatRupiah(summary.monthExpense), "#991B1B"),
            Triple("Arus Kas Bersih", formatRupiah(summary.monthNet), if (summary.monthNet >= 0) "#0284C7" else "#DC2626")
        )
        kpis.forEachIndexed { idx, (lbl, valStr, colorHex) ->
            val cx = leftM + idx * (cardW + gap)
            canvas.drawRect(cx, y, cx + cardW, y + 44f, cardBg)
            canvas.drawRect(cx, y, cx + cardW, y + 44f, borderPaint)
            canvas.drawText(lbl, cx + 8f, y + 15f, mutedPaint)
            val valPaint = Paint().apply {
                color = Color.parseColor(colorHex)
                textSize = 10f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText(valStr, cx + 8f, y + 33f, valPaint)
        }
        y += 52f

        // Ratio Progress Bar
        val ratio = if (summary.monthIncome > 0) (summary.monthExpense / summary.monthIncome).toFloat().coerceIn(0f, 1f) else 0f
        val ratioPct = (ratio * 100f).toInt()
        canvas.drawText("Rasio Pengeluaran terhadap Pemasukan: $ratioPct%", leftM, y + 10f, boldDark)
        y += 15f
        canvas.drawRect(leftM, y, rightM, y + 8f, trackBar)
        if (ratio > 0f) {
            canvas.drawRect(leftM, y, leftM + contentW * ratio, y + 8f, if (ratio <= 0.75f) greenBar else redBar)
        }
        y += 20f

        // Column X positions: No | Tanggal | Kategori | Keterangan | Nominal
        val colNo = leftM + 6f
        val colDate = leftM + 32f
        val colCat = leftM + 96f
        val colDesc = leftM + 210f
        val colAmtRight = rightM - 8f

        fun drawTxTable(sectionTitle: String, headerPaint: Paint, rows: List<TransactionDto>, subtotal: Double, subtotalLabel: String) {
            ensureSpace(58f)
            // Section Title Bar
            canvas.drawRect(leftM, y, rightM, y + 22f, headerPaint)
            canvas.drawText(sectionTitle, leftM + 10f, y + 15f, hdrWhite)
            y += 22f

            // Column Header Bar
            fun drawColHeaders() {
                canvas.drawRect(leftM, y, rightM, y + 20f, catHdr)
                canvas.drawText("No", colNo, y + 13.5f, hdrWhite)
                canvas.drawText("Tanggal", colDate, y + 13.5f, hdrWhite)
                canvas.drawText("Kategori", colCat, y + 13.5f, hdrWhite)
                canvas.drawText("Keterangan", colDesc, y + 13.5f, hdrWhite)
                canvas.drawText("Nominal", colAmtRight, y + 13.5f, hdrWhiteRight)
                y += 20f
            }
            drawColHeaders()

            if (rows.isEmpty()) {
                canvas.drawRect(leftM, y, rightM, y + 20f, borderPaint)
                canvas.drawText("Belum ada data pada periode ini.", colDate, y + 13.5f, mutedPaint)
                y += 20f
            } else {
                rows.forEachIndexed { idx, tx ->
                    if (y + 20f > pageHeight - 40f) {
                        newPage()
                        drawColHeaders()
                    }
                    if (idx % 2 == 1) canvas.drawRect(leftM, y, rightM, y + 19f, zebraBg)
                    canvas.drawRect(leftM, y, rightM, y + 19f, borderPaint)
                    canvas.drawText("${idx + 1}", colNo, y + 13f, bodyPaint)
                    canvas.drawText(tx.txDate, colDate, y + 13f, bodyPaint)
                    canvas.drawText(tx.category.take(19), colCat, y + 13f, bodyPaint)
                    canvas.drawText(tx.title.take(30), colDesc, y + 13f, bodyPaint)
                    canvas.drawText(formatRupiah(tx.amount), colAmtRight, y + 13f, bodyRight)
                    y += 19f
                }
            }

            ensureSpace(24f)
            canvas.drawRect(leftM, y, rightM, y + 22f, cardBg)
            canvas.drawRect(leftM, y, rightM, y + 22f, borderPaint)
            canvas.drawText(subtotalLabel, colCat, y + 15f, boldDark)
            canvas.drawText(formatRupiah(subtotal), colAmtRight, y + 15f, boldDarkRight)
            y += 32f
        }

        val incomes = transactions.filter { it.type == "income" }
        val expenses = transactions.filter { it.type == "expense" }

        // A. PEMASUKAN (Atas)
        drawTxTable("A. RINCIAN PEMASUKAN (${incomes.size} transaksi)", incomeHdr, incomes, summary.monthIncome, "TOTAL PEMASUKAN")

        // B. PENGELUARAN (Bawah)
        drawTxTable("B. RINCIAN PENGELUARAN (${expenses.size} transaksi)", expenseHdr, expenses, summary.monthExpense, "TOTAL PENGELUARAN")

        // C. REKAP PER KATEGORI
        val catGroups = transactions.groupBy { it.type to it.category }
            .entries.sortedByDescending { e -> e.value.sumOf { it.amount } }
        if (catGroups.isNotEmpty()) {
            ensureSpace(50f)
            canvas.drawRect(leftM, y, rightM, y + 22f, catHdr)
            canvas.drawText("C. REKAP PER KATEGORI", leftM + 10f, y + 15f, hdrWhite)
            y += 22f
            catGroups.forEachIndexed { idx, (key, list) ->
                if (y + 19f > pageHeight - 40f) newPage()
                if (idx % 2 == 1) canvas.drawRect(leftM, y, rightM, y + 19f, zebraBg)
                canvas.drawRect(leftM, y, rightM, y + 19f, borderPaint)
                val (t, cat) = key
                val sumCat = list.sumOf { it.amount }
                val base = if (t == "income") summary.monthIncome else summary.monthExpense
                val pct = if (base > 0) ((sumCat / base) * 100.0).toInt() else 0
                canvas.drawText(if (t == "income") "Pemasukan" else "Pengeluaran", colNo, y + 13f, bodyPaint)
                canvas.drawText(cat.take(26), colCat, y + 13f, bodyPaint)
                canvas.drawText("${list.size} trx ($pct%)", colDesc + 40f, y + 13f, bodyPaint)
                canvas.drawText(formatRupiah(sumCat), colAmtRight, y + 13f, bodyRight)
                y += 19f
            }
            y += 14f
        }

        // D. PLANNING PEMBELIAN
        ensureSpace(46f)
        canvas.drawRect(leftM, y, rightM, y + 22f, planHdr)
        canvas.drawText("D. PLANNING PEMBELIAN (${plans.size} item)", leftM + 10f, y + 15f, hdrWhite)
        y += 22f
        if (plans.isEmpty()) {
            canvas.drawRect(leftM, y, rightM, y + 20f, borderPaint)
            canvas.drawText("Belum ada planning pembelian pada periode ini.", colNo, y + 13.5f, mutedPaint)
            y += 20f
        } else {
            plans.forEachIndexed { idx, p ->
                if (y + 19f > pageHeight - 40f) newPage()
                if (idx % 2 == 1) canvas.drawRect(leftM, y, rightM, y + 19f, zebraBg)
                canvas.drawRect(leftM, y, rightM, y + 19f, borderPaint)
                val st = if (p.status == "purchased") "Sudah Dibeli" else "Menunggu"
                canvas.drawText("${idx + 1}", colNo, y + 13f, bodyPaint)
                canvas.drawText(p.itemName.take(26), colDate, y + 13f, bodyPaint)
                canvas.drawText("Prioritas: ${p.priority}", colCat + 40f, y + 13f, bodyPaint)
                canvas.drawText(st, colDesc + 65f, y + 13f, bodyPaint)
                canvas.drawText(formatRupiah(p.estimatedPrice), colAmtRight, y + 13f, bodyRight)
                y += 19f
            }
        }

        drawFooter()
        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    private data class ExcelCell(val value: Any, val style: Int = 0)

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

        val incomes = transactions.filter { it.type == "income" }
        val expenses = transactions.filter { it.type == "expense" }
        val ratioPct = if (summary.monthIncome > 0) (summary.monthExpense / summary.monthIncome) * 100.0 else 0.0
        val activeDays = expenses.map { it.txDate }.distinct().size.coerceAtLeast(1)
        val avgDaily = summary.monthExpense / activeDays
        val waitingPlans = plans.filter { it.status != "purchased" }
        val boughtPlans = plans.filter { it.status == "purchased" }

        // Sheet 1: Ringkasan Eksekutif
        val sheet1Rows = listOf(
            listOf(ExcelCell("FINANSIALKU - LAPORAN KEUANGAN LENGKAP", 1), ExcelCell("", 1), ExcelCell("", 1)),
            listOf(ExcelCell("Periode: $month", 0), ExcelCell("Pengguna: ${user.name} (${user.email})", 0), ExcelCell("", 0)),
            listOf(ExcelCell("", 0)),
            listOf(ExcelCell("Indikator Keuangan", 2), ExcelCell("Nilai / Nominal (Rp)", 2), ExcelCell("Keterangan", 2)),
            listOf(ExcelCell("Saldo Keseluruhan", 8), ExcelCell(summary.totalBalance, 6), ExcelCell("Akumulasi seluruh periode", 7)),
            listOf(ExcelCell("Total Pemasukan ($month)", 7), ExcelCell(summary.monthIncome, 5), ExcelCell("${incomes.size} transaksi masuk", 7)),
            listOf(ExcelCell("Total Pengeluaran ($month)", 7), ExcelCell(summary.monthExpense, 5), ExcelCell("${expenses.size} transaksi keluar", 7)),
            listOf(ExcelCell("Arus Kas Bersih ($month)", 8), ExcelCell(summary.monthNet, 6), ExcelCell(if (summary.monthNet >= 0) "Surplus" else "Defisit", 7)),
            listOf(ExcelCell("Rasio Pengeluaran (%)", 7), ExcelCell("${"%.1f".format(ratioPct)}%", 7), ExcelCell(if (ratioPct <= 75) "Sehat / Hemat" else "Perlu Kontrol", 7)),
            listOf(ExcelCell("Rata-rata Pengeluaran / Hari Aktif", 7), ExcelCell(avgDaily, 5), ExcelCell("$activeDays hari tercatat keluar", 7)),
            listOf(ExcelCell("Planning Menunggu", 7), ExcelCell(waitingPlans.sumOf { it.estimatedPrice }, 5), ExcelCell("${waitingPlans.size} item menunggu", 7)),
            listOf(ExcelCell("Planning Sudah Dibeli", 7), ExcelCell(boughtPlans.sumOf { it.estimatedPrice }, 5), ExcelCell("${boughtPlans.size} item terealisasi", 7))
        )

        // Sheet 2: Pemasukan & Pengeluaran (Dipisah Rinci)
        val sheet2Rows = mutableListOf<List<ExcelCell>>()
        sheet2Rows.add(listOf(ExcelCell("A. RINCIAN PEMASUKAN (PENDAPATAN)", 3), ExcelCell("", 3), ExcelCell("", 3), ExcelCell("", 3), ExcelCell("", 3), ExcelCell("", 3)))
        sheet2Rows.add(listOf(ExcelCell("No", 3), ExcelCell("Tanggal", 3), ExcelCell("Kategori", 3), ExcelCell("Keterangan / Judul", 3), ExcelCell("Nominal (Rp)", 3), ExcelCell("Catatan", 3)))
        if (incomes.isEmpty()) {
            sheet2Rows.add(listOf(ExcelCell("-", 7), ExcelCell("-", 7), ExcelCell("-", 7), ExcelCell("Belum ada pemasukan pada periode ini", 7), ExcelCell(0, 5), ExcelCell("", 7)))
        } else {
            incomes.forEachIndexed { idx, tx ->
                sheet2Rows.add(listOf(ExcelCell(idx + 1, 7), ExcelCell(tx.txDate, 7), ExcelCell(tx.category, 7), ExcelCell(tx.title, 7), ExcelCell(tx.amount, 5), ExcelCell(tx.notes, 7)))
            }
        }
        sheet2Rows.add(listOf(ExcelCell("", 8), ExcelCell("", 8), ExcelCell("", 8), ExcelCell("TOTAL PEMASUKAN", 8), ExcelCell(summary.monthIncome, 6), ExcelCell("", 8)))
        sheet2Rows.add(listOf(ExcelCell("", 0)))

        sheet2Rows.add(listOf(ExcelCell("B. RINCIAN PENGELUARAN (BIAYA)", 4), ExcelCell("", 4), ExcelCell("", 4), ExcelCell("", 4), ExcelCell("", 4), ExcelCell("", 4)))
        sheet2Rows.add(listOf(ExcelCell("No", 4), ExcelCell("Tanggal", 4), ExcelCell("Kategori", 4), ExcelCell("Keterangan / Judul", 4), ExcelCell("Nominal (Rp)", 4), ExcelCell("Catatan", 4)))
        if (expenses.isEmpty()) {
            sheet2Rows.add(listOf(ExcelCell("-", 7), ExcelCell("-", 7), ExcelCell("-", 7), ExcelCell("Belum ada pengeluaran pada periode ini", 7), ExcelCell(0, 5), ExcelCell("", 7)))
        } else {
            expenses.forEachIndexed { idx, tx ->
                sheet2Rows.add(listOf(ExcelCell(idx + 1, 7), ExcelCell(tx.txDate, 7), ExcelCell(tx.category, 7), ExcelCell(tx.title, 7), ExcelCell(tx.amount, 5), ExcelCell(tx.notes, 7)))
            }
        }
        sheet2Rows.add(listOf(ExcelCell("", 8), ExcelCell("", 8), ExcelCell("", 8), ExcelCell("TOTAL PENGELUARAN", 8), ExcelCell(summary.monthExpense, 6), ExcelCell("", 8)))
        sheet2Rows.add(listOf(ExcelCell("", 0)))
        sheet2Rows.add(listOf(ExcelCell("", 8), ExcelCell("", 8), ExcelCell("", 8), ExcelCell("SELISIH BERSIH (MASUK - KELUAR)", 8), ExcelCell(summary.monthNet, 6), ExcelCell("", 8)))

        // Sheet 3: Rekap Kategori
        val sheet3Rows = mutableListOf<List<ExcelCell>>()
        sheet3Rows.add(listOf(ExcelCell("REKAP TRANSAKSI PER KATEGORI ($month)", 1), ExcelCell("", 1), ExcelCell("", 1), ExcelCell("", 1), ExcelCell("", 1)))
        sheet3Rows.add(listOf(ExcelCell("Tipe", 2), ExcelCell("Kategori", 2), ExcelCell("Jumlah Transaksi", 2), ExcelCell("Total Nominal (Rp)", 2), ExcelCell("Porsi (%)", 2)))
        val catGroups = transactions.groupBy { it.type to it.category }
            .entries.sortedByDescending { e -> e.value.sumOf { it.amount } }
        if (catGroups.isEmpty()) {
            sheet3Rows.add(listOf(ExcelCell("-", 7), ExcelCell("Belum ada transaksi pada periode ini", 7), ExcelCell(0, 7), ExcelCell(0, 5), ExcelCell("0%", 7)))
        } else {
            catGroups.forEach { (key, list) ->
                val (t, cat) = key
                val sumCat = list.sumOf { it.amount }
                val base = if (t == "income") summary.monthIncome else summary.monthExpense
                val pct = if (base > 0) (sumCat / base) * 100.0 else 0.0
                sheet3Rows.add(
                    listOf(
                        ExcelCell(if (t == "income") "Pemasukan" else "Pengeluaran", 7),
                        ExcelCell(cat, 7),
                        ExcelCell(list.size, 7),
                        ExcelCell(sumCat, 5),
                        ExcelCell("${"%.1f".format(pct)}%", 7)
                    )
                )
            }
        }

        // Sheet 4: Planning Pembelian
        val sheet4Rows = mutableListOf<List<ExcelCell>>()
        sheet4Rows.add(listOf(ExcelCell("DAFTAR PLANNING PEMBELIAN", 1), ExcelCell("", 1), ExcelCell("", 1), ExcelCell("", 1), ExcelCell("", 1), ExcelCell("", 1)))
        sheet4Rows.add(listOf(ExcelCell("No", 2), ExcelCell("Nama Barang", 2), ExcelCell("Estimasi Harga (Rp)", 2), ExcelCell("Bulan Target", 2), ExcelCell("Prioritas", 2), ExcelCell("Status", 2)))
        if (plans.isEmpty()) {
            sheet4Rows.add(listOf(ExcelCell("-", 7), ExcelCell("Belum ada planning pembelian", 7), ExcelCell(0, 5), ExcelCell("-", 7), ExcelCell("-", 7), ExcelCell("-", 7)))
        } else {
            plans.forEachIndexed { idx, p ->
                val prio = when (p.priority) { "high" -> "Tinggi"; "low" -> "Rendah"; else -> "Sedang" }
                val st = if (p.status == "purchased") "Sudah Dibeli" else "Menunggu"
                sheet4Rows.add(listOf(ExcelCell(idx + 1, 7), ExcelCell(p.itemName, 7), ExcelCell(p.estimatedPrice, 5), ExcelCell(p.targetMonth, 7), ExcelCell(prio, 7), ExcelCell(st, 7)))
            }
        }
        sheet4Rows.add(listOf(ExcelCell("", 8), ExcelCell("TOTAL MENUNGGU", 8), ExcelCell(waitingPlans.sumOf { it.estimatedPrice }, 6), ExcelCell("", 8), ExcelCell("", 8), ExcelCell("${waitingPlans.size} item", 8)))
        sheet4Rows.add(listOf(ExcelCell("", 8), ExcelCell("TOTAL SUDAH DIBELI", 8), ExcelCell(boughtPlans.sumOf { it.estimatedPrice }, 6), ExcelCell("", 8), ExcelCell("", 8), ExcelCell("${boughtPlans.size} item", 8)))

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            writeZipEntry(
                zip, "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet4.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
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
    <sheet name="Masuk &amp; Keluar" sheetId="2" r:id="rId2"/>
    <sheet name="Rekap Kategori" sheetId="3" r:id="rId3"/>
    <sheet name="Planning" sheetId="4" r:id="rId4"/>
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
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet4.xml"/>
  <Relationship Id="rId5" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )
            writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildStyledSheetXml(sheet1Rows, listOf(36, 24, 28)))
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", buildStyledSheetXml(sheet2Rows, listOf(6, 14, 28, 22, 18, 24)))
            writeZipEntry(zip, "xl/worksheets/sheet3.xml", buildStyledSheetXml(sheet3Rows, listOf(14, 26, 18, 20, 14)))
            writeZipEntry(zip, "xl/worksheets/sheet4.xml", buildStyledSheetXml(sheet4Rows, listOf(6, 28, 20, 14, 14, 16)))
        }

        return file
    }

    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="11"/><name val="Times New Roman"/></font>
    <font><b/><sz val="13"/><color rgb="FF1E3A8A"/><name val="Times New Roman"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Times New Roman"/></font>
    <font><b/><sz val="11"/><color rgb="FF0F172A"/><name val="Times New Roman"/></font>
  </fonts>
  <fills count="6">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1E3A8A"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF166534"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF991B1B"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border><left style="thin"><color rgb="FFCBD5E1"/></left><right style="thin"><color rgb="FFCBD5E1"/></right><top style="thin"><color rgb="FFCBD5E1"/></top><bottom style="thin"><color rgb="FFCBD5E1"/></bottom></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="9">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="3" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="3" fontId="3" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildStyledSheetXml(rows: List<List<ExcelCell>>, colWidths: List<Int>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>""")
        colWidths.forEachIndexed { idx, w ->
            val colIdx = idx + 1
            sb.append("""<col min="$colIdx" max="$colIdx" width="$w" customWidth="1"/>""")
        }
        sb.append("""</cols><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum" ht="22" customHeight="1">""")
            row.forEachIndexed { cIdx, cell ->
                val colRef = ('A' + cIdx).toString() + rNum
                val v = cell.value
                val s = cell.style
                when (v) {
                    is Number -> sb.append("""<c r="$colRef" s="$s" t="n"><v>$v</v></c>""")
                    else -> {
                        val escaped = v.toString()
                            .replace("&", "&amp;")
                            .replace("<", "&lt;")
                            .replace(">", "&gt;")
                        sb.append("""<c r="$colRef" s="$s" t="inlineStr"><is><t>$escaped</t></is></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }
}
