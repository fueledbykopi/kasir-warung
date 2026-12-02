package com.kasirwarung.pos.data.repository

import android.content.SharedPreferences
import androidx.room.withTransaction
import com.kasirwarung.pos.data.db.KasirDatabase
import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.data.db.entity.KasbonPaymentEntity
import com.kasirwarung.pos.data.db.entity.PaymentMethod
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.data.db.entity.TopSellingProduct
import com.kasirwarung.pos.data.db.entity.TransactionEntity
import com.kasirwarung.pos.data.db.entity.TransactionItemEntity
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CartItem(
    val product: ProductEntity,
    val quantity: Int
) {
    val subtotal: Long
        get() = product.sellingPrice * quantity

    val totalCost: Long
        get() = product.capitalPrice * quantity
}

class PosRepository(
    private val database: KasirDatabase
) {
    private val productDao = database.productDao()
    private val transactionDao = database.transactionDao()
    private val kasbonDao = database.kasbonDao()

    // --- Products ---

    fun observeProducts(): Flow<List<ProductEntity>> = productDao.observeAll()

    suspend fun findProductByBarcode(barcode: String): ProductEntity? =
        productDao.getByBarcode(barcode.trim())

    suspend fun saveProduct(product: ProductEntity): Long {
        val now = System.currentTimeMillis()
        return if (product.id == 0L) {
            productDao.insert(product.copy(createdAt = now, updatedAt = now))
        } else {
            productDao.update(product.copy(updatedAt = now))
            product.id
        }
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.delete(product)
    }

    /**
     * Auto-seed 8 produk warung Indonesia realistis pada peluncuran pertama
     * agar aplikasi langsung siap untuk live demo tanpa input manual.
     */
    suspend fun seedDemoProductsIfNeeded(prefs: SharedPreferences) {
        val alreadySeeded = prefs.getBoolean(KEY_DEMO_SEEDED, false)
        if (alreadySeeded) return

        val existingCount = productDao.count()
        if (existingCount == 0) {
            val now = System.currentTimeMillis()
            val demoProducts = listOf(
                ProductEntity(
                    name = "Indomie Goreng",
                    barcode = "8998866200578",
                    category = "Makanan",
                    capitalPrice = 2800L,
                    sellingPrice = 3500L,
                    stock = 48,
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "Aqua 600ml",
                    barcode = "8886008101053",
                    category = "Minuman",
                    capitalPrice = 2500L,
                    sellingPrice = 4000L,
                    stock = 36,
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "Kopi Kapal Api Sachet",
                    barcode = "8991002101128",
                    category = "Minuman",
                    capitalPrice = 1200L,
                    sellingPrice = 2000L,
                    stock = 60,
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "Teh Pucuk",
                    barcode = "8996001600269",
                    category = "Minuman",
                    capitalPrice = 3000L,
                    sellingPrice = 4500L,
                    stock = 24,
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "Beras 1kg",
                    barcode = "8990000001001",
                    category = "Sembako",
                    capitalPrice = 13500L,
                    sellingPrice = 15500L,
                    stock = 20,
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "Telur 1 Butir",
                    barcode = "8990000001002",
                    category = "Sembako",
                    capitalPrice = 1800L,
                    sellingPrice = 2500L,
                    stock = 90,
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "Gula Pasir 1kg",
                    barcode = "8990000001003",
                    category = "Sembako",
                    capitalPrice = 16000L,
                    sellingPrice = 18000L,
                    stock = 15,
                    createdAt = now,
                    updatedAt = now
                ),
                ProductEntity(
                    name = "Sabun Lifebuoy",
                    barcode = "8999999002015",
                    category = "Kebutuhan",
                    capitalPrice = 3500L,
                    sellingPrice = 5000L,
                    stock = 18,
                    createdAt = now,
                    updatedAt = now
                )
            )
            productDao.insertAll(demoProducts)
        }
        prefs.edit().putBoolean(KEY_DEMO_SEEDED, true).apply()
    }

    // --- Checkout & Transactions ---

    suspend fun completeCheckout(
        cartItems: List<CartItem>,
        paymentMethod: String,
        paidAmount: Long,
        customerName: String = "",
        customerPhone: String = "",
        kasbonNote: String = ""
    ): TransactionWithItems {
        require(cartItems.isNotEmpty()) { "Keranjang belanja kosong" }

        val now = System.currentTimeMillis()
        val totalAmount = cartItems.sumOf { it.subtotal }
        val totalCost = cartItems.sumOf { it.totalCost }
        val effectivePaid = if (paymentMethod == PaymentMethod.KASBON) 0L else paidAmount
        val changeAmount = if (paymentMethod == PaymentMethod.KASBON) {
            0L
        } else {
            (effectivePaid - totalAmount).coerceAtLeast(0L)
        }

        val receiptNumber = generateReceiptNumber(now)
        val trimmedName = customerName.trim()
        val trimmedPhone = customerPhone.trim()

        return database.withTransaction {
            val txId = transactionDao.insertTransaction(
                TransactionEntity(
                    receiptNumber = receiptNumber,
                    timestamp = now,
                    totalAmount = totalAmount,
                    totalCost = totalCost,
                    paidAmount = effectivePaid,
                    changeAmount = changeAmount,
                    paymentMethod = paymentMethod,
                    customerName = trimmedName,
                    customerPhone = trimmedPhone
                )
            )

            val txItems = cartItems.map { item ->
                TransactionItemEntity(
                    transactionId = txId,
                    productId = item.product.id,
                    productName = item.product.name,
                    quantity = item.quantity,
                    capitalPrice = item.product.capitalPrice,
                    sellingPrice = item.product.sellingPrice,
                    subtotal = item.subtotal
                )
            }
            transactionDao.insertItems(txItems)

            cartItems.forEach { item ->
                productDao.decrementStock(
                    productId = item.product.id,
                    quantity = item.quantity,
                    updatedAt = now
                )
            }

            if (paymentMethod == PaymentMethod.KASBON) {
                val summaryNote = kasbonNote.trim().ifEmpty {
                    cartItems.joinToString(", ") { "${it.product.name} x${it.quantity}" }
                }
                kasbonDao.insertKasbon(
                    KasbonEntity(
                        transactionId = txId,
                        customerName = trimmedName,
                        customerPhone = trimmedPhone,
                        totalDebt = totalAmount,
                        paidAmount = 0L,
                        note = summaryNote,
                        createdAt = now,
                        updatedAt = now,
                        isSettled = false
                    )
                )
            }

            TransactionWithItems(
                transaction = TransactionEntity(
                    id = txId,
                    receiptNumber = receiptNumber,
                    timestamp = now,
                    totalAmount = totalAmount,
                    totalCost = totalCost,
                    paidAmount = effectivePaid,
                    changeAmount = changeAmount,
                    paymentMethod = paymentMethod,
                    customerName = trimmedName,
                    customerPhone = trimmedPhone
                ),
                items = txItems
            )
        }
    }

    fun observeTodayTransactionsWithItems(startOfDay: Long, endOfDay: Long): Flow<List<TransactionWithItems>> =
        transactionDao.observeRangeWithItems(startOfDay, endOfDay)

    fun observeAllTransactionsWithItems(): Flow<List<TransactionWithItems>> =
        transactionDao.observeAllWithItems()

    fun observeTopSellingInRange(startTime: Long, endTime: Long): Flow<List<TopSellingProduct>> =
        transactionDao.observeTopSellingInRange(startTime, endTime)

    fun observeTopSellingAllTime(): Flow<List<TopSellingProduct>> =
        transactionDao.observeTopSellingAllTime()

    // --- Kasbon (Debt Book) ---

    fun observeAllKasbon(): Flow<List<KasbonEntity>> = kasbonDao.observeAll()

    fun observePaymentsForKasbon(kasbonId: Long): Flow<List<KasbonPaymentEntity>> =
        kasbonDao.observePaymentsForKasbon(kasbonId)

    suspend fun addManualKasbon(
        customerName: String,
        customerPhone: String,
        amount: Long,
        note: String
    ): Long {
        val now = System.currentTimeMillis()
        return kasbonDao.insertKasbon(
            KasbonEntity(
                transactionId = null,
                customerName = customerName.trim(),
                customerPhone = customerPhone.trim(),
                totalDebt = amount,
                paidAmount = 0L,
                note = note.trim(),
                createdAt = now,
                updatedAt = now,
                isSettled = false
            )
        )
    }

    suspend fun recordKasbonPayment(kasbonId: Long, amount: Long, note: String = "") {
        if (amount <= 0L) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            val current = kasbonDao.getById(kasbonId) ?: return@withTransaction
            val appliedAmount = amount.coerceAtMost(current.remainingDebt)
            if (appliedAmount <= 0L) return@withTransaction

            val newPaid = current.paidAmount + appliedAmount
            val settled = newPaid >= current.totalDebt

            kasbonDao.insertPayment(
                KasbonPaymentEntity(
                    kasbonId = kasbonId,
                    amount = appliedAmount,
                    paidAt = now,
                    note = note.trim()
                )
            )
            kasbonDao.updateKasbon(
                current.copy(
                    paidAmount = newPaid,
                    isSettled = settled,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun settleKasbon(kasbonId: Long) {
        val current = kasbonDao.getById(kasbonId) ?: return
        if (current.remainingDebt > 0L) {
            recordKasbonPayment(kasbonId, current.remainingDebt, "Pelunasan")
        }
    }

    suspend fun deleteKasbon(kasbon: KasbonEntity) {
        kasbonDao.deleteKasbon(kasbon)
    }

    private fun generateReceiptNumber(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyMMdd-HHmmss", Locale.US)
        return "KW-${sdf.format(Date(timestamp))}"
    }

    companion object {
        private const val KEY_DEMO_SEEDED = "demo_products_seeded_v1"
    }
}
