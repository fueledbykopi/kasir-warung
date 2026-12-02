package com.kasirwarung.pos.service

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.kasirwarung.pos.BuildConfig
import com.kasirwarung.pos.data.db.KasirDatabase
import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.data.db.entity.KasbonPaymentEntity
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.data.db.entity.TransactionEntity
import com.kasirwarung.pos.data.db.entity.TransactionItemEntity
import com.kasirwarung.pos.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

data class RestoreSummary(
    val productCount: Int,
    val transactionCount: Int,
    val kasbonCount: Int,
    val restoredStoreProfile: StoreProfile? = null
)

/**
 * Mengelola Export Excel (.xlsx asli multi-sheet), Export CSV (UTF-8 BOM),
 * serta Backup & Restore JSON mandiri yang kompatibel mundur (v1.0+) via Android SAF.
 */
class DataTransferManager(
    private val context: Context,
    private val database: KasirDatabase
) {
    suspend fun exportExcelXlsx(
        uri: Uri,
        storeProfile: StoreProfile
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        try {
            val products = database.productDao().getAllOnce()
            val transactions = database.transactionDao().getAllWithItemsOnce()
            val kasbons = database.kasbonDao().getAllOnce()

            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Gagal membuka file tujuan"))

            outputStream.use { stream ->
                ExcelWorkbookWriter.writeWorkbook(
                    outputStream = stream,
                    store = storeProfile,
                    products = products,
                    transactions = transactions,
                    kasbonList = kasbons
                )
            }

            Result.success(
                RestoreSummary(
                    productCount = products.size,
                    transactionCount = transactions.size,
                    kasbonCount = kasbons.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportTransactionsCsv(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val transactions = database.transactionDao().getAllWithItemsOnce()
            val csv = buildString {
                // UTF-8 BOM agar Excel langsung membaca karakter dengan rapi
                append('\uFEFF')
                appendLine(
                    "No Struk,Tanggal,Metode Bayar,Pelanggan,Total Belanja,Total Modal,Estimasi Untung,Dibayar,Kembalian,Detail Barang"
                )
                transactions.forEach { txWithItems ->
                    val tx = txWithItems.transaction
                    val itemDetail = txWithItems.items.joinToString("; ") {
                        "${it.productName} (${it.quantity}x ${it.sellingPrice})"
                    }
                    append(csvEscape(tx.receiptNumber)).append(',')
                    append(csvEscape(FormatUtils.formatReceiptDateTime(tx.timestamp))).append(',')
                    append(csvEscape(tx.paymentMethod)).append(',')
                    append(csvEscape(tx.customerName.ifBlank { "-" })).append(',')
                    append(tx.totalAmount).append(',')
                    append(tx.totalCost).append(',')
                    append(tx.estimatedProfit).append(',')
                    append(tx.paidAmount).append(',')
                    append(tx.changeAmount).append(',')
                    appendLine(csvEscape(itemDetail))
                }
            }

            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Gagal membuka file tujuan"))
            outputStream.use { stream ->
                OutputStreamWriter(stream, StandardCharsets.UTF_8).use { writer ->
                    writer.write(csv)
                    writer.flush()
                }
            }
            Result.success(transactions.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportBackupJson(
        uri: Uri,
        storeProfile: StoreProfile = StoreProfile()
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        try {
            val products = database.productDao().getAllOnce()
            val transactions = database.transactionDao().getAllOnce()
            val txItems = database.transactionDao().getAllItemsOnce()
            val kasbons = database.kasbonDao().getAllOnce()
            val kasbonPayments = database.kasbonDao().getAllPaymentsOnce()

            val root = JSONObject().apply {
                put("backupVersion", BACKUP_SCHEMA_VERSION)
                put("appVersionCode", BuildConfig.VERSION_CODE)
                put("storeName", storeProfile.name)
                put("storeAddress", storeProfile.address)
                put("storePhone", storeProfile.phone)
                put("receiptFooter", storeProfile.receiptFooter)
                put("exportedAt", System.currentTimeMillis())

                put(
                    "products",
                    JSONArray().apply {
                        products.forEach { p ->
                            put(
                                JSONObject().apply {
                                    put("id", p.id)
                                    put("name", p.name)
                                    put("barcode", p.barcode)
                                    put("category", p.category)
                                    put("capitalPrice", p.capitalPrice)
                                    put("sellingPrice", p.sellingPrice)
                                    put("stock", p.stock)
                                    put("createdAt", p.createdAt)
                                    put("updatedAt", p.updatedAt)
                                }
                            )
                        }
                    }
                )

                put(
                    "transactions",
                    JSONArray().apply {
                        transactions.forEach { t ->
                            put(
                                JSONObject().apply {
                                    put("id", t.id)
                                    put("receiptNumber", t.receiptNumber)
                                    put("timestamp", t.timestamp)
                                    put("totalAmount", t.totalAmount)
                                    put("totalCost", t.totalCost)
                                    put("paidAmount", t.paidAmount)
                                    put("changeAmount", t.changeAmount)
                                    put("paymentMethod", t.paymentMethod)
                                    put("customerName", t.customerName)
                                    put("customerPhone", t.customerPhone)
                                }
                            )
                        }
                    }
                )

                put(
                    "transactionItems",
                    JSONArray().apply {
                        txItems.forEach { item ->
                            put(
                                JSONObject().apply {
                                    put("id", item.id)
                                    put("transactionId", item.transactionId)
                                    put("productId", item.productId ?: JSONObject.NULL)
                                    put("productName", item.productName)
                                    put("quantity", item.quantity)
                                    put("capitalPrice", item.capitalPrice)
                                    put("sellingPrice", item.sellingPrice)
                                    put("subtotal", item.subtotal)
                                }
                            )
                        }
                    }
                )

                put(
                    "kasbon",
                    JSONArray().apply {
                        kasbons.forEach { k ->
                            put(
                                JSONObject().apply {
                                    put("id", k.id)
                                    put("transactionId", k.transactionId ?: JSONObject.NULL)
                                    put("customerName", k.customerName)
                                    put("customerPhone", k.customerPhone)
                                    put("totalDebt", k.totalDebt)
                                    put("paidAmount", k.paidAmount)
                                    put("note", k.note)
                                    put("createdAt", k.createdAt)
                                    put("updatedAt", k.updatedAt)
                                    put("isSettled", k.isSettled)
                                }
                            )
                        }
                    }
                )

                put(
                    "kasbonPayments",
                    JSONArray().apply {
                        kasbonPayments.forEach { kp ->
                            put(
                                JSONObject().apply {
                                    put("id", kp.id)
                                    put("kasbonId", kp.kasbonId)
                                    put("amount", kp.amount)
                                    put("paidAt", kp.paidAt)
                                    put("note", kp.note)
                                }
                            )
                        }
                    }
                )
            }

            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Gagal membuka file backup"))
            outputStream.use { stream ->
                OutputStreamWriter(stream, StandardCharsets.UTF_8).use { writer ->
                    writer.write(root.toString(2))
                    writer.flush()
                }
            }

            Result.success(
                RestoreSummary(
                    productCount = products.size,
                    transactionCount = transactions.size,
                    kasbonCount = kasbons.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Memulihkan data dari file backup .json secara atomik dan kompatibel penuh
     * dengan format backup versi sebelumnya (v1.0.0, v1.1.0, dst.).
     */
    suspend fun importBackupJson(uri: Uri): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Gagal membaca file backup"))
            val rawJson = inputStream.use { stream ->
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
            }.removePrefix("\uFEFF").trim()

            val root = JSONObject(rawJson)
            val hasAnyRecognizedTable = root.has("products") ||
                root.has("transactions") ||
                root.has("kasbon")
            if (!hasAnyRecognizedTable) {
                return@withContext Result.failure(
                    IllegalArgumentException("Format file backup tidak valid untuk Kasir Warung.")
                )
            }

            val products = parseProducts(root.optJSONArray("products"))
            val transactions = parseTransactions(root.optJSONArray("transactions"))
            val validTxIds = transactions.map { it.id }.toSet()
            val txItems = parseTransactionItems(root.optJSONArray("transactionItems"))
                .filter { it.transactionId in validTxIds }
            val kasbons = parseKasbon(root.optJSONArray("kasbon"))
            val validKasbonIds = kasbons.map { it.id }.toSet()
            val kasbonPayments = parseKasbonPayments(root.optJSONArray("kasbonPayments"))
                .filter { it.kasbonId in validKasbonIds }

            val restoredProfile = parseStoreProfileOrNull(root)

            // Restore secara atomik agar data tidak pernah korup jika terjadi error
            database.withTransaction {
                database.kasbonDao().deleteAllKasbon()
                database.transactionDao().deleteAllTransactions()
                database.productDao().deleteAll()

                if (products.isNotEmpty()) database.productDao().insertAll(products)
                if (transactions.isNotEmpty()) database.transactionDao().insertTransactions(transactions)
                if (txItems.isNotEmpty()) database.transactionDao().insertItems(txItems)
                if (kasbons.isNotEmpty()) database.kasbonDao().insertAllKasbon(kasbons)
                if (kasbonPayments.isNotEmpty()) database.kasbonDao().insertAllPayments(kasbonPayments)
            }

            Result.success(
                RestoreSummary(
                    productCount = products.size,
                    transactionCount = transactions.size,
                    kasbonCount = kasbons.size,
                    restoredStoreProfile = restoredProfile
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseStoreProfileOrNull(root: JSONObject): StoreProfile? {
        val name = root.optString("storeName", "").trim()
        if (name.isEmpty()) return null
        val defaults = StoreProfile()
        return StoreProfile(
            name = name,
            address = if (root.has("storeAddress")) root.optString("storeAddress", "") else defaults.address,
            phone = if (root.has("storePhone")) root.optString("storePhone", "") else defaults.phone,
            receiptFooter = if (root.has("receiptFooter")) {
                root.optString("receiptFooter", defaults.receiptFooter).ifBlank { defaults.receiptFooter }
            } else {
                defaults.receiptFooter
            }
        )
    }

    private fun parseProducts(array: JSONArray?): List<ProductEntity> {
        if (array == null) return emptyList()
        val now = System.currentTimeMillis()
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            ProductEntity(
                id = o.optLong("id", 0L),
                name = o.optString("name", "Produk").trim().ifEmpty { "Produk" },
                barcode = o.optString("barcode", ""),
                category = o.optString("category", "Lainnya").ifBlank { "Lainnya" },
                capitalPrice = o.optLong("capitalPrice", 0L),
                sellingPrice = o.optLong("sellingPrice", 0L),
                stock = o.optInt("stock", 0),
                createdAt = o.optLong("createdAt", now),
                updatedAt = o.optLong("updatedAt", now)
            )
        }
    }

    private fun parseTransactions(array: JSONArray?): List<TransactionEntity> {
        if (array == null) return emptyList()
        val now = System.currentTimeMillis()
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            TransactionEntity(
                id = o.optLong("id", 0L),
                receiptNumber = o.optString("receiptNumber", ""),
                timestamp = o.optLong("timestamp", now),
                totalAmount = o.optLong("totalAmount", 0L),
                totalCost = o.optLong("totalCost", 0L),
                paidAmount = o.optLong("paidAmount", 0L),
                changeAmount = o.optLong("changeAmount", 0L),
                paymentMethod = o.optString("paymentMethod", "TUNAI").ifBlank { "TUNAI" },
                customerName = o.optString("customerName", ""),
                customerPhone = o.optString("customerPhone", "")
            )
        }
    }

    private fun parseTransactionItems(array: JSONArray?): List<TransactionItemEntity> {
        if (array == null) return emptyList()
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            val productId = if (o.isNull("productId")) null else o.optLong("productId")
            TransactionItemEntity(
                id = o.optLong("id", 0L),
                transactionId = o.optLong("transactionId", 0L),
                productId = productId,
                productName = o.optString("productName", "Barang"),
                quantity = o.optInt("quantity", 1).coerceAtLeast(1),
                capitalPrice = o.optLong("capitalPrice", 0L),
                sellingPrice = o.optLong("sellingPrice", 0L),
                subtotal = o.optLong("subtotal", 0L)
            )
        }
    }

    private fun parseKasbon(array: JSONArray?): List<KasbonEntity> {
        if (array == null) return emptyList()
        val now = System.currentTimeMillis()
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            val txId = if (o.isNull("transactionId")) null else o.optLong("transactionId")
            KasbonEntity(
                id = o.optLong("id", 0L),
                transactionId = txId,
                customerName = o.optString("customerName", "Pelanggan").ifBlank { "Pelanggan" },
                customerPhone = o.optString("customerPhone", ""),
                totalDebt = o.optLong("totalDebt", 0L),
                paidAmount = o.optLong("paidAmount", 0L),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", now),
                updatedAt = o.optLong("updatedAt", now),
                isSettled = o.optBoolean("isSettled", false)
            )
        }
    }

    private fun parseKasbonPayments(array: JSONArray?): List<KasbonPaymentEntity> {
        if (array == null) return emptyList()
        val now = System.currentTimeMillis()
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            KasbonPaymentEntity(
                id = o.optLong("id", 0L),
                kasbonId = o.optLong("kasbonId", 0L),
                amount = o.optLong("amount", 0L),
                paidAt = o.optLong("paidAt", now),
                note = o.optString("note", "")
            )
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    companion object {
        private const val BACKUP_SCHEMA_VERSION = 1
    }
}
