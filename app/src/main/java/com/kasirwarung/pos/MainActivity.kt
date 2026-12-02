package com.kasirwarung.pos

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import com.kasirwarung.pos.service.ReceiptImageGenerator
import com.kasirwarung.pos.ui.PosViewModel
import com.kasirwarung.pos.ui.screens.CheckoutSuccessDialog
import com.kasirwarung.pos.ui.screens.KasbonScreen
import com.kasirwarung.pos.ui.screens.KasirScreen
import com.kasirwarung.pos.ui.screens.LaporanScreen
import com.kasirwarung.pos.ui.screens.ProdukScreen
import com.kasirwarung.pos.ui.screens.SettingsScreen
import com.kasirwarung.pos.ui.theme.KasirWarungTheme
import com.kasirwarung.pos.util.PermissionUtils
import kotlinx.coroutines.launch

enum class MainTab(val label: String, val icon: ImageVector) {
    KASIR("Kasir", Icons.Rounded.PointOfSale),
    PRODUK("Produk", Icons.Rounded.Inventory2),
    KASBON("Kasbon", Icons.Rounded.MenuBook),
    LAPORAN("Laporan", Icons.Rounded.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (application as KasirWarungApp).container
        setContent {
            KasirWarungTheme {
                val posViewModel: PosViewModel = viewModel(
                    factory = PosViewModel.Factory(appContainer)
                )
                KasirWarungRoot(viewModel = posViewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KasirWarungRoot(viewModel: PosViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(MainTab.KASIR) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var pendingPrintTx by remember { mutableStateOf<TransactionWithItems?>(null) }

    val products by viewModel.products.collectAsStateWithLifecycle()
    val kasbonList by viewModel.kasbonList.collectAsStateWithLifecycle()
    val todayTransactions by viewModel.todayTransactions.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val topSellingToday by viewModel.topSellingToday.collectAsStateWithLifecycle()
    val topSellingAllTime by viewModel.topSellingAllTime.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val completedTx by viewModel.lastCompletedTransaction.collectAsStateWithLifecycle()
    val savedPrinter by viewModel.savedPrinter.collectAsStateWithLifecycle()
    val isPrinting by viewModel.isPrinting.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()

    val activeKasbonCount = remember(kasbonList) { kasbonList.count { !it.isSettled } }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val printPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val tx = pendingPrintTx
        pendingPrintTx = null
        if (grants.values.all { it } && tx != null) {
            viewModel.printTransaction(tx)
        } else {
            viewModel.notify("Izin Bluetooth diperlukan untuk mencetak struk")
        }
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    if (showSettings) {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    }
                },
                title = {
                    if (showSettings) {
                        Text(
                            text = "Pengaturan",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Column {
                            Text(
                                text = AppConfig.STORE_NAME,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeTab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (!showSettings) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Pengaturan"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!showSettings) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = {
                                if (tab == MainTab.KASBON && activeKasbonCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge { Text(activeKasbonCount.toString()) }
                                        }
                                    ) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showSettings) {
                SettingsScreen(
                    savedPrinter = savedPrinter,
                    isPrinting = isPrinting,
                    isBusy = isBusy,
                    isCheckingUpdate = isCheckingUpdate,
                    onGetPairedDevices = { viewModel.getPairedBluetoothDevices() },
                    onSelectPrinter = { viewModel.selectPrinter(it) },
                    onClearPrinter = { viewModel.clearPrinter() },
                    onTestPrint = { viewModel.printTestPage() },
                    onBackupJson = { viewModel.backupDataJson(it) },
                    onRestoreJson = { viewModel.restoreDataJson(it) },
                    onCheckUpdate = { viewModel.checkForUpdate(silent = false) },
                    onShowMessage = { viewModel.notify(it) }
                )
            } else {
                when (activeTab) {
                    MainTab.KASIR -> KasirScreen(
                        products = products,
                        cartQuantities = cartQuantities,
                        cartItems = cartItems,
                        isBusy = isBusy,
                        onAddToCart = { viewModel.addToCart(it) },
                        onDecrementCart = { viewModel.decrementCartItem(it) },
                        onRemoveFromCart = { viewModel.removeFromCart(it) },
                        onClearCart = { viewModel.clearCart() },
                        onBarcodeScanned = { viewModel.handlePosBarcodeScan(it) },
                        onCheckout = { method, paid, name, phone, note, onDone ->
                            viewModel.completeCheckout(method, paid, name, phone, note, onDone)
                        }
                    )

                    MainTab.PRODUK -> ProdukScreen(
                        products = products,
                        onSaveProduct = { entity, onDone -> viewModel.saveProduct(entity, onDone) },
                        onDeleteProduct = { viewModel.deleteProduct(it) }
                    )

                    MainTab.KASBON -> KasbonScreen(
                        kasbonList = kasbonList,
                        onAddManualKasbon = { name, phone, amount, note, onDone ->
                            viewModel.addManualKasbon(name, phone, amount, note, onDone)
                        },
                        onRecordInstallment = { id, amount, note ->
                            viewModel.recordKasbonInstallment(id, amount, note)
                        },
                        onSettleKasbon = { viewModel.settleKasbon(it) },
                        onDeleteKasbon = { viewModel.deleteKasbon(it) },
                        onShowMessage = { viewModel.notify(it) }
                    )

                    MainTab.LAPORAN -> LaporanScreen(
                        todayTransactions = todayTransactions,
                        allTransactions = allTransactions,
                        topSellingToday = topSellingToday,
                        topSellingAllTime = topSellingAllTime,
                        isBusy = isBusy,
                        onExportCsv = { viewModel.exportTransactionsCsv(it) },
                        onOpenTransactionReceipt = { viewModel.openReceiptPreview(it) }
                    )
                }
            }
        }
    }

    // Post-Checkout Success & Receipt Actions Dialog
    completedTx?.let { txData ->
        CheckoutSuccessDialog(
            data = txData,
            isPrinting = isPrinting,
            onPrintReceipt = {
                if (PermissionUtils.hasBluetoothPermissions(context)) {
                    viewModel.printTransaction(txData)
                } else {
                    pendingPrintTx = txData
                    printPermissionLauncher.launch(PermissionUtils.requiredBluetoothPermissions())
                }
            },
            onShareReceiptImage = {
                scope.launch {
                    ReceiptImageGenerator.generateAndShare(context, txData)
                        .onFailure {
                            viewModel.notify("Gagal membagikan struk: ${it.localizedMessage ?: "Error"}")
                        }
                }
            },
            onDismiss = { viewModel.dismissCompletedTransaction() }
        )
    }

    // Optional Self-Hosted In-App Update Dialog
    availableUpdate?.let { update ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissUpdateDialog() },
            title = { Text("Update Tersedia (v${update.versionName})") },
            text = {
                Column {
                    Text(
                        text = "Versi baru aplikasi siap dipasang tanpa perlu menghapus aplikasi lama (data warung tetap aman):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "\n${update.changelog}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissUpdateDialog()
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.apkUrl))
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            viewModel.notify("Gagal membuka tautan download APK")
                        }
                    }
                ) {
                    Text("Download Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                    Text("Nanti Saja")
                }
            }
        )
    }
}
