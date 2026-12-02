package com.kasirwarung.pos.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.kasirwarung.pos.data.db.dao.KasbonDao
import com.kasirwarung.pos.data.db.dao.ProductDao
import com.kasirwarung.pos.data.db.dao.TransactionDao
import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.data.db.entity.KasbonPaymentEntity
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.data.db.entity.TransactionEntity
import com.kasirwarung.pos.data.db.entity.TransactionItemEntity

@Database(
    entities = [
        ProductEntity::class,
        TransactionEntity::class,
        TransactionItemEntity::class,
        KasbonEntity::class,
        KasbonPaymentEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class KasirDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao
    abstract fun transactionDao(): TransactionDao
    abstract fun kasbonDao(): KasbonDao

    companion object {
        private const val DATABASE_NAME = "kasir_warung.db"

        @Volatile
        private var INSTANCE: KasirDatabase? = null

        fun getInstance(context: Context): KasirDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KasirDatabase::class.java,
                    DATABASE_NAME
                )
                    // Migrasi eksplisit: JANGAN gunakan fallbackToDestructiveMigration()
                    .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
