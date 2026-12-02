package com.kasirwarung.pos.data.db.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

object PaymentMethod {
    const val TUNAI = "TUNAI"
    const val KASBON = "KASBON"
}

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["timestamp"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val receiptNumber: String,
    val timestamp: Long,
    val totalAmount: Long,
    val totalCost: Long,
    val paidAmount: Long,
    val changeAmount: Long,
    val paymentMethod: String = PaymentMethod.TUNAI,
    val customerName: String = "",
    val customerPhone: String = ""
) {
    val estimatedProfit: Long
        get() = totalAmount - totalCost
}

@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["transactionId"])]
)
data class TransactionItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val transactionId: Long,
    val productId: Long? = null,
    val productName: String,
    val quantity: Int,
    val capitalPrice: Long,
    val sellingPrice: Long,
    val subtotal: Long
)

data class TransactionWithItems(
    @Embedded
    val transaction: TransactionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionId"
    )
    val items: List<TransactionItemEntity>
)

data class TopSellingProduct(
    val productName: String,
    val totalQty: Int,
    val totalRevenue: Long
)
