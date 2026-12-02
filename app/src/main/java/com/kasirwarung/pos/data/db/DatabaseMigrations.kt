package com.kasirwarung.pos.data.db

import androidx.room.migration.Migration

/**
 * Registri migrasi Room Database untuk menjamin ZERO DATA LOSS saat update aplikasi.
 *
 * ATURAN WAJIB:
 * 1. JANGAN PERNAH memanggil `.fallbackToDestructiveMigration()` pada Room.databaseBuilder.
 * 2. Setiap kali mengubah struktur tabel (@Entity) dan menaikkan `version` di KasirDatabase:
 *    - Buat objek `MIGRATION_X_Y` baru di file ini menggunakan SQL `ALTER TABLE` / `CREATE TABLE`.
 *    - Daftarkan ke array `ALL_MIGRATIONS`.
 *    - Simpan file schema JSON terbaru di `app/schemas/` ke Git.
 *
 * Contoh untuk update masa depan (v1 -> v2):
 * ```kotlin
 * val MIGRATION_1_2 = object : Migration(1, 2) {
 *     override fun migrate(db: SupportSQLiteDatabase) {
 *         db.execSQL("ALTER TABLE products ADD COLUMN unit TEXT NOT NULL DEFAULT 'pcs'")
 *     }
 * }
 * ```
 */
object DatabaseMigrations {

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        // Tambahkan MIGRATION_1_2, MIGRATION_2_3, dst. di sini saat versi DB naik.
    )
}
