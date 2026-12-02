# Kasir Warung — Offline-First Android POS Master Template

Aplikasi kasir Android 100% **offline-first** yang ringan, cepat, dan siap rebranding (white-label) untuk warung, toko kelontong, dan UMKM Indonesia. Dibangun dengan **Kotlin**, **Jetpack Compose (Material 3)**, **Room Database**, **CameraX + ML Kit**, dan **ESC/POS Bluetooth Thermal 58mm**.

## Fitur Utama
- **White-Label 2 Menit (`AppConfig.kt`)**: Ubah nama toko, alamat, nomor telepon, footer struk, warna utama, dan URL update opsional di satu file terpusat.
- **Kasir Cepat & Kembalian Instan**: Cari barang / filter kategori / scan barcode kamera, tombol uang cepat (`Uang Pas`, `10rb`, `20rb`, `50rb`, `100rb`), hitung kembalian real-time, mode `Tunai` & `Kasbon`, serta layar sukses dengan tombol `Cetak Struk` & `Kirim Struk (WA)`.
- **Inventaris Produk + Data Demo Otomatis**: CRUD lengkap (`Nama`, `Barcode`, `Kategori`, `Harga Modal`, `Harga Jual`, `Stok`) dan auto-seed 8 produk warung realistis pada peluncuran pertama.
- **Buku Kasbon + Tagih WhatsApp**: Catat hutang, `Cicil`, `Lunas`, dan tombol `Tagih WA` dengan pesan pengingat bahasa Indonesia yang sopan.
- **Struk Thermal 58mm & Struk Digital PNG**: Cetak ESC/POS lewat Bluetooth dan kirim struk gambar PNG lewat Android Share Sheet (WhatsApp, dll.).
- **Laporan 1 Layar & Backup Mandiri**: `Omzet Hari Ini`, `Estimasi Untung`, `Total Transaksi`, `5 Barang Terlaris`, Export `.csv` (Excel-compatible UTF-8 BOM), serta `Backup Data (.json)` & `Restore Data (.json)` via Storage Access Framework (SAF).
- **Zero Data Loss saat Update**: Room Database menggunakan `exportSchema = true` dan `DatabaseMigrations.kt` eksplisit (tanpa `fallbackToDestructiveMigration()`), ditambah pemeriksa pembaruan mandiri opsional (`version.json`).
- **Kompatibilitas Luas**: `minSdk = 24` (Android 7.0) hingga `targetSdk = 35` (Android 15), ringan untuk HP 2GB–3GB RAM.

## Rebranding Klien (< 2 Menit)
Edit file [`app/src/main/java/com/kasirwarung/pos/AppConfig.kt`](app/src/main/java/com/kasirwarung/pos/AppConfig.kt):
```kotlin
object AppConfig {
    const val STORE_NAME = "Warung Berkah"
    const val STORE_ADDRESS = "Jl. Raya Nakau No. 12, Bengkulu"
    const val STORE_PHONE = "0812-3456-7890"
    const val RECEIPT_FOOTER = "Terima kasih sudah berbelanja!"
    const val PRIMARY_COLOR_HEX: Long = 0xFF007AFF
    const val UPDATE_JSON_URL = ""
}
```
(Opsional) Ubah `applicationId` di `app/build.gradle.kts` dan `app_name` di `app/src/main/res/values/strings.xml` bila ingin memasang beberapa merek berbeda di HP yang sama.

## GitHub Actions Build & Release Signing
Workflow tersedia di [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml).

Agar update APK di masa depan selalu memiliki tanda tangan (signature) yang sama sehingga pengguna dapat langsung menimpa aplikasi lama tanpa kehilangan data, tambahkan 4 GitHub Repository Secrets berikut:
- `SIGNING_KEY`: Isi file `.jks` yang sudah di-encode base64 (`base64 -w 0 release.jks`)
- `KEY_ALIAS`: Alias key pada keystore
- `KEY_PASSWORD`: Password key
- `KEYSTORE_PASSWORD`: Password keystore

Jika secrets belum diset, workflow otomatis fallback menjalankan `./gradlew assembleDebug` dan mengunggah Debug APK sebagai artifact.

## Format `version.json` (Self-Hosted Update Opsional)
Jika `AppConfig.UPDATE_JSON_URL` diisi dengan URL HTTPS ke file JSON Anda:
```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "apkUrl": "https://domain-anda.com/kasir-warung-v1.1.0.apk",
  "changelog": "- Perbaikan stabilitas printer Bluetooth\n- Penyempurnaan laporan harian"
}
```
