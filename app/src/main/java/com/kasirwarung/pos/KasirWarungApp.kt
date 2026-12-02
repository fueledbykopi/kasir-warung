package com.kasirwarung.pos

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.kasirwarung.pos.data.db.KasirDatabase
import com.kasirwarung.pos.data.repository.PosRepository
import com.kasirwarung.pos.service.DataTransferManager
import com.kasirwarung.pos.service.ThermalPrinterManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Container DI ringan tanpa overhead refleksi/code-gen berat agar startup cepat
 * dan konsumsi RAM minimal pada perangkat Android 2GB–3GB.
 */
class AppContainer(context: Context) {
    val prefs: SharedPreferences =
        context.getSharedPreferences("kasir_warung_prefs", Context.MODE_PRIVATE)
    val database: KasirDatabase = KasirDatabase.getInstance(context)
    val repository: PosRepository = PosRepository(database)
    val thermalPrinterManager: ThermalPrinterManager = ThermalPrinterManager(context, prefs)
    val dataTransferManager: DataTransferManager = DataTransferManager(context, database)
}

class KasirWarungApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.seedDemoProductsIfNeeded(container.prefs)
        }
    }
}
