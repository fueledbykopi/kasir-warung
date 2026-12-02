package com.kasirwarung.pos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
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
    onFinish: () -> Unit
) {
    val slides = listOf(
        TourSlide(
            icon = Icons.Rounded.Storefront,
            badge = "1 dari 5",
            title = "Selamat Datang di $storeName",
            description = "Aplikasi kasir 100% offline, cepat, dan tanpa biaya bulanan. Anda dapat mengubah nama toko & gaya tema (iOS Light, Frosted Blur, Liquid Glass) kapan saja di Pengaturan.",
            accent = Color(0xFF007AFF)
        ),
        TourSlide(
            icon = Icons.Rounded.Inventory2,
            badge = "2 dari 5",
            title = "Tambahkan Produk Pertama",
            description = "Mulai dengan menekan tombol \"Tambah Produk Pertama\" di layar Kasir atau tab Produk. Isi nama barang, harga modal, harga jual, stok, dan scan barcode kemasan.",
            accent = Color(0xFF5856D6)
        ),
        TourSlide(
            icon = Icons.Rounded.PointOfSale,
            badge = "3 dari 5",
            title = "Kasir Cepat & Batal Mudah",
            description = "Ketuk produk untuk masuk keranjang. Salah pilih? Tekan tombol Batal langsung pada kartu produk. Saat bayar, pakai tombol cepat Uang Pas, 10rb–100rb untuk hitung kembalian otomatis.",
            accent = Color(0xFF248A3D)
        ),
        TourSlide(
            icon = Icons.Rounded.MenuBook,
            badge = "4 dari 5",
            title = "Buku Kasbon & Tagih WA",
            description = "Catat belanja hutang langsung dari Kasir atau tab Kasbon. Terima pembayaran cicilan, tandai lunas, dan kirim pengingat sopan ke pelanggan lewat WhatsApp dalam 1 ketukan.",
            accent = Color(0xFFFF9500)
        ),
        TourSlide(
            icon = Icons.Rounded.BarChart,
            badge = "5 dari 5",
            title = "Printer Thermal, Laporan & Backup",
            description = "Mendukung printer Bluetooth 58mm & 80mm populer (RPP02N, Eppos, Panda, Xprinter, ZJiang, Goojprt, Blueprint), kirim struk PNG ke WA, export Excel (.csv), dan backup mandiri (.json).",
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

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = current.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = current.icon,
                            contentDescription = null,
                            tint = current.accent,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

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

                Spacer(modifier = Modifier.height(24.dp))

                // Page Indicator Dots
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

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Kembali")
                        }
                    }

                    Button(
                        onClick = {
                            if (isLast) onFinish() else step += 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (isLast) "Mulai Sekarang" else "Lanjut",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
