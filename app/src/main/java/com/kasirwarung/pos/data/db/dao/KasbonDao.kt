package com.kasirwarung.pos.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.data.db.entity.KasbonPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KasbonDao {

    @Query("SELECT * FROM kasbon ORDER BY isSettled ASC, updatedAt DESC")
    fun observeAll(): Flow<List<KasbonEntity>>

    @Query("SELECT * FROM kasbon WHERE isSettled = 0 ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<KasbonEntity>>

    @Query("SELECT * FROM kasbon WHERE isSettled = 1 ORDER BY updatedAt DESC")
    fun observeSettled(): Flow<List<KasbonEntity>>

    @Query("SELECT * FROM kasbon ORDER BY id ASC")
    suspend fun getAllOnce(): List<KasbonEntity>

    @Query("SELECT * FROM kasbon_payments ORDER BY id ASC")
    suspend fun getAllPaymentsOnce(): List<KasbonPaymentEntity>

    @Query("SELECT * FROM kasbon WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): KasbonEntity?

    @Query("SELECT * FROM kasbon_payments WHERE kasbonId = :kasbonId ORDER BY paidAt DESC")
    fun observePaymentsForKasbon(kasbonId: Long): Flow<List<KasbonPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKasbon(kasbon: KasbonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllKasbon(list: List<KasbonEntity>)

    @Update
    suspend fun updateKasbon(kasbon: KasbonEntity)

    @Delete
    suspend fun deleteKasbon(kasbon: KasbonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: KasbonPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPayments(payments: List<KasbonPaymentEntity>)

    @Query("DELETE FROM kasbon")
    suspend fun deleteAllKasbon()
}
