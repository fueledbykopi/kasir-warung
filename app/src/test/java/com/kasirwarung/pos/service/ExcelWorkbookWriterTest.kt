package com.kasirwarung.pos.service

import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.data.db.entity.PaymentMethod
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.data.db.entity.TransactionEntity
import com.kasirwarung.pos.data.db.entity.TransactionItemEntity
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class ExcelWorkbookWriterTest {

    @Test
    fun writeWorkbook_producesValidOpenXmlXlsxArchive() {
        val out = ByteArrayOutputStream()
        val products = listOf(
            ProductEntity(
                id = 1,
                name = "Indomie Goreng & Soto",
                barcode = "8998866200578",
                category = "Makanan",
                capitalPrice = 2800L,
                sellingPrice = 3500L,
                stock = 20
            )
        )
        val transactions = listOf(
            TransactionWithItems(
                transaction = TransactionEntity(
                    id = 1,
                    receiptNumber = "KW-261203-001",
                    timestamp = 1733184000000L,
                    totalAmount = 7000L,
                    totalCost = 5600L,
                    paidAmount = 10000L,
                    changeAmount = 3000L,
                    paymentMethod = PaymentMethod.TUNAI
                ),
                items = listOf(
                    TransactionItemEntity(
                        id = 1,
                        transactionId = 1,
                        productId = 1,
                        productName = "Indomie Goreng & Soto",
                        quantity = 2,
                        capitalPrice = 2800L,
                        sellingPrice = 3500L,
                        subtotal = 7000L
                    )
                )
            )
        )
        val kasbons = listOf(
            KasbonEntity(
                id = 1,
                customerName = "Ibu Sari",
                customerPhone = "08123456789",
                totalDebt = 15000L,
                paidAmount = 5000L,
                note = "Beras 1kg"
            )
        )

        ExcelWorkbookWriter.writeWorkbook(
            outputStream = out,
            store = StoreProfile(name = "Warung Berkah <Test>"),
            products = products,
            transactions = transactions,
            kasbonList = kasbons
        )

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                entry = zis.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet3.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet4.xml"))

        // Verifikasi seluruh XML di dalam .xlsx valid tanpa error parsing
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.forEach { (name, bytes) ->
            val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
            assertTrue("Empty XML document for $name", doc.documentElement != null)
        }
    }
}
