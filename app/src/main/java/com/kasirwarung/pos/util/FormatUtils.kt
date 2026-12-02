package com.kasirwarung.pos.util

import com.kasirwarung.pos.AppConfig
import java.net.URLEncoder
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FormatUtils {

    private val indonesianMonths = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    private fun createRupiahFormatter(): DecimalFormat {
        val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        return DecimalFormat("#,###", symbols)
    }

    /**
     * Format nominal ke Rupiah Indonesia: "Rp 10.000" (pemisah titik, tanpa desimal).
     */
    fun formatRupiah(amount: Long): String {
        val formatter = createRupiahFormatter()
        return if (amount < 0L) {
            "-Rp ${formatter.format(kotlin.math.abs(amount))}"
        } else {
            "Rp ${formatter.format(amount)}"
        }
    }

    /**
     * Format angka ribuan tanpa prefix "Rp" (contoh: "10.000") untuk struk 58mm yang ringkas.
     */
    fun formatNumber(amount: Long): String {
        val formatter = createRupiahFormatter()
        return formatter.format(amount)
    }

    /**
     * Parse input angka rupiah bebas karakter non-digit menjadi Long.
     */
    fun parseRupiahInput(raw: String): Long {
        val digits = raw.filter { it.isDigit() }
        return digits.toLongOrNull() ?: 0L
    }

    /**
     * Format tanggal singkat bahasa Indonesia, misal: "02 Des 2026, 14:30".
     */
    fun formatShortDateTime(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = indonesianMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return "$day $month $year, $hour:$minute"
    }

    /**
     * Format tanggal ringkas untuk struk thermal & PNG: "02/12/2026 14:30".
     */
    fun formatReceiptDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }

    /**
     * Format tanggal untuk nama file export/backup: "20261202_1430".
     */
    fun formatFileTimestamp(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        return sdf.format(Date(millis))
    }

    /**
     * Rentang waktu hari ini [00:00:00.000, 23:59:59.999] pada zona waktu perangkat.
     */
    fun todayRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val end = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        return start to end
    }

    /**
     * Normalisasi nomor HP Indonesia menjadi format internasional WA (628...).
     * Mengembalikan string kosong jika tidak ada digit valid.
     */
    fun normalizeWhatsAppPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62${digits.drop(1)}"
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    /**
     * Membangun pesan pengingat kasbon yang sopan sesuai spesifikasi.
     */
    fun buildKasbonReminderMessage(
        customerName: String,
        remainingDebt: Long,
        storeName: String = AppConfig.STORE_NAME
    ): String {
        val safeName = customerName.trim().ifEmpty { "Pelanggan" }
        val formattedDebt = formatRupiah(remainingDebt)
        return "Halo Kak $safeName, sekadar mengingatkan ada catatan belanja di $storeName sebesar $formattedDebt. Terima kasih ya Kak!"
    }

    /**
     * Membangun URL WhatsApp (https://wa.me/62...) dengan pesan tagihan siap kirim.
     */
    fun buildKasbonWhatsAppUrl(
        customerName: String,
        customerPhone: String,
        remainingDebt: Long,
        storeName: String = AppConfig.STORE_NAME
    ): String {
        val normalizedPhone = normalizeWhatsAppPhone(customerPhone)
        val message = buildKasbonReminderMessage(customerName, remainingDebt, storeName)
        val encodedText = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return if (normalizedPhone.isNotEmpty()) {
            "https://wa.me/$normalizedPhone?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }
    }
}
