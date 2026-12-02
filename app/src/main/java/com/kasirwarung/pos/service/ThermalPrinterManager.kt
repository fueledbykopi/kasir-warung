package com.kasirwarung.pos.service

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.SharedPreferences
import com.kasirwarung.pos.data.db.entity.PaymentMethod
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import com.kasirwarung.pos.util.FormatUtils
import com.kasirwarung.pos.util.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID

data class BluetoothPrinterDevice(
    val name: String,
    val address: String
)

enum class PrinterPaperWidth(val label: String, val columns: Int) {
    MM_58("58mm (32 karakter)", 32),
    MM_80("80mm (48 karakter)", 48)
}

data class PrinterConfig(
    val paperWidth: PrinterPaperWidth = PrinterPaperWidth.MM_58,
    val autoCut: Boolean = false,
    val openCashDrawer: Boolean = false,
    val extraFeedLines: Int = 3
)

/**
 * Manager cetak ESC/POS multi-merek untuk berbagai printer thermal Bluetooth populer di Indonesia:
 * RPP02N, Eppos, Panda, VSC, ZJiang (ZJ-5802/5809/8001), Xprinter (XP-58/P300/80),
 * Goojprt (PT-210/MTP-II), Blueprint (Eco/Lite/M80), Kassen, Iware, Bellav, Gprinter, Codesoft.
 *
 * Menggunakan koneksi 3-lapis (Secure SPP -> Insecure SPP -> RFCOMM Channel 1) dan pengiriman
 * data bertahap (chunked 256 byte) agar stabil di Android 7–15 dan printer buffer kecil.
 */
