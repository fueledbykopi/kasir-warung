package com.kasirwarung.pos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kasirwarung.pos.data.db.entity.PaymentMethod
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.data.db.entity.TransactionWithItems
import com.kasirwarung.pos.data.repository.CartItem
import com.kasirwarung.pos.service.AppThemeStyle
import com.kasirwarung.pos.ui.StockShortagePrompt
import com.kasirwarung.pos.ui.components.BarcodeScannerDialog
import com.kasirwarung.pos.ui.components.CleanSearchBar
import com.kasirwarung.pos.ui.components.EmptyStateView
import com.kasirwarung.pos.ui.components.SegmentedToggle
import com.kasirwarung.pos.ui.components.SoftCard
import com.kasirwarung.pos.ui.theme.BrandColors
import com.kasirwarung.pos.ui.theme.LocalAppThemeStyle
import com.kasirwarung.pos.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasirScreen(
    products: List<ProductEntity>,
    cartQuantities: Map<Long, Int>,
    cartItems: List<CartItem>,
    isBusy: Boolean,
    onAddToCart: (ProductEntity) -> Unit,
    onDecrementCart: (Long) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onClearCart: () -> Unit,
    onBarcodeScanned: (String) -> Unit,
    onAddFirstProduct: () -> Unit,
    onRequestRestoreBackup: () -> Unit,
    onLoadDemoProducts: () -> Unit,
    onCheckout: (
        paymentMethod: String,
        paidAmount: Long,
        customerName: String,
        customerPhone: String,
        kasbonNote: String,
        onCompleted: () -> Unit
    ) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Semua") }
    var showScanner by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    val categories = remember(products) {
        listOf("Semua") + products.map { it.category }.distinct().sorted()
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        val query = searchQuery.trim().lowercase()
        products.filter { p ->
            val matchCat = selectedCategory == "Semua" || p.category == selectedCategory
            val matchQuery = query.isEmpty() ||
                p.name.lowercase().contains(query) ||
                p.barcode.lowercase().contains(query) ||
                p.category.lowercase().contains(query)
            matchCat && matchQuery
        }
    }

    val totalItems = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val totalPrice = remember(cartItems) { cartItems.sumOf { it.subtotal } }

    // Saat belum ada produk sama sekali: tampilkan ajakan menambahkan produk pertama
    if (products.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Text(
                        text = "Mulai Jualan di Kasir",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Belum ada daftar barang di toko Anda. Tambahkan produk pertama Anda untuk mulai mencatat transaksi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onAddFirstProduct,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tambah Produk Pertama",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    OutlinedButton(
                        onClick = onRequestRestoreBackup,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore Backup (.json)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    TextButton(onClick = onLoadDemoProducts) {
                        Text(
                            text = "Atau muat 8 contoh produk (Demo)",
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search & Barcode Scanner Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari barang atau barcode...",
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = { showScanner = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scan Barcode",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(categories, key = { it }) { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Product Grid
            if (filteredProducts.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "Barang tidak ditemukan",
                    subtitle = "Coba kata kunci lain atau tambah produk baru di tab Produk."
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = if (totalItems > 0) 112.dp else 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        val qtyInCart = cartQuantities[product.id] ?: 0
                        PosProductCard(
                            product = product,
                            qtyInCart = qtyInCart,
                            onTap = { onAddToCart(product) },
                            onIncrement = { onAddToCart(product) },
                            onDecrement = { onDecrementCart(product.id) },
                            onCancelItem = { onRemoveFromCart(product.id) }
                        )
                    }
                }
            }
        }

        // Floating Cart Summary Bar with Quick Cancel
        if (totalItems > 0) {
            Surface(
                onClick = { showCheckoutSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onClearCart,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.18f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Batalkan semua keranjang",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "$totalItems barang di keranjang",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Text(
                                text = FormatUtils.formatRupiah(totalPrice),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White
                    ) {
                        Text(
                            text = "Bayar",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "Scan Barcode Barang",
            onBarcodeScanned = { code ->
                showScanner = false
                onBarcodeScanned(code)
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        CheckoutBottomSheet(
            cartItems = cartItems,
            isBusy = isBusy,
            onIncrement = onAddToCart,
            onDecrement = onDecrementCart,
            onRemove = onRemoveFromCart,
            onClearCart = {
                onClearCart()
                showCheckoutSheet = false
            },
            onDismiss = { showCheckoutSheet = false },
            onConfirmCheckout = { method, paid, name, phone, note ->
                onCheckout(method, paid, name, phone, note) {
                    showCheckoutSheet = false
                }
            }
        )
    }
}

@Composable
private fun PosProductCard(
    product: ProductEntity,
    qtyInCart: Int,
    onTap: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onCancelItem: () -> Unit
) {
    val style = LocalAppThemeStyle.current
    val isDark = style == AppThemeStyle.IOS_DARK
    val inCart = qtyInCart > 0
    val shape = RoundedCornerShape(20.dp)

    val stockColor = when {
        product.stock <= 0 -> if (isDark) BrandColors.DangerDark else BrandColors.Danger
        product.stock <= 5 -> if (isDark) BrandColors.WarningDark else BrandColors.Warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cardModifier = when {
        style == AppThemeStyle.LIQUID_GLASS -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.64f))
            )
            val borderBrush = if (inCart) {
                Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))
            } else {
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.96f), MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                )
            }
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bgBrush)
                .border(if (inCart) 2.dp else 1.2.dp, borderBrush, shape)
                .clickable(onClick = onTap)
        }

        style == AppThemeStyle.FROSTED_BLUR -> {
            val borderColor = if (inCart) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.88f)
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color.White.copy(alpha = 0.74f))
                .border(if (inCart) 2.dp else 1.dp, borderColor, shape)
                .clickable(onClick = onTap)
        }

        else -> {
            val borderColor = if (inCart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(if (inCart) 2.dp else 1.dp, borderColor, shape)
                .clickable(onClick = onTap)
        }
    }

    Column(
        modifier = cardModifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = product.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            if (inCart) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "${qtyInCart}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            minLines = 2
        )

        Text(
            text = FormatUtils.formatRupiah(product.sellingPrice),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (product.stock <= 0) "Stok Habis" else "Stok: ${product.stock}",
            style = MaterialTheme.typography.bodySmall,
            color = stockColor,
            fontWeight = if (product.stock <= 5) FontWeight.SemiBold else FontWeight.Normal
        )

        // Jika produk dipilih masuk keranjang, tampilkan opsi kurangi, tambah, dan BATAL
        if (inCart) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onCancelItem,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Batalkan produk",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Batal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        onClick = onDecrement,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Kurangi",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onIncrement,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Tambah",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
    cartItems: List<CartItem>,
    isBusy: Boolean,
    onIncrement: (ProductEntity) -> Unit,
    onDecrement: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onClearCart: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmCheckout: (
        paymentMethod: String,
        paidAmount: Long,
        customerName: String,
        customerPhone: String,
        kasbonNote: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    val totalAmount = remember(cartItems) { cartItems.sumOf { it.subtotal } }

    var paymentIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Tunai, 1 = Kasbon
    var paidInput by rememberSaveable { mutableStateOf(totalAmount.toString()) }
    var useExactCash by rememberSaveable { mutableStateOf(true) }
    var customerName by rememberSaveable { mutableStateOf("") }
    var customerPhone by rememberSaveable { mutableStateOf("") }
    var kasbonNote by rememberSaveable { mutableStateOf("") }

    // Sinkronkan Uang Pas otomatis jika qty diubah di dalam sheet pembayaran
    LaunchedEffect(totalAmount, useExactCash) {
        if (useExactCash) {
            paidInput = totalAmount.toString()
        }
    }

    val paidAmount = FormatUtils.parseRupiahInput(paidInput)
    val changeAmount = paidAmount - totalAmount
    val isCashMode = paymentIndex == 0
    val canSubmit = if (isCashMode) {
        paidAmount >= totalAmount && !isBusy
    } else {
        customerName.trim().isNotEmpty() && !isBusy
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pembayaran",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onClearCart) {
                    Text("Batalkan Semua", color = MaterialTheme.colorScheme.error)
                }
            }

            // Cart Items List
            SoftCard(containerColor = MaterialTheme.colorScheme.background) {
                Column(modifier = Modifier.padding(12.dp)) {
                    cartItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FormatUtils.formatRupiah(item.product.sellingPrice)} x ${item.quantity} = ${FormatUtils.formatRupiah(item.subtotal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDecrement(item.product.id) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurang", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { onIncrement(item.product) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onRemove(item.product.id) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Batalkan barang",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < cartItems.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            // Total Highlight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Belanja",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatRupiah(totalAmount),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Mode Toggle: Tunai vs Kasbon
            SegmentedToggle(
                options = listOf("Tunai", "Kasbon"),
                selectedIndex = paymentIndex,
                onSelect = { paymentIndex = it }
            )

            if (isCashMode) {
                Text(
                    text = "Pilih Cepat Uang Tunai",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val quickOptions = listOf(
                    "Uang Pas" to totalAmount,
                    "10rb" to 10_000L,
                    "20rb" to 20_000L,
                    "50rb" to 50_000L,
                    "100rb" to 100_000L
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickOptions) { (label, amount) ->
                        val selected = paidAmount == amount
                        FilterChip(
                            selected = selected,
                            onClick = {
                                useExactCash = (label == "Uang Pas")
                                paidInput = amount.toString()
                            },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = paidInput,
                    onValueChange = { raw ->
                        useExactCash = false
                        paidInput = raw.filter { it.isDigit() }
                    },
                    label = { Text("Uang Diterima (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = {
                        Text("Nominal: ${FormatUtils.formatRupiah(paidAmount)}")
                    }
                )

                val changeBg = when {
                    changeAmount >= 0L -> if (isDark) BrandColors.SuccessContainerDark else BrandColors.SuccessContainerLight
                    else -> if (isDark) BrandColors.WarningContainerDark else BrandColors.WarningContainerLight
                }
                val changeInk = when {
                    changeAmount >= 0L -> if (isDark) BrandColors.SuccessDark else BrandColors.Success
                    else -> if (isDark) BrandColors.WarningDark else BrandColors.Warning
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(changeBg)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (changeAmount >= 0L) "Kembalian" else "Kurang Bayar",
                        style = MaterialTheme.typography.titleMedium,
                        color = changeInk
                    )
                    Text(
                        text = FormatUtils.formatRupiah(kotlin.math.abs(changeAmount)),
                        style = MaterialTheme.typography.titleLarge,
                        color = changeInk,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Nama Pelanggan *") },
                    placeholder = { Text("Contoh: Ibu Sari") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Nomor WhatsApp (Opsional)") },
                    placeholder = { Text("Contoh: 081234567890") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kasbonNote,
                    onValueChange = { kasbonNote = it },
                    label = { Text("Catatan (Opsional)") },
                    placeholder = { Text("Otomatis terisi daftar belanja jika kosong") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    onConfirmCheckout(
                        if (isCashMode) PaymentMethod.TUNAI else PaymentMethod.KASBON,
                        if (isCashMode) paidAmount else 0L,
                        customerName,
                        customerPhone,
                        kasbonNote
                    )
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = if (isCashMode) "Selesaikan Transaksi" else "Simpan ke Buku Kasbon",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * Layar Sukses Transaksi dengan 2 tombol utama: Cetak Struk (Bluetooth) & Kirim Struk (WA).
 */
@Composable
fun CheckoutSuccessDialog(
    data: TransactionWithItems,
    isPrinting: Boolean,
    onPrintReceipt: () -> Unit,
    onShareReceiptImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val tx = data.transaction
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    val successColor = if (isDark) BrandColors.SuccessDark else BrandColors.Success

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = if (isDark) Color(0xFF1C1C1E) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Berhasil",
                    tint = successColor,
                    modifier = Modifier.size(64.dp)
                )

                Text(
                    text = if (tx.paymentMethod == PaymentMethod.KASBON) {
                        "Kasbon Tercatat!"
                    } else {
                        "Transaksi Berhasil!"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = tx.receiptNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReceiptSummaryRow("Total Belanja", FormatUtils.formatRupiah(tx.totalAmount), bold = true)
                        if (tx.paymentMethod == PaymentMethod.KASBON) {
                            ReceiptSummaryRow("Metode", "KASBON")
                            ReceiptSummaryRow("Pelanggan", tx.customerName.ifBlank { "-" })
                        } else {
                            ReceiptSummaryRow("Tunai", FormatUtils.formatRupiah(tx.paidAmount))
                            ReceiptSummaryRow(
                                "Kembalian",
                                FormatUtils.formatRupiah(tx.changeAmount),
                                valueColor = successColor,
                                bold = true
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onPrintReceipt,
                    enabled = !isPrinting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isPrinting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Mencetak Struk...")
                    } else {
                        Icon(Icons.Rounded.Print, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cetak Struk", fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = onShareReceiptImage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandColors.WhatsAppDarkGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kirim Struk (WA)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Tutup / Transaksi Baru")
                }
            }
        }
    }
}

/**
 * Dialog peringatan saat stok barang habis atau jumlah transaksi melebihi stok tersedia,
 * sekaligus menawarkan penambahan stok langsung dalam 1 ketukan.
 */
@Composable
fun StockShortageDialog(
    prompt: StockShortagePrompt,
    onDismiss: () -> Unit,
    onConfirmAddStock: (addedQuantity: Int) -> Unit
) {
    val product = prompt.product
    val neededMin = if (prompt.addOneToCartAfterRestock) {
        ((prompt.currentCartQty + 1) - product.stock).coerceAtLeast(1)
    } else {
        (prompt.currentCartQty - product.stock).coerceAtLeast(1)
    }
    var addQtyText by rememberSaveable(product.id, prompt.currentCartQty) {
        mutableStateOf(maxOf(neededMin, 10).toString())
    }
    val addQty = addQtyText.filter { it.isDigit() }.toIntOrNull() ?: 0
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    val warnColor = if (isDark) BrandColors.WarningDark else BrandColors.Warning

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = warnColor,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = if (product.stock <= 0) "Stok Habis!" else "Stok Tidak Mencukupi",
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (product.stock <= 0) {
                        "Stok \"${product.name}\" saat ini habis (0). Apakah Anda ingin menambah stok sekarang?"
                    } else {
                        "Stok \"${product.name}\" tersisa ${product.stock}, sedangkan jumlah transaksi membutuhkan lebih banyak. Ingin menambah stok sekarang?"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(5, 10, 20, 50)) { preset ->
                        FilterChip(
                            selected = addQty == preset,
                            onClick = { addQtyText = preset.toString() },
                            label = { Text("+$preset", fontWeight = FontWeight.SemiBold) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = addQtyText,
                    onValueChange = { addQtyText = it.filter { c -> c.isDigit() } },
                    label = { Text("Jumlah Tambah Stok") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = {
                        Text("Stok baru akan menjadi: ${product.stock + addQty}")
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmAddStock(addQty) },
                enabled = addQty >= neededMin
            ) {
                Text(
                    text = if (prompt.addOneToCartAfterRestock) "Tambah Stok & Masuk Kasir" else "Tambah Stok",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun ReceiptSummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}
