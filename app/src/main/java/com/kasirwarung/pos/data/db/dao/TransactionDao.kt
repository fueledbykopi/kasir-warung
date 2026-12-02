package com.kasirwarung.pos.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kasirwarung.pos.data.db.entity.TopSellingProduct
import com.kasirwarung.pos.data.db.entity.TransactionEntity
import com.kasirwarung.pos.data.db.entity.TransactionItemEntity
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAllWithItems(): Flow<List<TransactionWithItems>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp DESC")
    fun observeRangeWithItems(startTime: Long, endTime: Long): Flow<List<TransactionWithItems>>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transaction_items ORDER BY id ASC")
    suspend fun getAllItemsOnce(): List<TransactionItemEntity>

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAllWithItemsOnce(): List<TransactionWithItems>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    suspend fun getTransactionWithItems(transactionId: Long): TransactionWithItems?

    @Query(
        """
        SELECT ti.productName AS productName,
               SUM(ti.quantity) AS totalQty,
               SUM(ti.subtotal) AS totalRevenue
        FROM transaction_items ti
        INNER JOIN transactions t ON t.id = ti.transactionId
        WHERE t.timestamp >= :startTime AND t.timestamp <= :endTime
        GROUP BY ti.productName
        ORDER BY totalQty DESC, totalRevenue DESC
        LIMIT 5
        """
    )
    fun observeTopSellingInRange(startTime: Long, endTime: Long): Flow<List<TopSellingProduct>>

    @Query(
        """
        SELECT productName AS productName,
               SUM(quantity) AS totalQty,
               SUM(subtotal) AS totalRevenue
        FROM transaction_items
        GROUP BY productName
        ORDER BY totalQty DESC, totalRevenue DESC
        LIMIT 5
        """
    )
    fun observeTopSellingAllTime(): Flow<List<TopSellingProduct>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<TransactionItemEntity>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
}
