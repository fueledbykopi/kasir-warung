# Kasir Toko — Offline-First Android POS Master Template

Aplikasi kasir Android 100% **offline-first** yang ringan, cepat, andal dipakai jangka panjang, dan siap rebranding (white-label) untuk toko, minimarket, warung, dan UMKM Indonesia. Dibangun dengan **Kotlin**, **Jetpack Compose (Material 3)**, **Room Database**, **CameraX + ML Kit**, **Export Excel (.xlsx)**, dan **ESC/POS Bluetooth Thermal 58mm & 80mm**.

## Fitur Utama (v1.2.1)
- **Kompatibel Android 10 hingga Terbaru (API 29–35)**: Release APK bertanda tangan v1/v2/v3, berukuran ringan (~6,3 MB), langsung siap dikirim via WhatsApp.
- **Tur Cepat + Restore Data Pertama Kali**: Saat pertama kali dibuka, tampil **Tur Cepat (Quick Tour)** dengan tombol langsung **"Pulihkan Data Backup (.json)"** yang kompatibel mundur dengan seluruh file `.json` dari versi sebelumnya.
- **Panduan Penggunaan Lengkap (User Manual)**: Tersedia di ikon `?` kanan atas & menu Pengaturan.
- **Menu Produk Multi-Tampilan**: 3 layout yang bisa diganti instan (**Daftar**, **Grid 2 Kolom**, dan **Ringkas**).
- **Peringatan Stok Habis / Kurang + Restok Instan**: Saat transaksi melebihi stok, aplikasi otomatis memberi peringatan dan menawarkan penambahan stok langsung (`+5`, `+10`, `+20`, `+50`, atau manual).
- **Kasir Bersih & Opsi Batal Cepat**: Layar Kasir awal menampilkan tombol **Tambah Produk Pertama** + **Restore Data Backup (.json)**, dan setiap barang di keranjang memiliki tombol **Batal** 1-ketuk.
- **Export Excel Asli (.xlsx) & CSV**: Menghasilkan file Microsoft Excel `.xlsx` 4 sheet (**Ringkasan**, **Riwayat Transaksi**, **Daftar Produk**, **Buku Kasbon**) tanpa server.
- **Identitas Toko Dapat Diedit + Tema Ala iOS Terbaru**: **iOS Light** (default), **Frosted Blur**, **Liquid Glass**, dan **iOS Dark**.
- **Printer Thermal Bluetooth Multi-Merek (58mm & 80mm)**: Koneksi 3-lapis + chunked write untuk RPP02N, Eppos, Panda, VSC, ZJiang, Xprinter, Goojprt, Blueprint, Kassen, Iware, Bellav, Gprinter, dan Codesoft.
- **Zero Data Loss & Reliable Selamanya**: Room Database `exportSchema = true` + `DatabaseMigrations.kt` (tanpa destructive migration), auto-refresh tanggal harian saat aplikasi kembali dibuka (`ON_RESUME`), serta backup/restore atomik.

## Build White-Label 1-Klik via GitHub Actions
Selain push biasa ke `main`, Anda dapat membuka tab **Actions → Build Kasir Warung Release APK → Run workflow** lalu mengisi langsung:
- `store_name`, `store_address`, `store_phone`
- `primary_color_hex` (misal `0xFF007AFF` biru, `0xFF248A3D` hijau, `0xFFE11D48` merah)
- `application_id` unik klien (misal `com.kasir.warungbuani`)
- `update_json_url` Cloudflare Pages (opsional)

---
*Dibuat dengan cinta oleh CodingMom.ai*
