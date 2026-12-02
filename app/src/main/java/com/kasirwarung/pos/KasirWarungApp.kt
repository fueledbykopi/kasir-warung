package com.kasirwarung.pos

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.kasirwarung.pos.data.db.KasirDatabase
import com.kasirwarung.pos.data.repository.PosRepository
import com.kasirwarung.pos.service.DataTransferManager
import com.kasirwarung.pos.service.StoreSettingsManager
import com.kasirwarung.pos.service.ThermalPrinterManager

/**
 * Container DI ringan tanpa overhead refleksi/code-gen berat agar startup cepat
 * dan konsumsi RAM minimal pada perangkat Android 2GB–3GB.
 */
class AppContainer(context: Context) {
    val prefs: SharedPreferences =
        context.getSharedPreferences("kasir_warung_prefs", Context.MODE_PRIVATE)
    val storeSettingsManager: StoreSettingsManager = StoreSettingsManager(prefs)
    val database: KasirDatabase = KasirDatabase.getInstance(context)
    val repository: PosRepository = PosRepository(database)
    val thermalPrinterManager: ThermalPrinterManager = ThermalPrinterManager(context, prefs)
    val dataTransferManager: DataTransferManager = DataTransferManager(context, database)
}

class KasirWarungApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
