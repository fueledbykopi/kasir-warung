package com.kasirwarung.pos.service

import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import com.kasirwarung.pos.util.FormatUtils
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generator file Microsoft Excel asli (.xlsx / OpenXML) tanpa library eksternal berat.
 * Menghasilkan 4 sheet rapi: Ringkasan, Riwayat Transaksi, Daftar Produk, dan Buku Kasbon.
 * Kompatibel dengan Microsoft Excel, WPS Office, Google Sheets, dan LibreOffice.
 */
object ExcelWorkbookWriter {

    private sealed interface CellValue {
        data class Text(val value: String, val bold: Boolean = false) : CellValue
        data class Number(val value: Long, val currencyFormat: Boolean = false, val bold: Boolean = false) : CellValue
    }

    private data class SheetSpec(
        val name: String,
        val columnWidths: List<Double>,
        val rows: List<List<CellValue>>
    )

    fun writeWorkbook(
        outputStream: OutputStream,
        store: StoreProfile,
        products: List<ProductEntity>,
        transactions: List<TransactionWithItems>,
        kasbonList: List<KasbonEntity>,
        generatedAtMillis: Long = System.currentTimeMillis()
    ) {
        val totalRevenue = transactions.sumOf { it.transaction.totalAmount }
        val totalCost = transactions.sumOf { it.transaction.totalCost }
        val totalProfit = totalRevenue - totalCost
        val activeDebt = kasbonList.filter { !it.isSettled }.sumOf { it.remainingDebt }
        val totalStockValue = products.sumOf { it.capitalPrice * it.stock.toLong() }

        val summarySheet = SheetSpec(
            name = "Ringkasan",
            columnWidths = listOf(28.0, 32.0),
            rows = listOf(
                listOf(CellValue.Text("LAPORAN USAHA - ${store.name}", bold = true), CellValue.Text("")),
                listOf(CellValue.Text("Tanggal Export"), CellValue.Text(FormatUtils.formatReceiptDateTime(generatedAtMillis))),
                listOf(CellValue.Text("Alamat"), CellValue.Text(store.address)),
                listOf(CellValue.Text("No. HP / WA"), CellValue.Text(store.phone)),
                listOf(CellValue.Text(""), CellValue.Text("")),
                listOf(CellValue.Text("METRIK", bold = true), CellValue.Text("NILAI", bold = true)),
                listOf(CellValue.Text("Total Transaksi"), CellValue.Number(transactions.size.toLong())),
                listOf(CellValue.Text("Total Omzet (Rp)"), CellValue.Number(totalRevenue, currencyFormat = true, bold = true)),
                listOf(CellValue.Text("Total Modal Terjual (Rp)"), CellValue.Number(totalCost, currencyFormat = true)),
                listOf(CellValue.Text("Estimasi Untung (Rp)"), CellValue.Number(totalProfit, currencyFormat = true, bold = true)),
                listOf(CellValue.Text("Total Kasbon Aktif (Rp)"), CellValue.Number(activeDebt, currencyFormat = true)),
                listOf(CellValue.Text("Jumlah Jenis Produk"), CellValue.Number(products.size.toLong())),
                listOf(CellValue.Text("Nilai Aset Stok Modal (Rp)"), CellValue.Number(totalStockValue, currencyFormat = true))
            )
        )

        val txRows = mutableListOf<List<CellValue>>(
            listOf(
                CellValue.Text("No Struk", bold = true),
                CellValue.Text("Tanggal", bold = true),
                CellValue.Text("Metode", bold = true),
                CellValue.Text("Pelanggan", bold = true),
                CellValue.Text("Total Belanja (Rp)", bold = true),
                CellValue.Text("Modal (Rp)", bold = true),
                CellValue.Text("Untung (Rp)", bold = true),
                CellValue.Text("Dibayar (Rp)", bold = true),
                CellValue.Text("Kembalian (Rp)", bold = true),
                CellValue.Text("Detail Barang", bold = true)
            )
        )
        transactions.forEach { txWithItems ->
            val tx = txWithItems.transaction
            val detail = txWithItems.items.joinToString("; ") {
                "${it.productName} (${it.quantity}x ${FormatUtils.formatNumber(it.sellingPrice)})"
            }
            txRows.add(
                listOf(
                    CellValue.Text(tx.receiptNumber),
                    CellValue.Text(FormatUtils.formatReceiptDateTime(tx.timestamp)),
                    CellValue.Text(tx.paymentMethod),
                    CellValue.Text(tx.customerName.ifBlank { "-" }),
                    CellValue.Number(tx.totalAmount, currencyFormat = true),
                    CellValue.Number(tx.totalCost, currencyFormat = true),
                    CellValue.Number(tx.estimatedProfit, currencyFormat = true),
                    CellValue.Number(tx.paidAmount, currencyFormat = true),
                    CellValue.Number(tx.changeAmount, currencyFormat = true),
                    CellValue.Text(detail)
                )
            )
        }
        val transactionsSheet = SheetSpec(
            name = "Riwayat Transaksi",
            columnWidths = listOf(18.0, 18.0, 12.0, 18.0, 18.0, 16.0, 16.0, 16.0, 16.0, 44.0),
            rows = txRows
        )

        val productRows = mutableListOf<List<CellValue>>(
            listOf(
                CellValue.Text("Nama Produk", bold = true),
                CellValue.Text("Barcode", bold = true),
                CellValue.Text("Kategori", bold = true),
                CellValue.Text("Harga Modal (Rp)", bold = true),
                CellValue.Text("Harga Jual (Rp)", bold = true),
                CellValue.Text("Untung/pcs (Rp)", bold = true),
                CellValue.Text("Stok", bold = true)
            )
        )
        products.forEach { p ->
            productRows.add(
                listOf(
                    CellValue.Text(p.name),
                    CellValue.Text(p.barcode),
                    CellValue.Text(p.category),
                    CellValue.Number(p.capitalPrice, currencyFormat = true),
                    CellValue.Number(p.sellingPrice, currencyFormat = true),
                    CellValue.Number(p.profitPerUnit, currencyFormat = true),
                    CellValue.Number(p.stock.toLong())
                )
            )
        }
        val productsSheet = SheetSpec(
            name = "Daftar Produk",
            columnWidths = listOf(28.0, 18.0, 16.0, 16.0, 16.0, 16.0, 10.0),
            rows = productRows
        )

        val kasbonRows = mutableListOf<List<CellValue>>(
            listOf(
                CellValue.Text("Nama Pelanggan", bold = true),
                CellValue.Text("No. WA", bold = true),
                CellValue.Text("Tanggal", bold = true),
                CellValue.Text("Total Hutang (Rp)", bold = true),
                CellValue.Text("Sudah Bayar (Rp)", bold = true),
                CellValue.Text("Sisa Hutang (Rp)", bold = true),
                CellValue.Text("Status", bold = true),
                CellValue.Text("Catatan", bold = true)
            )
        )
        kasbonList.forEach { k ->
            kasbonRows.add(
                listOf(
                    CellValue.Text(k.customerName),
                    CellValue.Text(k.customerPhone),
                    CellValue.Text(FormatUtils.formatReceiptDateTime(k.createdAt)),
                    CellValue.Number(k.totalDebt, currencyFormat = true),
                    CellValue.Number(k.paidAmount, currencyFormat = true),
                    CellValue.Number(k.remainingDebt, currencyFormat = true),
                    CellValue.Text(if (k.isSettled) "LUNAS" else "BELUM LUNAS"),
                    CellValue.Text(k.note)
                )
            )
        }
        val kasbonSheet = SheetSpec(
            name = "Buku Kasbon",
            columnWidths = listOf(22.0, 16.0, 18.0, 18.0, 18.0, 18.0, 14.0, 32.0),
            rows = kasbonRows
        )

        val sheets = listOf(summarySheet, transactionsSheet, productsSheet, kasbonSheet)

        ZipOutputStream(outputStream).use { zip ->
            writeEntry(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
            writeEntry(zip, "_rels/.rels", buildRootRelsXml())
            writeEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
            writeEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            writeEntry(zip, "xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { index, sheet ->
                writeEntry(zip, "xl/worksheets/sheet${index + 1}.xml", buildWorksheetXml(sheet))
            }
            zip.flush()
        }
    }

    private fun writeEntry(zip: ZipOutputStream, path: String, xmlContent: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(xmlContent.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun buildWorkbookXml(sheets: List<SheetSpec>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { idx, sheet ->
            val safeName = xmlEscape(sheet.name.take(31))
            append("""<sheet name="$safeName" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    /**
     * Style index mapping:
     * 0 = normal text/integer
     * 1 = bold text (headers)
     * 2 = currency integer (#,##0)
     * 3 = bold currency integer (#,##0)
     */
    private fun buildStylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            """<numFmts count="1"><numFmt numFmtId="164" formatCode="#,##0"/></numFmts>""" +
            """<fonts count="2">""" +
            """<font><sz val="11"/><name val="Calibri"/></font>""" +
            """<font><b/><sz val="11"/><name val="Calibri"/></font>""" +
            """</fonts>""" +
            """<fills count="2">""" +
            """<fill><patternFill patternType="none"/></fill>""" +
            """<fill><patternFill patternType="gray125"/></fill>""" +
            """</fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="4">""" +
            """<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
            """<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>""" +
            """<xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""" +
            """<xf numFmtId="164" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1" applyNumberFormat="1"/>""" +
            """</cellXfs>""" +
            """</styleSheet>"""

    private fun buildWorksheetXml(sheet: SheetSpec): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        if (sheet.columnWidths.isNotEmpty()) {
            append("<cols>")
            sheet.columnWidths.forEachIndexed { idx, w ->
                val col = idx + 1
                append("""<col min="$col" max="$col" width="$w" customWidth="1"/>""")
            }
            append("</cols>")
        }
        append("<sheetData>")
        sheet.rows.forEachIndexed { rowIdx, row ->
            val rNum = rowIdx + 1
            append("""<row r="$rNum">""")
            row.forEachIndexed { colIdx, cell ->
                val ref = "${columnLetter(colIdx)}$rNum"
                when (cell) {
                    is CellValue.Text -> {
                        val styleIdx = if (cell.bold) 1 else 0
                        append("""<c r="$ref" t="inlineStr" s="$styleIdx"><is><t>${xmlEscape(cell.value)}</t></is></c>""")
                    }
                    is CellValue.Number -> {
                        val styleIdx = when {
                            cell.currencyFormat && cell.bold -> 3
                            cell.currencyFormat -> 2
                            cell.bold -> 1
                            else -> 0
                        }
                        append("""<c r="$ref" s="$styleIdx"><v>${cell.value}</v></c>""")
                    }
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun columnLetter(zeroBasedIndex: Int): String {
        var n = zeroBasedIndex + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun xmlEscape(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    // Buang karakter kontrol ilegal pada XML 1.0 agar Excel tidak pernah error korup
                    if (ch.code == 0x9 || ch.code == 0xA || ch.code == 0xD || ch.code >= 0x20) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }
}
