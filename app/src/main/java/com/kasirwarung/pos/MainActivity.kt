package com.kasirwarung.pos

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import com.kasirwarung.pos.service.AppThemeStyle
import com.kasirwarung.pos.service.ReceiptImageGenerator
import com.kasirwarung.pos.ui.PosViewModel
import com.kasirwarung.pos.ui.components.QuickTourDialog
import com.kasirwarung.pos.ui.screens.CheckoutSuccessDialog
import com.kasirwarung.pos.ui.screens.KasbonScreen
import com.kasirwarung.pos.ui.screens.KasirScreen
import com.kasirwarung.pos.ui.screens.LaporanScreen
import com.kasirwarung.pos.ui.screens.ProductEditorBottomSheet
import com.kasirwarung.pos.ui.screens.ProdukScreen
import com.kasirwarung.pos.ui.screens.SettingsScreen
import com.kasirwarung.pos.ui.screens.StockShortageDialog
import com.kasirwarung.pos.ui.screens.UserManualScreen
import com.kasirwarung.pos.ui.theme.AmbientThemeBackground
import com.kasirwarung.pos.ui.theme.KasirWarungTheme
import com.kasirwarung.pos.ui.theme.LocalAppThemeStyle
import com.kasirwarung.pos.util.PermissionUtils
import kotlinx.coroutines.launch

enum class MainTab(val label: String, val icon: ImageVector) {
    KASIR("Kasir", Icons.Rounded.PointOfSale),
    PRODUK("Produk", Icons.Rounded.Inventory2),
    KASBON("Kasbon", Icons.Rounded.MenuBook),
    LAPORAN("Laporan", Icons.Rounded.BarChart)
}

