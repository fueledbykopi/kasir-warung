package com.kasirwarung.pos.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun formatRupiah_formatsIndonesianCurrencyWithoutDecimals() {
        assertEquals("Rp 0", FormatUtils.formatRupiah(0L))
        assertEquals("Rp 3.500", FormatUtils.formatRupiah(3500L))
        assertEquals("Rp 10.000", FormatUtils.formatRupiah(10000L))
        assertEquals("Rp 1.250.000", FormatUtils.formatRupiah(1250000L))
        assertEquals("-Rp 5.000", FormatUtils.formatRupiah(-5000L))
    }

    @Test
    fun normalizeWhatsAppPhone_handlesIndonesianFormats() {
        assertEquals("6281234567890", FormatUtils.normalizeWhatsAppPhone("0812-3456-7890"))
        assertEquals("6281234567890", FormatUtils.normalizeWhatsAppPhone("+62 812 3456 7890"))
        assertEquals("6281234567890", FormatUtils.normalizeWhatsAppPhone("81234567890"))
        assertEquals("", FormatUtils.normalizeWhatsAppPhone("   "))
    }

    @Test
    fun buildKasbonReminderMessage_matchesRequiredIndonesianTemplate() {
        val message = FormatUtils.buildKasbonReminderMessage(
            customerName = "Ibu Sari",
            remainingDebt = 25000L,
            storeName = "Warung Berkah"
        )
        assertEquals(
            "Halo Kak Ibu Sari, sekadar mengingatkan ada catatan belanja di Warung Berkah sebesar Rp 25.000. Terima kasih ya Kak!",
            message
        )
    }

    @Test
    fun buildKasbonWhatsAppUrl_containsNormalizedNumberAndEncodedMessage() {
        val url = FormatUtils.buildKasbonWhatsAppUrl(
            customerName = "Budi",
            customerPhone = "0812-0000-1111",
            remainingDebt = 15000L,
            storeName = "Warung Berkah"
        )
        assertTrue(url.startsWith("https://wa.me/6281200001111?text="))
        assertTrue(url.contains("Halo%20Kak%20Budi"))
        assertTrue(url.contains("Rp%2015.000"))
    }
}
