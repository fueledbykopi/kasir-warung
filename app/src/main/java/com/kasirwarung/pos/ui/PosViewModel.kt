package com.kasirwarung.pos.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kasirwarung.pos.AppConfig
import com.kasirwarung.pos.AppContainer
import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.data.db.entity.TopSellingProduct
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import com.kasirwarung.pos.data.repository.CartItem
import com.kasirwarung.pos.service.AppThemeStyle
import com.kasirwarung.pos.service.AppUpdateInfo
import com.kasirwarung.pos.service.BluetoothPrinterDevice
import com.kasirwarung.pos.service.PrinterConfig
import com.kasirwarung.pos.service.ProductLayoutMode
import com.kasirwarung.pos.service.StoreProfile
import com.kasirwarung.pos.service.UpdateCheckResult
import com.kasirwarung.pos.service.UpdateChecker
import com.kasirwarung.pos.util.FormatUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StockShortagePrompt(
    val product: ProductEntity,
    val currentCartQty: Int,
    val addOneToCartAfterRestock: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class PosViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repository = container.repository
    private val printerManager = container.thermalPrinterManager
    private val dataTransferManager = container.dataTransferManager
    private val storeSettings = container.storeSettingsManager

    // Reaktif terhadap pergantian hari agar laporan "Hari Ini" tetap akurat melewati tengah malam
    private val _todayBounds = MutableStateFlow(FormatUtils.todayRange())

    val products: StateFlow<List<ProductEntity>> = repository.observeProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kasbonList: StateFlow<List<KasbonEntity>> = repository.observeAllKasbon()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayTransactions: StateFlow<List<TransactionWithItems>> = _todayBounds
        .flatMapLatest { (start, end) ->
            repository.observeTodayTransactionsWithItems(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<TransactionWithItems>> =
        repository.observeAllTransactionsWithItems()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSellingToday: StateFlow<List<TopSellingProduct>> = _todayBounds
        .flatMapLatest { (start, end) ->
            repository.observeTopSellingInRange(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSellingAllTime: StateFlow<List<TopSellingProduct>> =
        repository.observeTopSellingAllTime()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Store Identity, Theme, Layout & Quick Tour State ---
    private val _storeProfile = MutableStateFlow(storeSettings.getStoreProfile())
    val storeProfile: StateFlow<StoreProfile> = _storeProfile.asStateFlow()

    private val _themeStyle = MutableStateFlow(storeSettings.getThemeStyle())
    val themeStyle: StateFlow<AppThemeStyle> = _themeStyle.asStateFlow()

    private val _productLayoutMode = MutableStateFlow(storeSettings.getProductLayoutMode())
    val productLayoutMode: StateFlow<ProductLayoutMode> = _productLayoutMode.asStateFlow()

    private val _showQuickTour = MutableStateFlow(!storeSettings.isQuickTourCompleted())
    val showQuickTour: StateFlow<Boolean> = _showQuickTour.asStateFlow()

    // --- Cart & Stock Shortage State ---
    private val _cartQuantities = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<Long, Int>> = _cartQuantities.asStateFlow()

    private val _stockShortagePrompt = MutableStateFlow<StockShortagePrompt?>(null)
    val stockShortagePrompt: StateFlow<StockShortagePrompt?> = _stockShortagePrompt.asStateFlow()

    val cartItems: StateFlow<List<CartItem>> = combine(products, _cartQuantities) { list, qtyMap ->
        val productById = list.associateBy { it.id }
        qtyMap.entries.mapNotNull { (productId, qty) ->
            val product = productById[productId]
            if (product != null && qty > 0) CartItem(product, qty) else null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Post-Checkout & Dialog States ---
    private val _lastCompletedTransaction = MutableStateFlow<TransactionWithItems?>(null)
    val lastCompletedTransaction: StateFlow<TransactionWithItems?> = _lastCompletedTransaction.asStateFlow()

    // --- Printer & Settings State ---
    private val _savedPrinter = MutableStateFlow(printerManager.getSavedPrinter())
    val savedPrinter: StateFlow<BluetoothPrinterDevice?> = _savedPrinter.asStateFlow()

    private val _printerConfig = MutableStateFlow(printerManager.getPrinterConfig())
    val printerConfig: StateFlow<PrinterConfig> = _printerConfig.asStateFlow()

    private val _isPrinting = MutableStateFlow(false)
    val isPrinting: StateFlow<Boolean> = _isPrinting.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // --- Update Checker State ---
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    // --- One-shot Snackbar Messages ---
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        if (AppConfig.UPDATE_JSON_URL.isNotBlank()) {
            checkForUpdate(silent = true)
        }
    }

    fun refreshTodayDate() {
        val fresh = FormatUtils.todayRange()
        if (_todayBounds.value != fresh) {
            _todayBounds.value = fresh
        }
    }

    // --- Quick Tour, Store Profile, Theme & Layout ---

    fun finishQuickTour() {
        storeSettings.setQuickTourCompleted(true)
        _showQuickTour.value = false
    }

    fun replayQuickTour() {
        _showQuickTour.value = true
    }

    fun updateStoreProfile(profile: StoreProfile) {
        storeSettings.saveStoreProfile(profile)
        _storeProfile.value = storeSettings.getStoreProfile()
        notify("Identitas toko diperbarui")
    }

    fun resetStoreProfile() {
        _storeProfile.value = storeSettings.resetStoreProfile()
        notify("Identitas toko dikembalikan ke bawaan")
    }

    fun setThemeStyle(style: AppThemeStyle) {
        storeSettings.saveThemeStyle(style)
        _themeStyle.value = style
    }

    fun setProductLayoutMode(mode: ProductLayoutMode) {
        storeSettings.saveProductLayoutMode(mode)
        _productLayoutMode.value = mode
    }

    // --- POS Cart & Stock Guard Actions ---

    fun addToCart(product: ProductEntity) {
        val currentQty = _cartQuantities.value[product.id] ?: 0
        if (product.stock <= 0 || currentQty + 1 > product.stock) {
            _stockShortagePrompt.value = StockShortagePrompt(
                product = product,
                currentCartQty = currentQty,
                addOneToCartAfterRestock = true
            )
            return
        }
        _cartQuantities.update { current ->
            current + (product.id to (currentQty + 1))
        }
    }

    fun dismissStockShortagePrompt() {
        _stockShortagePrompt.value = null
    }

    fun confirmAddStock(productId: Long, addedQuantity: Int, addOneToCart: Boolean) {
        if (addedQuantity <= 0) return
        viewModelScope.launch {
            try {
                repository.addProductStock(productId, addedQuantity)
                if (addOneToCart) {
                    _cartQuantities.update { current ->
                        val currentQty = current[productId] ?: 0
                        current + (productId to (currentQty + 1))
                    }
                }
                _stockShortagePrompt.value = null
                notify("Stok berhasil ditambah +$addedQuantity")
            } catch (e: Exception) {
                notify("Gagal menambah stok: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    fun decrementCartItem(productId: Long) {
        _cartQuantities.update { current ->
            val currentQty = current[productId] ?: 0
            if (currentQty <= 1) {
                current - productId
            } else {
                current + (productId to (currentQty - 1))
            }
        }
    }

    fun removeFromCart(productId: Long) {
        _cartQuantities.update { it - productId }
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
    }

    fun handlePosBarcodeScan(barcode: String) {
        viewModelScope.launch {
            val found = repository.findProductByBarcode(barcode)
            if (found != null) {
                val currentQty = _cartQuantities.value[found.id] ?: 0
                if (found.stock <= 0 || currentQty + 1 > found.stock) {
                    _stockShortagePrompt.value = StockShortagePrompt(
                        product = found,
                        currentCartQty = currentQty,
                        addOneToCartAfterRestock = true
                    )
                } else {
                    addToCart(found)
                    notify("Ditambahkan: ${found.name}")
                }
            } else {
                notify("Barcode $barcode belum terdaftar di Produk")
            }
        }
    }

    fun completeCheckout(
        paymentMethod: String,
        paidAmount: Long,
        customerName: String,
        customerPhone: String,
        kasbonNote: String,
        onCompleted: () -> Unit = {}
    ) {
        val currentItems = cartItems.value
        if (currentItems.isEmpty()) {
            notify("Keranjang belanja masih kosong")
            return
        }

        // Validasi ulang stok tepat sebelum transaksi diselesaikan
        val shortageItem = currentItems.firstOrNull { it.quantity > it.product.stock }
        if (shortageItem != null) {
            _stockShortagePrompt.value = StockShortagePrompt(
                product = shortageItem.product,
                currentCartQty = shortageItem.quantity,
                addOneToCartAfterRestock = false
            )
            return
        }

        refreshTodayDate()
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.completeCheckout(
                    cartItems = currentItems,
                    paymentMethod = paymentMethod,
                    paidAmount = paidAmount,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    kasbonNote = kasbonNote
                )
                clearCart()
                _lastCompletedTransaction.value = result
                onCompleted()
            } catch (e: Exception) {
                notify("Gagal memproses transaksi: ${e.localizedMessage ?: "Error"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissCompletedTransaction() {
        _lastCompletedTransaction.value = null
    }

    fun openReceiptPreview(tx: TransactionWithItems) {
        _lastCompletedTransaction.value = tx
    }

    // --- Product CRUD ---

    fun saveProduct(product: ProductEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.saveProduct(product)
                notify(if (product.id == 0L) "Produk ditambahkan" else "Produk diperbarui")
                onSuccess()
            } catch (e: Exception) {
                notify("Gagal menyimpan produk: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            try {
                removeFromCart(product.id)
                repository.deleteProduct(product)
                notify("${product.name} dihapus")
            } catch (e: Exception) {
                notify("Gagal menghapus produk")
            }
        }
    }

    fun loadDemoProducts() {
        viewModelScope.launch {
            try {
                repository.seedDemoProducts()
                notify("8 contoh produk warung berhasil ditambahkan")
            } catch (e: Exception) {
                notify("Gagal memuat contoh produk")
            }
        }
    }

    // --- Kasbon Actions ---

    fun addManualKasbon(
        customerName: String,
        customerPhone: String,
        amount: Long,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.addManualKasbon(customerName, customerPhone, amount, note)
                notify("Catatan kasbon disimpan")
                onSuccess()
            } catch (e: Exception) {
                notify("Gagal menyimpan kasbon")
            }
        }
    }

    fun recordKasbonInstallment(kasbonId: Long, amount: Long, note: String) {
        viewModelScope.launch {
            try {
                repository.recordKasbonPayment(kasbonId, amount, note)
                notify("Cicilan ${FormatUtils.formatRupiah(amount)} tercatat")
            } catch (e: Exception) {
                notify("Gagal mencatat cicilan")
            }
        }
    }

    fun settleKasbon(kasbonId: Long) {
        viewModelScope.launch {
            try {
                repository.settleKasbon(kasbonId)
                notify("Kasbon ditandai lunas")
            } catch (e: Exception) {
                notify("Gagal melunasi kasbon")
            }
        }
    }

    fun deleteKasbon(kasbon: KasbonEntity) {
        viewModelScope.launch {
            try {
                repository.deleteKasbon(kasbon)
                notify("Catatan kasbon dihapus")
            } catch (e: Exception) {
                notify("Gagal menghapus kasbon")
            }
        }
    }

    // --- Thermal Printer Actions ---

    fun getPairedBluetoothDevices(): Result<List<BluetoothPrinterDevice>> =
        printerManager.getPairedDevices()

    fun selectPrinter(device: BluetoothPrinterDevice) {
        printerManager.savePrinter(device)
        _savedPrinter.value = device
        notify("Printer dipilih: ${device.name}")
    }

    fun clearPrinter() {
        printerManager.clearSavedPrinter()
        _savedPrinter.value = null
        notify("Printer dihapus")
    }

    fun updatePrinterConfig(config: PrinterConfig) {
        printerManager.savePrinterConfig(config)
        _printerConfig.value = config
    }

    fun printTransaction(tx: TransactionWithItems) {
        viewModelScope.launch {
            _isPrinting.value = true
            val result = printerManager.printReceipt(tx, _storeProfile.value)
            _isPrinting.value = false
            result.onSuccess {
                notify("Struk berhasil dicetak")
            }.onFailure { err ->
                notify(err.message ?: "Gagal mencetak struk")
            }
        }
    }

    fun printTestPage() {
        viewModelScope.launch {
            _isPrinting.value = true
            val result = printerManager.printTestPage(_storeProfile.value)
            _isPrinting.value = false
            result.onSuccess {
                notify("Tes cetak berhasil dikirim ke printer")
            }.onFailure { err ->
                notify(err.message ?: "Tes cetak gagal")
            }
        }
    }

    // --- Export Excel (.xlsx), CSV & JSON Backup / Restore ---

    fun exportExcelXlsx(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = dataTransferManager.exportExcelXlsx(uri, _storeProfile.value)
            _isBusy.value = false
            result.onSuccess { summary ->
                notify(
                    "File Excel (.xlsx) tersimpan (${summary.transactionCount} transaksi, " +
                        "${summary.productCount} produk, ${summary.kasbonCount} kasbon)"
                )
            }.onFailure { err ->
                notify("Export Excel gagal: ${err.message ?: "Error"}")
            }
        }
    }

    fun exportTransactionsCsv(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = dataTransferManager.exportTransactionsCsv(uri)
            _isBusy.value = false
            result.onSuccess { count ->
                notify("Berhasil export $count transaksi ke CSV")
            }.onFailure { err ->
                notify("Export CSV gagal: ${err.message ?: "Error"}")
            }
        }
    }

    fun backupDataJson(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = dataTransferManager.exportBackupJson(uri, _storeProfile.value)
            _isBusy.value = false
            result.onSuccess { summary ->
                notify(
                    "Backup selesai (${summary.productCount} produk, " +
                        "${summary.transactionCount} transaksi, ${summary.kasbonCount} kasbon)"
                )
            }.onFailure { err ->
                notify("Backup gagal: ${err.message ?: "Error"}")
            }
        }
    }

    fun restoreDataJson(uri: Uri, onRestored: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = dataTransferManager.importBackupJson(uri)
            _isBusy.value = false
            result.onSuccess { summary ->
                clearCart()
                summary.restoredStoreProfile?.let { restoredProfile ->
                    storeSettings.saveStoreProfile(restoredProfile)
                    _storeProfile.value = storeSettings.getStoreProfile()
                }
                notify(
                    "Restore berhasil (${summary.productCount} produk, " +
                        "${summary.transactionCount} transaksi, ${summary.kasbonCount} kasbon)"
                )
                onRestored()
            }.onFailure { err ->
                notify("Restore gagal: ${err.message ?: "File tidak valid"}")
            }
        }
    }

    // --- Self-Hosted Update Checker ---

    fun checkForUpdate(silent: Boolean) {
        viewModelScope.launch {
            if (!silent) _isCheckingUpdate.value = true
            val result = UpdateChecker.checkForUpdate()
            if (!silent) _isCheckingUpdate.value = false

            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _availableUpdate.value = result.info
                }
                UpdateCheckResult.UpToDate -> {
                    if (!silent) notify("Aplikasi sudah menggunakan versi terbaru")
                }
                UpdateCheckResult.NotConfigured -> {
                    if (!silent) {
                        notify("URL update belum diatur di AppConfig.kt (mode 100% offline)")
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (!silent) notify(result.message)
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    fun notify(message: String) {
        _messages.tryEmit(message)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PosViewModel(container) as T
        }
    }
}
