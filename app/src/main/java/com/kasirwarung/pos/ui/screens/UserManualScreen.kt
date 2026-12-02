package com.kasirwarung.pos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kasirwarung.pos.ui.components.SoftCard

private data class ManualSection(
    val icon: ImageVector,
    val title: String,
    val steps: List<String>
)

@Composable
fun UserManualScreen(
    onReplayQuickTour: () -> Unit
) {
    val sections = listOf(
        ManualSection(
            icon = Icons.Rounded.Storefront,
            title = "1. Mengatur Identitas Toko",
            steps = listOf(
                "Buka menu Pengaturan (ikon gerigi di kanan atas).",
                "Pada bagian Identitas Toko, ketuk tombol \"Ubah Identitas Toko\".",
                "Isi Nama Toko, Alamat, No. HP/WA, dan Footer Struk lalu simpan.",
                "Perubahan langsung tampil di header aplikasi, struk cetak, struk gambar WA, dan pesan tagihan kasbon."
            )
        ),
        ManualSection(
            icon = Icons.Rounded.Inventory2,
            title = "2. Menambahkan & Mengelola Produk",
            steps = listOf(
                "Saat pertama kali memakai aplikasi, ketuk \"Tambah Produk Pertama\" di menu Kasir, atau tekan \"Restore Data Backup (.json)\" jika sudah punya backup dari versi/HP sebelumnya.",
                "Masukkan Nama Produk, Barcode (bisa tekan ikon scan kamera), Kategori, Harga Modal, Harga Jual, dan Stok.",
                "Di tab Produk tersedia 3 pilihan tampilan (Daftar, Grid, Ringkas) agar nyaman mengelola banyak barang.",
                "Ketuk produk di tab Produk kapan saja untuk mengubah harga/stok atau menghapusnya."
            )
        ),
        ManualSection(
            icon = Icons.Rounded.PointOfSale,
            title = "3. Transaksi Kasir, Cek Stok & Batal",
            steps = listOf(
                "Ketuk produk pada layar Kasir (atau scan barcode) untuk memasukkan ke keranjang.",
                "Jika stok barang habis atau jumlah transaksi melebihi stok, aplikasi otomatis memberi peringatan dan menawarkan tombol cepat untuk menambah stok.",
                "Untuk mengurangi jumlah, tekan tombol (-). Untuk langsung membatalkan barang dari keranjang, tekan tombol \"Batal\" pada kartu produk.",
                "Ketuk bar keranjang di bawah untuk Pembayaran Tunai (tombol cepat Uang Pas, 10rb–100rb) atau Kasbon, lalu pilih \"Cetak Struk\" atau \"Kirim Struk (WA)\"."
            )
        ),
        ManualSection(
            icon = Icons.Rounded.MenuBook,
            title = "4. Buku Kasbon & Tagih WhatsApp",
            steps = listOf(
                "Kasbon dari transaksi Kasir otomatis masuk ke tab Kasbon. Anda juga bisa menambah kasbon manual lewat tombol \"Catat Kasbon\".",
                "Gunakan tombol \"Cicil\" saat pelanggan membayar sebagian, atau \"Lunas\" saat hutang diselesaikan.",
                "Ketuk tombol hijau \"Tagih WA\" untuk membuka WhatsApp dengan pesan pengingat sopan yang sudah terisi otomatis."
            )
        ),
        ManualSection(
            icon = Icons.Rounded.Bluetooth,
            title = "5. Printer Thermal Bluetooth (58mm & 80mm)",
            steps = listOf(
                "Nyalakan printer thermal Bluetooth Anda dan pasangkan (pair) dulu di Pengaturan Bluetooth HP (PIN umum: 0000 atau 1234).",
                "Buka Pengaturan di aplikasi -> pilih ukuran kertas (58mm untuk RPP02N, Eppos, Panda, VSC, ZJ-5802, Goojprt PT-210, Blueprint Lite; atau 80mm untuk Xprinter XP-80, Blueprint M80, Kassen).",
                "Tekan \"Pilih Printer\", pilih nama printer Anda, lalu tekan \"Tes Cetak\".",
                "Aktifkan opsi Auto-Cut hanya jika printer Anda memiliki pisau pemotong kertas otomatis."
            )
        ),
        ManualSection(
            icon = Icons.Rounded.BarChart,
            title = "6. Laporan, Export Excel (.xlsx) & Backup Mandiri",
            steps = listOf(
                "Tab Laporan menampilkan Omzet Hari Ini, Estimasi Untung, Total Transaksi, dan 5 Barang Terlaris.",
                "Ketuk salah satu Transaksi Terakhir untuk mencetak ulang atau mengirim ulang struk digitalnya.",
                "Gunakan \"Export Data ke Excel (.xlsx)\" untuk menyimpan laporan lengkap 4 sheet (Ringkasan, Transaksi, Produk, Kasbon) atau \"Export Riwayat (.csv)\".",
                "Lakukan \"Backup Data (.json)\" secara berkala di Pengaturan. File .json selalu kompatibel dengan versi terbaru saat pindah HP."
            )
        ),
        ManualSection(
            icon = Icons.Rounded.Palette,
            title = "7. Ganti Tema & Update Tanpa Hilang Data",
            steps = listOf(
                "Di menu Pengaturan -> Tampilan & Tema, pilih iOS Light, Frosted Blur, Liquid Glass, atau iOS Dark sesuai selera.",
                "Saat versi baru tersedia, cukup install APK pembaruan menimpa aplikasi lama (tanpa uninstall) agar seluruh produk, transaksi, dan kasbon tetap utuh."
            )
        )
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Panduan Lengkap Kasir Warung",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ikuti panduan singkat berikut untuk memaksimalkan operasional warung Anda secara 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onReplayQuickTour,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Putar Ulang Tur Cepat", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        items(sections) { section ->
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    section.steps.forEachIndexed { idx, stepText ->
                        Text(
                            text = "• $stepText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}