private enum class OverlayPage {
    NONE,
    SETTINGS,
    USER_MANUAL
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (application as KasirWarungApp).container
        setContent {
            val posViewModel: PosViewModel = viewModel(
                factory = PosViewModel.Factory(appContainer)
            )
            val themeStyle by posViewModel.themeStyle.collectAsStateWithLifecycle()
            KasirWarungTheme(themeStyle = themeStyle) {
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
    var overlayPage by rememberSaveable { mutableStateOf(OverlayPage.NONE) }
    var showAddFirstProductSheet by remember { mutableStateOf(false) }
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
    val printerConfig by viewModel.printerConfig.collectAsStateWithLifecycle()
    val storeProfile by viewModel.storeProfile.collectAsStateWithLifecycle()
    val themeStyle by viewModel.themeStyle.collectAsStateWithLifecycle()
    val productLayoutMode by viewModel.productLayoutMode.collectAsStateWithLifecycle()
    val showQuickTour by viewModel.showQuickTour.collectAsStateWithLifecycle()
    val stockShortagePrompt by viewModel.stockShortagePrompt.collectAsStateWithLifecycle()
    val isPrinting by viewModel.isPrinting.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()

    val activeKasbonCount = remember(kasbonList) { kasbonList.count { !it.isSettled } }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Segarkan batas tanggal "Hari Ini" setiap kali aplikasi dibuka kembali (reliable jangka panjang)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTodayDate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val onboardingRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreDataJson(uri) {
                viewModel.finishQuickTour()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == MainTab.LAPORAN) {
            viewModel.refreshTodayDate()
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

    BackHandler(enabled = overlayPage != OverlayPage.NONE) {
        overlayPage = if (overlayPage == OverlayPage.USER_MANUAL) OverlayPage.NONE else OverlayPage.NONE
    }

    AmbientThemeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    navigationIcon = {
                        if (overlayPage != OverlayPage.NONE) {
                            IconButton(onClick = { overlayPage = OverlayPage.NONE }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali"
                                )
                            }
                        }
                    },
                    title = {
                        when (overlayPage) {
                            OverlayPage.SETTINGS -> Text(
                                text = "Pengaturan",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            OverlayPage.USER_MANUAL -> Text(
                                text = "Panduan Penggunaan",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            OverlayPage.NONE -> Column {
                                Text(
                                    text = storeProfile.name,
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
                        if (overlayPage == OverlayPage.NONE) {
                            IconButton(onClick = { overlayPage = OverlayPage.USER_MANUAL }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = "Panduan Penggunaan"
                                )
                            }
                            IconButton(onClick = { overlayPage = OverlayPage.SETTINGS }) {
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
                if (overlayPage == OverlayPage.NONE) {
                    AdaptiveIosBottomBar(
                        activeTab = activeTab,
                        activeKasbonCount = activeKasbonCount,
                        onSelectTab = { activeTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (overlayPage) {
                    OverlayPage.SETTINGS -> SettingsScreen(
                        storeProfile = storeProfile,
                        themeStyle = themeStyle,
                        savedPrinter = savedPrinter,
                        printerConfig = printerConfig,
                        isPrinting = isPrinting,
                        isBusy = isBusy,
                        isCheckingUpdate = isCheckingUpdate,
                        onUpdateStoreProfile = { viewModel.updateStoreProfile(it) },
                        onResetStoreProfile = { viewModel.resetStoreProfile() },
                        onSelectThemeStyle = { viewModel.setThemeStyle(it) },
                        onGetPairedDevices = { viewModel.getPairedBluetoothDevices() },
                        onSelectPrinter = { viewModel.selectPrinter(it) },
                        onClearPrinter = { viewModel.clearPrinter() },
                        onUpdatePrinterConfig = { viewModel.updatePrinterConfig(it) },
                        onTestPrint = { viewModel.printTestPage() },
                        onBackupJson = { viewModel.backupDataJson(it) },
                        onRestoreJson = { viewModel.restoreDataJson(it) },
                        onCheckUpdate = { viewModel.checkForUpdate(silent = false) },
                        onOpenUserManual = { overlayPage = OverlayPage.USER_MANUAL },
                        onReplayQuickTour = {
                            overlayPage = OverlayPage.NONE
                            viewModel.replayQuickTour()
                        },
                        onShowMessage = { viewModel.notify(it) }
                    )

                    OverlayPage.USER_MANUAL -> UserManualScreen(
                        onReplayQuickTour = {
                            overlayPage = OverlayPage.NONE
                            viewModel.replayQuickTour()
                        }
                    )

                    OverlayPage.NONE -> when (activeTab) {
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
                            onAddFirstProduct = { showAddFirstProductSheet = true },
                            onRequestRestoreBackup = {
                                onboardingRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onLoadDemoProducts = { viewModel.loadDemoProducts() },
                            onCheckout = { method, paid, name, phone, note, onDone ->
                                viewModel.completeCheckout(method, paid, name, phone, note, onDone)
                            }
                        )

                        MainTab.PRODUK -> ProdukScreen(
                            products = products,
                            layoutMode = productLayoutMode,
                            onChangeLayoutMode = { viewModel.setProductLayoutMode(it) },
                            onSaveProduct = { entity, onDone -> viewModel.saveProduct(entity, onDone) },
                            onDeleteProduct = { viewModel.deleteProduct(it) }
                        )

                        MainTab.KASBON -> KasbonScreen(
                            storeName = storeProfile.name,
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
                            onExportExcel = { viewModel.exportExcelXlsx(it) },
                            onExportCsv = { viewModel.exportTransactionsCsv(it) },
                            onOpenTransactionReceipt = { viewModel.openReceiptPreview(it) }
                        )
                    }
                }
            }
        }
    }

    // Add First Product Bottom Sheet directly from Kasir
    if (showAddFirstProductSheet) {
        ProductEditorBottomSheet(
            initial = null,
            onDismiss = { showAddFirstProductSheet = false },
            onSave = { entity ->
                viewModel.saveProduct(entity) {
                    showAddFirstProductSheet = false
                }
            }
        )
    }

    // First-Launch Quick Tour Dialog (dengan opsi Restore Backup .json)
    if (showQuickTour) {
        QuickTourDialog(
            storeName = storeProfile.name,
            onRequestRestoreBackup = {
                onboardingRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onFinish = { viewModel.finishQuickTour() }
        )
    }

    // Stock Shortage / Out-of-Stock Quick Restock Dialog
    stockShortagePrompt?.let { prompt ->
        StockShortageDialog(
            prompt = prompt,
            onDismiss = { viewModel.dismissStockShortagePrompt() },
            onConfirmAddStock = { addedQty ->
                viewModel.confirmAddStock(
                    productId = prompt.product.id,
                    addedQuantity = addedQty,
                    addOneToCart = prompt.addOneToCartAfterRestock
                )
            }
        )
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
                    ReceiptImageGenerator.generateAndShare(context, txData, storeProfile)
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

/**
 * Bottom Navigation Bar bergaya kapsul mengambang ala iOS Liquid Glass / Frosted Blur,
 * dan bar rapi iOS Light / Dark pada mode standar.
 */
@Composable
private fun AdaptiveIosBottomBar(
    activeTab: MainTab,
    activeKasbonCount: Int,
    onSelectTab: (MainTab) -> Unit
) {
    val style = LocalAppThemeStyle.current

    if (style == AppThemeStyle.LIQUID_GLASS || style == AppThemeStyle.FROSTED_BLUR) {
        val capsuleShape = RoundedCornerShape(28.dp)
        val capsuleBg = if (style == AppThemeStyle.LIQUID_GLASS) {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.68f))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.72f))
            )
        }
        val borderBrush = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.98f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                Color.White.copy(alpha = 0.80f)
            )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(capsuleShape)
                    .background(capsuleBg)
                    .border(1.25.dp, borderBrush, capsuleShape)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            Color.Transparent
                        },
                        border = if (selected && style == AppThemeStyle.LIQUID_GLASS) {
                            BorderStroke(1.dp, Color.White.copy(alpha = 0.85f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onSelectTab(tab) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (tab == MainTab.KASBON && activeKasbonCount > 0) {
                                BadgedBox(badge = { Badge { Text(activeKasbonCount.toString()) } }) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    } else {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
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
