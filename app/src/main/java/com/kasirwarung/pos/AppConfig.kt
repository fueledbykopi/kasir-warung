package com.kasirwarung.pos

/**
 * Konfigurasi White-Label Terpusat untuk "Kasir Warung".
 *
 * Ubah konstanta di file ini untuk rebranding aplikasi bagi klien baru
 * dalam waktu kurang dari 2 menit tanpa menyentuh kode layar lain.
 */
object AppConfig {
    /** Nama toko/warung yang tampil di header aplikasi, struk, dan pesan tagihan WA. */
    const val STORE_NAME: String = "Warung Berkah"

    /** Alamat toko yang dicetak pada header struk belanja. */
    const val STORE_ADDRESS: String = "Jl. Raya Nakau No. 12, Bengkulu"

    /** Nomor telepon/WhatsApp toko yang dicetak pada struk belanja. */
    const val STORE_PHONE: String = "0812-3456-7890"

    /** Pesan penutup pada bagian bawah struk thermal & struk gambar digital. */
    const val RECEIPT_FOOTER: String = "Terima kasih sudah berbelanja!"

    /** Warna aksen utama (ARGB Hex). Default: Apple Blue (0xFF007AFF). */
    const val PRIMARY_COLOR_HEX: Long = 0xFF007AFF

    /**
     * URL opsional ke file `version.json` untuk cek pembaruan mandiri (self-hosted).
     * Kosongkan ("") jika aplikasi dijalankan 100% tanpa cek update online.
     *
     * Format JSON:
     * {
     *   "versionCode": 2,
     *   "versionName": "1.1.0",
     *   "apkUrl": "https://example.com/kasir-warung-v1.1.0.apk",
     *   "changelog": "- Perbaikan cetak struk\n- Fitur baru laporan"
     * }
     */
    const val UPDATE_JSON_URL: String = ""
}
