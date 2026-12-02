# Kasir Warung — Offline-First Android POS Master Template

Aplikasi kasir Android 100% **offline-first** yang ringan, cepat, dan siap rebranding (white-label) untuk warung, toko kelontong, dan UMKM Indonesia. Dibangun dengan **Kotlin**, **Jetpack Compose (Material 3)**, **Room Database**, **CameraX + ML Kit**, dan **ESC/POS Bluetooth Thermal 58mm & 80mm**.

## Fitur Utama (v1.1.0)
- **Tur Cepat (Quick Tour) & Panduan Penggunaan (User Manual)**: Pengenalan singkat saat pertama kali dibuka plus panduan lengkap langkah demi langkah di dalam aplikasi.
- **Identitas Toko Dapat Diedit Langsung + White-Label (`AppConfig.kt`)**: Ubah Nama Toko, Alamat, No. HP/WA, dan Footer Struk langsung dari menu Pengaturan (atau ubah default di `AppConfig.kt`).
- **Pilihan Tema Ala iOS Terbaru**: **iOS Light** (default), **Frosted Blur**, **Liquid Glass**, dan **iOS Dark** — tetap ringan 60fps di HP RAM 2GB–3GB.
- **Kasir Bersih & Opsi Batal Cepat**: Layar Kasir pertama kali langsung menampilkan tombol **Tambah Produk Pertama** (plus opsi demo opsional), dan setiap produk di keranjang dilengkapi tombol **Batal** langsung pada kartu.
- **Dukungan Printer Thermal Bluetooth Luas (58mm & 80mm)**: Koneksi 3-lapis (Secure SPP, Insecure SPP, RFCOMM Channel 1) & pengiriman bertahap (chunked) untuk printer populer: **RPP02N, Eppos, Panda, VSC, ZJiang, Xprinter, Goojprt, Blueprint, Kassen, Iware, Bellav, Gprinter, Codesoft**, plus opsi Auto-Cut & Cash Drawer.
- **Buku Kasbon + Tagih WhatsApp**: Catat hutang, `Cicil`, `Lunas`, dan `Tagih WA` dengan pesan sopan otomatis menggunakan nama toko terbaru.
- **Laporan 1 Layar, Export CSV & Backup Mandiri (.json)**: `Omzet Hari Ini`, `Estimasi Untung`, `Total Transaksi`, `5 Barang Terlaris`, Export Excel `.csv`, serta Backup & Restore `.json` via SAF.
- **Kompatibel Android 7–15 (termasuk Android 9)**: `minSdk = 24`, `targetSdk = 35`, ikon PNG multi-densitas, `extractNativeLibs = true`, `useLegacyPackaging = true`, dan APK Release bertanda tangan v1 + v2.

## GitHub Actions Release-Only CI/CD
Workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) hanya membangun **Release APK bertanda tangan** (`KasirWarung-release.apk`) tanpa build Debug.

Untuk menjaga tanda tangan (signature) tetap sama pada setiap rilis update (agar update langsung menimpa tanpa uninstall), simpan 4 secrets berikut di **Settings → Secrets and variables → Actions**:
- `SIGNING_KEY` (base64 dari file `.jks`)
- `KEY_ALIAS`
- `KEY_PASSWORD`
- `KEYSTORE_PASSWORD`

---
*dibuat dengan cinta vibecodingmom.ai*
