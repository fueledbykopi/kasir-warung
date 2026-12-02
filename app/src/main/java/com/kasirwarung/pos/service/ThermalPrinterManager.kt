package com.kasirwarung.pos.service

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.SharedPreferences
import com.kasirwarung.pos.AppConfig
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

/**
 * Manager cetak ESC/POS untuk printer thermal Bluetooth 58mm (32 karakter per baris).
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

    fun isBluetoothAvailable(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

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
        }.sortedBy { it.name.lowercase() }

        return Result.success(devices)
    }

    suspend fun printReceipt(data: TransactionWithItems): Result<Unit> {
        val saved = getSavedPrinter()
            ?: return Result.failure(IllegalStateException("Printer belum dipilih. Pilih printer di Pengaturan."))
        val payload = buildReceiptBytes(data)
        return sendBytesToPrinter(saved.address, payload)
    }

    suspend fun printTestPage(): Result<Unit> {
        val saved = getSavedPrinter()
            ?: return Result.failure(IllegalStateException("Printer belum dipilih. Pilih printer terlebih dahulu."))
        val payload = buildTestPageBytes()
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
                val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                socket.use { btSocket ->
                    btSocket.connect()
                    val output = btSocket.outputStream
                    output.write(bytes)
                    output.flush()
                    // Jeda singkat agar printer thermal murah selesai menerima buffer terakhir
                    delay(180L)
                }
                Result.success(Unit)
            } catch (e: IOException) {
                Result.failure(
                    IOException(
                        "Gagal terhubung ke printer. Pastikan printer menyala & berada dekat HP.",
                        e
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun buildReceiptBytes(data: TransactionWithItems): ByteArray {
        val tx = data.transaction
        val out = ByteArrayOutputStream()
        val charset = Charsets.ISO_8859_1

        fun writeRaw(vararg bytes: Int) {
            bytes.forEach { out.write(it) }
        }

        fun writeLine(text: String = "") {
            out.write("$text\n".toByteArray(charset))
        }

        // Init printer
        writeRaw(0x1B, 0x40)

        // Header toko (Center + Bold + Double Height)
        writeRaw(0x1B, 0x61, 0x01) // Center
        writeRaw(0x1B, 0x45, 0x01) // Bold on
        writeRaw(0x1D, 0x21, 0x01) // Double height
        writeLine(sanitizeAscii(AppConfig.STORE_NAME).take(LINE_WIDTH))
        writeRaw(0x1D, 0x21, 0x00) // Normal size
        writeRaw(0x1B, 0x45, 0x00) // Bold off

        wrapLine(sanitizeAscii(AppConfig.STORE_ADDRESS), LINE_WIDTH).forEach { writeLine(it) }
        if (AppConfig.STORE_PHONE.isNotBlank()) {
            writeLine("Telp: ${sanitizeAscii(AppConfig.STORE_PHONE)}")
        }

        // Divider
        writeRaw(0x1B, 0x61, 0x00) // Left
        writeLine(DIVIDER)
        writeLine(formatLeftRight("No:", tx.receiptNumber))
        writeLine(formatLeftRight("Tgl:", FormatUtils.formatReceiptDateTime(tx.timestamp)))
        if (tx.customerName.isNotBlank()) {
            writeLine(formatLeftRight("Plgn:", sanitizeAscii(tx.customerName)))
        }
        writeLine(DIVIDER)

        // Daftar barang
        data.items.forEach { item ->
            wrapLine(sanitizeAscii(item.productName), LINE_WIDTH).forEach { writeLine(it) }
            val qtyDetail = " ${item.quantity} x ${FormatUtils.formatNumber(item.sellingPrice)}"
            val subtotalStr = FormatUtils.formatNumber(item.subtotal)
            writeLine(formatLeftRight(qtyDetail, subtotalStr))
        }

        writeLine(DIVIDER)

        // Total & Pembayaran
        writeRaw(0x1B, 0x45, 0x01) // Bold on
        writeLine(formatLeftRight("TOTAL", FormatUtils.formatRupiah(tx.totalAmount)))
        writeRaw(0x1B, 0x45, 0x00) // Bold off

        if (tx.paymentMethod == PaymentMethod.KASBON) {
            writeLine(formatLeftRight("Metode", "KASBON (HUTANG)"))
            writeLine(formatLeftRight("Sisa", FormatUtils.formatRupiah(tx.totalAmount)))
        } else {
            writeLine(formatLeftRight("Tunai", FormatUtils.formatRupiah(tx.paidAmount)))
            writeLine(formatLeftRight("Kembali", FormatUtils.formatRupiah(tx.changeAmount)))
        }

        writeLine(DIVIDER)

        // Footer
        writeRaw(0x1B, 0x61, 0x01) // Center
        wrapLine(sanitizeAscii(AppConfig.RECEIPT_FOOTER), LINE_WIDTH).forEach { writeLine(it) }
        writeLine("")
        writeLine("")
        writeLine("")
        writeRaw(0x1B, 0x61, 0x00) // Reset align left

        return out.toByteArray()
    }

    private fun buildTestPageBytes(): ByteArray {
        val out = ByteArrayOutputStream()
        val charset = Charsets.ISO_8859_1
        fun writeRaw(vararg bytes: Int) = bytes.forEach { out.write(it) }
        fun writeLine(text: String = "") = out.write("$text\n".toByteArray(charset))

        writeRaw(0x1B, 0x40)
        writeRaw(0x1B, 0x61, 0x01)
        writeRaw(0x1B, 0x45, 0x01)
        writeLine(sanitizeAscii(AppConfig.STORE_NAME).take(LINE_WIDTH))
        writeRaw(0x1B, 0x45, 0x00)
        writeLine("TES CETAK PRINTER 58MM")
        writeLine(DIVIDER)
        writeLine("Printer Bluetooth terhubung!")
        writeLine(FormatUtils.formatReceiptDateTime(System.currentTimeMillis()))
        writeLine(DIVIDER)
        writeLine(sanitizeAscii(AppConfig.RECEIPT_FOOTER))
        writeLine("")
        writeLine("")
        writeLine("")
        return out.toByteArray()
    }

    private fun formatLeftRight(left: String, right: String): String {
        val maxLeft = (LINE_WIDTH - right.length - 1).coerceAtLeast(1)
        val trimmedLeft = if (left.length > maxLeft) left.take(maxLeft) else left
        val spaces = (LINE_WIDTH - trimmedLeft.length - right.length).coerceAtLeast(1)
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
        private const val LINE_WIDTH = 32
        private const val DIVIDER = "--------------------------------"
        private const val KEY_PRINTER_NAME = "bt_printer_name"
        private const val KEY_PRINTER_ADDRESS = "bt_printer_address"
    }
}