class ThermalPrinterManager(
    private val context: Context,
    private val prefs: SharedPreferences
) {
    private val bluetoothAdapter: BluetoothAdapter?
        get() {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            return manager?.adapter
        }

    fun getSavedPrinter(): BluetoothPrinterDevice? {
        val address = prefs.getString(KEY_PRINTER_ADDRESS, null) ?: return null
        val name = prefs.getString(KEY_PRINTER_NAME, null) ?: "Printer Thermal"
        return BluetoothPrinterDevice(name = name, address = address)
    }

    fun savePrinter(device: BluetoothPrinterDevice) {
        prefs.edit()
            .putString(KEY_PRINTER_NAME, device.name)
            .putString(KEY_PRINTER_ADDRESS, device.address)
            .apply()
    }

    fun clearSavedPrinter() {
        prefs.edit()
            .remove(KEY_PRINTER_NAME)
            .remove(KEY_PRINTER_ADDRESS)
            .apply()
    }

    fun getPrinterConfig(): PrinterConfig {
        val widthRaw = prefs.getString(KEY_PAPER_WIDTH, PrinterPaperWidth.MM_58.name)
        val width = PrinterPaperWidth.entries.firstOrNull { it.name == widthRaw }
            ?: PrinterPaperWidth.MM_58
        return PrinterConfig(
            paperWidth = width,
            autoCut = prefs.getBoolean(KEY_AUTO_CUT, false),
            openCashDrawer = prefs.getBoolean(KEY_CASH_DRAWER, false),
            extraFeedLines = prefs.getInt(KEY_FEED_LINES, 3).coerceIn(1, 6)
        )
    }

    fun savePrinterConfig(config: PrinterConfig) {
        prefs.edit()
            .putString(KEY_PAPER_WIDTH, config.paperWidth.name)
            .putBoolean(KEY_AUTO_CUT, config.autoCut)
            .putBoolean(KEY_CASH_DRAWER, config.openCashDrawer)
            .putInt(KEY_FEED_LINES, config.extraFeedLines.coerceIn(1, 6))
            .apply()
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): Result<List<BluetoothPrinterDevice>> {
        if (!PermissionUtils.hasBluetoothPermissions(context)) {
            return Result.failure(SecurityException("Izin Bluetooth belum diberikan"))
        }
        val adapter = bluetoothAdapter
            ?: return Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth"))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth belum aktif. Nyalakan Bluetooth terlebih dahulu."))
        }

        val bonded = adapter.bondedDevices.orEmpty()
        val devices = bonded.map { device: BluetoothDevice ->
            BluetoothPrinterDevice(
                name = device.name?.takeIf { it.isNotBlank() } ?: "Perangkat Tanpa Nama",
                address = device.address
            )
        }.sortedWith(
            // Urutkan nama yang mengandung ciri khas printer thermal di paling atas
            compareByDescending<BluetoothPrinterDevice> { looksLikeThermalPrinter(it.name) }
                .thenBy { it.name.lowercase() }
        )

        return Result.success(devices)
    }

    suspend fun printReceipt(data: TransactionWithItems, store: StoreProfile): Result<Unit> {
        val saved = getSavedPrinter()
            ?: return Result.failure(IllegalStateException("Printer belum dipilih. Pilih printer di Pengaturan."))
        val config = getPrinterConfig()
        val payload = buildReceiptBytes(data, store, config)
        return sendBytesToPrinter(saved.address, payload)
    }

    suspend fun printTestPage(store: StoreProfile): Result<Unit> {
        val saved = getSavedPrinter()
            ?: return Result.failure(IllegalStateException("Printer belum dipilih. Pilih printer terlebih dahulu."))
        val config = getPrinterConfig()
        val payload = buildTestPageBytes(store, config)
        return sendBytesToPrinter(saved.address, payload)
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendBytesToPrinter(address: String, bytes: ByteArray): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!PermissionUtils.hasBluetoothPermissions(context)) {
                return@withContext Result.failure(SecurityException("Izin Bluetooth belum diberikan"))
            }
            val adapter = bluetoothAdapter
                ?: return@withContext Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth"))
            if (!adapter.isEnabled) {
                return@withContext Result.failure(IllegalStateException("Bluetooth mati. Aktifkan Bluetooth lalu coba lagi."))
            }

            try {
                if (adapter.isDiscovering) {
                    adapter.cancelDiscovery()
                }
                val device = adapter.getRemoteDevice(address)
                val socket = connectWithFallback(device)
                socket.use { btSocket ->
                    val output = btSocket.outputStream
                    // Kirim bertahap per 256 byte agar printer buffer kecil (Goojprt, RPP02N, Eppos, Panda) tidak terpotong
                    var offset = 0
                    while (offset < bytes.size) {
                        val length = minOf(CHUNK_SIZE_BYTES, bytes.size - offset)
                        output.write(bytes, offset, length)
                        output.flush()
                        offset += length
                        if (offset < bytes.size) {
                            delay(CHUNK_DELAY_MS)
                        }
                    }
                    delay(220L)
                }
                Result.success(Unit)
            } catch (e: IOException) {
                Result.failure(
                    IOException(
                        "Gagal terhubung ke printer. Pastikan printer menyala, kertas terpasang, dan berada dekat HP.",
                        e
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Koneksi 3-lapis untuk mendukung hampir semua printer thermal Bluetooth murah & bermerek:
     * 1. Secure SPP UUID
     * 2. Insecure SPP UUID (wajib untuk banyak printer PIN 0000/1234 di Android 9–14)
     * 3. RFCOMM Channel 1 reflection fallback (solusi untuk ZJiang, Goojprt, Panda, Eppos)
     */
    @SuppressLint("MissingPermission")
    private fun connectWithFallback(device: BluetoothDevice): BluetoothSocket {
        val attempts: List<() -> BluetoothSocket> = listOf(
            { device.createRfcommSocketToServiceRecord(SPP_UUID) },
            { device.createInsecureRfcommSocketToServiceRecord(SPP_UUID) },
            {
                val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                method.invoke(device, 1) as BluetoothSocket
            }
        )

        var lastError: Exception? = null
        for (createSocket in attempts) {
            var socket: BluetoothSocket? = null
            try {
                socket = createSocket()
                socket.connect()
                return socket
            } catch (e: Exception) {
                lastError = e
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
            }
        }
        throw IOException("Semua metode koneksi Bluetooth gagal", lastError)
    }

    fun buildReceiptBytes(
        data: TransactionWithItems,
        store: StoreProfile,
        config: PrinterConfig = PrinterConfig()
    ): ByteArray {
        val tx = data.transaction
        val width = config.paperWidth.columns
        val divider = "-".repeat(width)
        val out = ByteArrayOutputStream()
        val charset = Charsets.ISO_8859_1

        fun writeRaw(vararg bytes: Int) = bytes.forEach { out.write(it) }
        fun writeLine(text: String = "") = out.write("$text\n".toByteArray(charset))

        // Reset & Init ESC/POS
        writeRaw(0x1B, 0x40)

        // Optional buka laci kasir (RJ11)
        if (config.openCashDrawer) {
            writeRaw(0x1B, 0x70, 0x00, 0x19, 0xFA)
        }

        // Header toko
        writeRaw(0x1B, 0x61, 0x01) // Center
        writeRaw(0x1B, 0x45, 0x01) // Bold on
        writeRaw(0x1D, 0x21, 0x01) // Double height
        writeLine(sanitizeAscii(store.name).take(width))
        writeRaw(0x1D, 0x21, 0x00) // Normal size
        writeRaw(0x1B, 0x45, 0x00) // Bold off

        if (store.address.isNotBlank()) {
            wrapLine(sanitizeAscii(store.address), width).forEach { writeLine(it) }
        }
        if (store.phone.isNotBlank()) {
            writeLine("Telp: ${sanitizeAscii(store.phone)}")
        }

        // Info Transaksi
        writeRaw(0x1B, 0x61, 0x00) // Left
        writeLine(divider)
        writeLine(formatLeftRight("No:", tx.receiptNumber, width))
        writeLine(formatLeftRight("Tgl:", FormatUtils.formatReceiptDateTime(tx.timestamp), width))
        if (tx.customerName.isNotBlank()) {
            writeLine(formatLeftRight("Plgn:", sanitizeAscii(tx.customerName), width))
        }
        writeLine(divider)

        // Daftar barang
        data.items.forEach { item ->
            wrapLine(sanitizeAscii(item.productName), width).forEach { writeLine(it) }
            val qtyDetail = " ${item.quantity} x ${FormatUtils.formatNumber(item.sellingPrice)}"
            val subtotalStr = FormatUtils.formatNumber(item.subtotal)
            writeLine(formatLeftRight(qtyDetail, subtotalStr, width))
        }

        writeLine(divider)

        // Total & Pembayaran
        writeRaw(0x1B, 0x45, 0x01)
        writeLine(formatLeftRight("TOTAL", FormatUtils.formatRupiah(tx.totalAmount), width))
        writeRaw(0x1B, 0x45, 0x00)

        if (tx.paymentMethod == PaymentMethod.KASBON) {
            writeLine(formatLeftRight("Metode", "KASBON (HUTANG)", width))
            writeLine(formatLeftRight("Sisa", FormatUtils.formatRupiah(tx.totalAmount), width))
        } else {
            writeLine(formatLeftRight("Tunai", FormatUtils.formatRupiah(tx.paidAmount), width))
            writeLine(formatLeftRight("Kembali", FormatUtils.formatRupiah(tx.changeAmount), width))
        }

        writeLine(divider)

        // Footer
        writeRaw(0x1B, 0x61, 0x01) // Center
        wrapLine(sanitizeAscii(store.receiptFooter), width).forEach { writeLine(it) }
        repeat(config.extraFeedLines) { writeLine("") }

        // Optional Auto-Cut (GS V 66 0) untuk printer 80mm / berkutter
        if (config.autoCut) {
            writeRaw(0x1D, 0x56, 0x42, 0x00)
        }
        writeRaw(0x1B, 0x61, 0x00)

        return out.toByteArray()
    }

    private fun buildTestPageBytes(store: StoreProfile, config: PrinterConfig): ByteArray {
        val width = config.paperWidth.columns
        val divider = "-".repeat(width)
        val out = ByteArrayOutputStream()
        val charset = Charsets.ISO_8859_1

        fun writeRaw(vararg bytes: Int) = bytes.forEach { out.write(it) }
        fun writeLine(text: String = "") = out.write("$text\n".toByteArray(charset))

        writeRaw(0x1B, 0x40)
        writeRaw(0x1B, 0x61, 0x01)
        writeRaw(0x1B, 0x45, 0x01)
        writeLine(sanitizeAscii(store.name).take(width))
        writeRaw(0x1B, 0x45, 0x00)
        writeLine("TES CETAK ${config.paperWidth.label.uppercase()}")
        writeLine(divider)
        writeLine("Printer Bluetooth siap dipakai!")
        writeLine(FormatUtils.formatReceiptDateTime(System.currentTimeMillis()))
        writeLine(divider)
        wrapLine(sanitizeAscii(store.receiptFooter), width).forEach { writeLine(it) }
        repeat(config.extraFeedLines) { writeLine("") }
        if (config.autoCut) {
            writeRaw(0x1D, 0x56, 0x42, 0x00)
        }
        return out.toByteArray()
    }

    private fun looksLikeThermalPrinter(deviceName: String): Boolean {
        val lower = deviceName.lowercase()
        val keywords = listOf(
            "rpp", "eppos", "panda", "vsc", "zj", "zjiang", "xp", "xprinter",
            "mtp", "pt-", "goojprt", "blueprint", "kassen", "iware", "bellav",
            "gprinter", "codesoft", "pos", "printer", "thermal", "bt-58", "bt-80", "58mm", "80mm"
        )
        return keywords.any { lower.contains(it) }
    }

    private fun formatLeftRight(left: String, right: String, width: Int): String {
        val maxLeft = (width - right.length - 1).coerceAtLeast(1)
        val trimmedLeft = if (left.length > maxLeft) left.take(maxLeft) else left
        val spaces = (width - trimmedLeft.length - right.length).coerceAtLeast(1)
        return trimmedLeft + " ".repeat(spaces) + right
    }

    private fun wrapLine(text: String, width: Int): List<String> {
        if (text.length <= width) return listOf(text)
        val result = mutableListOf<String>()
        var current = StringBuilder()
        text.split(" ").forEach { word ->
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= width) {
                current.append(' ').append(word)
            } else {
                result.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) {
            result.add(current.toString())
        }
        return result
    }

    private fun sanitizeAscii(input: String): String {
        return input.map { ch -> if (ch.code in 32..126) ch else ' ' }.joinToString("").trim()
    }

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val CHUNK_SIZE_BYTES = 256
        private const val CHUNK_DELAY_MS = 15L
        private const val KEY_PRINTER_NAME = "bt_printer_name"
        private const val KEY_PRINTER_ADDRESS = "bt_printer_address"
        private const val KEY_PAPER_WIDTH = "bt_printer_paper_width"
        private const val KEY_AUTO_CUT = "bt_printer_auto_cut"
        private const val KEY_CASH_DRAWER = "bt_printer_cash_drawer"
        private const val KEY_FEED_LINES = "bt_printer_feed_lines"
    }
}
