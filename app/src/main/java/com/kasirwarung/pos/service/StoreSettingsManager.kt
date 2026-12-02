package com.kasirwarung.pos.service

import android.content.SharedPreferences
import com.kasirwarung.pos.AppConfig

data class StoreProfile(
    val name: String = AppConfig.STORE_NAME,
    val address: String = AppConfig.STORE_ADDRESS,
    val phone: String = AppConfig.STORE_PHONE,
    val receiptFooter: String = AppConfig.RECEIPT_FOOTER
)

enum class AppThemeStyle(val displayName: String, val subtitle: String) {
    IOS_LIGHT("iOS Light", "Putih bersih bergaya iOS terbaru"),
    FROSTED_BLUR("Frosted Blur", "Permukaan kaca buram lembut & modern"),
    LIQUID_GLASS("Liquid Glass", "Efek kaca cair berkilau ala iOS terbaru"),
    IOS_DARK("iOS Dark", "Mode gelap nyaman di ruangan redup")
}

enum class ProductLayoutMode(val label: String) {
    LIST("Daftar"),
    GRID("Grid"),
    COMPACT("Ringkas")
}

class StoreSettingsManager(
    private val prefs: SharedPreferences
) {
    fun getStoreProfile(): StoreProfile {
        return StoreProfile(
            name = prefs.getString(KEY_STORE_NAME, null)?.takeIf { it.isNotBlank() }
                ?: AppConfig.STORE_NAME,
            address = prefs.getString(KEY_STORE_ADDRESS, null) ?: AppConfig.STORE_ADDRESS,
            phone = prefs.getString(KEY_STORE_PHONE, null) ?: AppConfig.STORE_PHONE,
            receiptFooter = prefs.getString(KEY_RECEIPT_FOOTER, null) ?: AppConfig.RECEIPT_FOOTER
        )
    }

    fun saveStoreProfile(profile: StoreProfile) {
        prefs.edit()
            .putString(KEY_STORE_NAME, profile.name.trim().ifEmpty { AppConfig.STORE_NAME })
            .putString(KEY_STORE_ADDRESS, profile.address.trim())
            .putString(KEY_STORE_PHONE, profile.phone.trim())
            .putString(KEY_RECEIPT_FOOTER, profile.receiptFooter.trim().ifEmpty { AppConfig.RECEIPT_FOOTER })
            .apply()
    }

    fun resetStoreProfile(): StoreProfile {
        prefs.edit()
            .remove(KEY_STORE_NAME)
            .remove(KEY_STORE_ADDRESS)
            .remove(KEY_STORE_PHONE)
            .remove(KEY_RECEIPT_FOOTER)
            .apply()
        return getStoreProfile()
    }

    fun getThemeStyle(): AppThemeStyle {
        val raw = prefs.getString(KEY_THEME_STYLE, AppThemeStyle.IOS_LIGHT.name)
        return AppThemeStyle.entries.firstOrNull { it.name == raw } ?: AppThemeStyle.IOS_LIGHT
    }

    fun saveThemeStyle(style: AppThemeStyle) {
        prefs.edit().putString(KEY_THEME_STYLE, style.name).apply()
    }

    fun isQuickTourCompleted(): Boolean = prefs.getBoolean(KEY_QUICK_TOUR_DONE, false)

    fun setQuickTourCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_QUICK_TOUR_DONE, completed).apply()
    }

    fun getProductLayoutMode(): ProductLayoutMode {
        val raw = prefs.getString(KEY_PRODUCT_LAYOUT, ProductLayoutMode.LIST.name)
        return ProductLayoutMode.entries.firstOrNull { it.name == raw } ?: ProductLayoutMode.LIST
    }

    fun saveProductLayoutMode(mode: ProductLayoutMode) {
        prefs.edit().putString(KEY_PRODUCT_LAYOUT, mode.name).apply()
    }

    companion object {
        private const val KEY_STORE_NAME = "store_name_override"
        private const val KEY_STORE_ADDRESS = "store_address_override"
        private const val KEY_STORE_PHONE = "store_phone_override"
        private const val KEY_RECEIPT_FOOTER = "receipt_footer_override"
        private const val KEY_THEME_STYLE = "app_theme_style"
        private const val KEY_QUICK_TOUR_DONE = "quick_tour_completed_v1"
        private const val KEY_PRODUCT_LAYOUT = "product_layout_mode"
    }
}
