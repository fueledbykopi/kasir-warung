package com.kasirwarung.pos.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.kasirwarung.pos.data.db.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode AND barcode != '' LIMIT 1")
    suspend fun getByBarcode(barcode: String): ProductEntity?

    @Query("SELECT COUNT(*) FROM products")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query(
        "UPDATE products SET stock = CASE WHEN stock >= :quantity THEN stock - :quantity ELSE 0 END, " +
            "updatedAt = :updatedAt WHERE id = :productId"
    )
    suspend fun decrementStock(productId: Long, quantity: Int, updatedAt: Long)

    @Query(
        "UPDATE products SET stock = stock + :addedQuantity, updatedAt = :updatedAt WHERE id = :productId"
    )
    suspend fun addStock(productId: Long, addedQuantity: Int, updatedAt: Long)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}
