package com.kasirwarung.pos.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun parseUpdateJson_returnsValidUpdateInfo() {
        val json = """
            {
              "versionCode": 2,
              "versionName": "1.1.0",
              "apkUrl": "https://example.com/kasir-warung-1.1.0.apk",
              "changelog": "- Cetak struk lebih cepat\n- Perbaikan stok"
            }
        """.trimIndent()

        val parsed = UpdateChecker.parseUpdateJson(json)
        assertNotNull(parsed)
        assertEquals(2, parsed!!.versionCode)
        assertEquals("1.1.0", parsed.versionName)
        assertEquals("https://example.com/kasir-warung-1.1.0.apk", parsed.apkUrl)
        assertEquals("- Cetak struk lebih cepat\n- Perbaikan stok", parsed.changelog)
    }

    @Test
    fun parseUpdateJson_rejectsInvalidUrlOrMissingFields() {
        assertNull(UpdateChecker.parseUpdateJson("""{"versionCode": 2, "versionName": "1.1.0", "apkUrl": "ftp://bad"}"""))
        assertNull(UpdateChecker.parseUpdateJson("""{"versionCode": 0, "versionName": "", "apkUrl": "https://ok.com/a.apk"}"""))
        assertNull(UpdateChecker.parseUpdateJson("not-json"))
    }
}
