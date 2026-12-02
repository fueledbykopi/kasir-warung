package com.kasirwarung.pos.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "kasbon",
    indices = [
        Index(value = ["isSettled"]),
        Index(value = ["transactionId"])
    ]
)
data class KasbonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val transactionId: Long? = null,
    val customerName: String,
    val customerPhone: String = "",
    val totalDebt: Long,
    val paidAmount: Long = 0L,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSettled: Boolean = false
) {
    val remainingDebt: Long
        get() = (totalDebt - paidAmount).coerceAtLeast(0L)
}

@Entity(
    tableName = "kasbon_payments",
    foreignKeys = [
        ForeignKey(
            entity = KasbonEntity::class,
            parentColumns = ["id"],
            childColumns = ["kasbonId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["kasbonId"])]
)
data class KasbonPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val kasbonId: Long,
    val amount: Long,
    val paidAt: Long = System.currentTimeMillis(),
    val note: String = ""
)
