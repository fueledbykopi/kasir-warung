package com.kasirwarung.pos.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.kasirwarung.pos.AppConfig
import com.kasirwarung.pos.data.db.entity.PaymentMethod
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import com.kasirwarung.pos.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generator Struk Digital berformat PNG bersih dan ringan untuk dibagikan
 * melalui Android Share Sheet (WhatsApp, dll.) tanpa server.
 */
object ReceiptImageGenerator {

    private const val WIDTH_PX = 640
    private const val PADDING_X = 44f
    private const val CONTENT_WIDTH = WIDTH_PX - (PADDING_X * 2)

    suspend fun generateAndShare(
        context: Context,
        data: TransactionWithItems,
        store: StoreProfile = StoreProfile()
    ): Result<Unit> {
        return try {
            val file = withContext(Dispatchers.IO) {
                renderReceiptToPngFile(context, data, store)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Struk belanja dari ${store.name} (${data.transaction.receiptNumber})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Kirim Struk Belanja").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun renderReceiptToPngFile(
        context: Context,
        data: TransactionWithItems,
        store: StoreProfile
    ): File {
        val tx = data.transaction

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C1C1E")
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val bodyRightPaint = Paint(bodyPaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E6E73")
            textSize = 20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val totalLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val totalRightPaint = Paint(totalLeftPaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (tx.paymentMethod == PaymentMethod.KASBON) {
                Color.parseColor("#D97706")
            } else {
                Color.parseColor("#15803D")
            }
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val dashedLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C7C7CC")
            strokeWidth = 2f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }
        val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AppConfig.PRIMARY_COLOR_HEX.toInt()
            style = Paint.Style.FILL
        }

        val addressLines = wrapText(store.address, subtitlePaint, CONTENT_WIDTH)
        val footerLines = wrapText(store.receiptFooter, subtitlePaint, CONTENT_WIDTH)

        // Hitung tinggi dinamis
        var height = 72f // top accent + padding
        height += 42f // store name
        if (store.address.isNotBlank()) height += addressLines.size * 28f
        if (store.phone.isNotBlank()) height += 28f
        height += 32f // divider
        height += 30f * (if (tx.customerName.isNotBlank()) 3 else 2) // meta lines
        height += 32f // divider
        data.items.forEach { item ->
            val nameLines = wrapText(item.productName, bodyPaint, CONTENT_WIDTH)
            height += nameLines.size * 28f + 30f + 10f
        }
        height += 32f // divider
        height += 44f // total
        height += if (tx.paymentMethod == PaymentMethod.KASBON) 64f else 68f
        height += 40f // divider
        height += 34f // status badge
        height += footerLines.size * 28f
        height += 64f // bottom margin

        val bitmap = Bitmap.createBitmap(WIDTH_PX, height.toInt().coerceAtLeast(420), Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            // Top brand bar
            canvas.drawRect(0f, 0f, WIDTH_PX.toFloat(), 14f, accentBarPaint)

            var y = 68f
            val centerX = WIDTH_PX / 2f

            // Store header
            canvas.drawText(store.name, centerX, y, titlePaint)
            y += 34f
            if (store.address.isNotBlank()) {
                addressLines.forEach { line ->
                    canvas.drawText(line, centerX, y, subtitlePaint)
                    y += 28f
                }
            }
            if (store.phone.isNotBlank()) {
                canvas.drawText("Telp: ${store.phone}", centerX, y, subtitlePaint)
                y += 28f
            }

            y += 10f
            canvas.drawLine(PADDING_X, y, WIDTH_PX - PADDING_X, y, dashedLinePaint)
            y += 32f

            // Transaction metadata
            canvas.drawText("No. Struk", PADDING_X, y, mutedPaint)
            canvas.drawText(tx.receiptNumber, WIDTH_PX - PADDING_X, y, bodyRightPaint)
            y += 30f

            canvas.drawText("Tanggal", PADDING_X, y, mutedPaint)
            canvas.drawText(
                FormatUtils.formatReceiptDateTime(tx.timestamp),
                WIDTH_PX - PADDING_X,
                y,
                bodyRightPaint
            )
            y += 30f

            if (tx.customerName.isNotBlank()) {
                canvas.drawText("Pelanggan", PADDING_X, y, mutedPaint)
                canvas.drawText(tx.customerName, WIDTH_PX - PADDING_X, y, bodyRightPaint)
                y += 30f
            }

            y += 8f
            canvas.drawLine(PADDING_X, y, WIDTH_PX - PADDING_X, y, dashedLinePaint)
            y += 34f

            // Line items
            data.items.forEach { item ->
                val nameLines = wrapText(item.productName, bodyPaint, CONTENT_WIDTH)
                nameLines.forEach { line ->
                    canvas.drawText(line, PADDING_X, y, bodyPaint)
                    y += 28f
                }
                val qtyStr = "${item.quantity} x ${FormatUtils.formatRupiah(item.sellingPrice)}"
                val subStr = FormatUtils.formatRupiah(item.subtotal)
                canvas.drawText(qtyStr, PADDING_X, y, mutedPaint)
                canvas.drawText(subStr, WIDTH_PX - PADDING_X, y, bodyRightPaint)
                y += 36f
            }

            y += 4f
            canvas.drawLine(PADDING_X, y, WIDTH_PX - PADDING_X, y, dashedLinePaint)
            y += 42f

            // Totals
            canvas.drawText("TOTAL", PADDING_X, y, totalLeftPaint)
            canvas.drawText(
                FormatUtils.formatRupiah(tx.totalAmount),
                WIDTH_PX - PADDING_X,
                y,
                totalRightPaint
            )
            y += 38f

            if (tx.paymentMethod == PaymentMethod.KASBON) {
                canvas.drawText("Metode", PADDING_X, y, mutedPaint)
                canvas.drawText("KASBON", WIDTH_PX - PADDING_X, y, bodyRightPaint)
                y += 30f
            } else {
                canvas.drawText("Tunai", PADDING_X, y, mutedPaint)
                canvas.drawText(
                    FormatUtils.formatRupiah(tx.paidAmount),
                    WIDTH_PX - PADDING_X,
                    y,
                    bodyRightPaint
                )
                y += 30f
                canvas.drawText("Kembalian", PADDING_X, y, mutedPaint)
                canvas.drawText(
                    FormatUtils.formatRupiah(tx.changeAmount),
                    WIDTH_PX - PADDING_X,
                    y,
                    bodyRightPaint
                )
                y += 30f
            }

            y += 12f
            canvas.drawLine(PADDING_X, y, WIDTH_PX - PADDING_X, y, dashedLinePaint)
            y += 36f

            val statusLabel = if (tx.paymentMethod == PaymentMethod.KASBON) {
                "STATUS: BELUM LUNAS (KASBON)"
            } else {
                "STATUS: LUNAS"
            }
            canvas.drawText(statusLabel, centerX, y, badgePaint)
            y += 36f

            footerLines.forEach { line ->
                canvas.drawText(line, centerX, y, subtitlePaint)
                y += 28f
            }

            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            // Bersihkan file struk cache lama agar tidak menumpuk di HP memori kecil
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(10)?.forEach { it.delete() }

            val outFile = File(dir, "struk_${tx.receiptNumber}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                fos.flush()
            }
            return outFile
        } finally {
            bitmap.recycle()
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                }
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
        }
        return lines
    }
}
