package com.kasirwarung.pos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private data class TourSlide(
    val icon: ImageVector,
    val badge: String,
    val title: String,
    val description: String,
    val accent: Color
)

@Composable
fun QuickTourDialog(
    storeName: String,
    onRequestRestoreBackup: () -> Unit,
    onFinish: () -> Unit
) {
    val slides = listOf(
        TourSlide(
            icon = Icons.Rounded.Storefront,
            badge = "1 dari 5",
            title = "Selamat Datang di $storeName",
            description = "Aplikasi kasir 100% offline, cepat, dan andal dipakai jangka panjang tanpa biaya bulanan. Jika Anda sudah punya file backup .json dari versi atau HP sebelumnya, Anda bisa langsung memulihkannya sekarang.",
            accent = Color(0xFF007AFF)
        ),
        TourSlide(
            icon = Icons.Rounded.Inventory2,
            badge = "2 dari 5",
            title = "Tambahkan Produk & Pilih Tampilan",
            description = "Tekan \"Tambah Produk Pertama\" di Kasir atau tab Produk. Di tab Produk tersedia 3 pilihan tampilan (Daftar, Grid, Ringkas) agar mudah mengelola puluhan hingga ratusan barang.",
            accent = Color(0xFF5856D6)
        ),
        TourSlide(
            icon = Icons.Rounded.PointOfSale,
            badge = "3 dari 5",
            title = "Kasir Cepat, Cek Stok & Batal Mudah",
            description = "Ketuk produk untuk masuk keranjang (atau tekan Batal jika salah pilih). Jika stok habis/kurang, aplikasi langsung memberi tahu dan menawarkan tambah stok dalam 1 ketukan.",
            accent = Color(0xFF248A3D)
        ),
        TourSlide(
            icon = Icons.Rounded.MenuBook,
            badge = "4 dari 5",
            title = "Buku Kasbon & Tagih WhatsApp",
            description = "Catat belanja hutang langsung dari Kasir atau tab Kasbon. Terima pembayaran cicilan, tandai lunas, dan kirim pengingat sopan ke pelanggan lewat WhatsApp.",
            accent = Color(0xFFFF9500)
        ),
        TourSlide(
            icon = Icons.Rounded.BarChart,
            badge = "5 dari 5",
            title = "Printer Thermal, Excel (.xlsx) & Backup",
            description = "Mendukung printer Bluetooth 58mm & 80mm populer, kirim struk gambar ke WA, export laporan langsung ke Excel (.xlsx) & CSV, serta backup mandiri (.json).",
            accent = Color(0xFF32ADE6)
        )
    )

    var step by rememberSaveable { mutableIntStateOf(0) }
    val current = slides[step]
    val isLast = step == slides.lastIndex

    Dialog(
        onDismissRequest = onFinish,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = current.accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Tur Cepat • ${current.badge}",
                            style = MaterialTheme.typography.labelMedium,
                            color = current.accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    TextButton(onClick = onFinish) {
                        Text("Lewati")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = current.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = current.icon,
                            contentDescription = null,
                            tint = current.accent,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = current.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = current.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (step == 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = onRequestRestoreBackup,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore Backup (.json)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.indices.forEach { index ->
                        val active = index == step
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) current.accent else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                        ) {
                            Text("Kembali", maxLines = 1)
                        }
                    }

                    Button(
                        onClick = {
                            if (isLast) onFinish() else step += 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text(
                            text = if (isLast) "Mulai Sekarang" else "Lanjut",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
