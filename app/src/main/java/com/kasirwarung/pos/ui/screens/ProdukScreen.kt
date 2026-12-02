package com.kasirwarung.pos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kasirwarung.pos.data.db.entity.ProductEntity
import com.kasirwarung.pos.service.AppThemeStyle
import com.kasirwarung.pos.service.ProductLayoutMode
import com.kasirwarung.pos.ui.components.BarcodeScannerDialog
import com.kasirwarung.pos.ui.components.CleanSearchBar
import com.kasirwarung.pos.ui.components.EmptyStateView
import com.kasirwarung.pos.ui.components.SoftCard
import com.kasirwarung.pos.ui.theme.BrandColors
import com.kasirwarung.pos.ui.theme.LocalAppThemeStyle
import com.kasirwarung.pos.util.FormatUtils

private val DEFAULT_CATEGORIES = listOf("Sembako", "Makanan", "Minuman", "Kebutuhan", "Rokok", "Lainnya")

@Composable
fun ProdukScreen(
    products: List<ProductEntity>,
    layoutMode: ProductLayoutMode,
    onChangeLayoutMode: (ProductLayoutMode) -> Unit,
    onSaveProduct: (ProductEntity, () -> Unit) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val filteredProducts = remember(products, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            products
        } else {
            products.filter {
                it.name.lowercase().contains(q) ||
                    it.barcode.lowercase().contains(q) ||
                    it.category.lowercase().contains(q)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CleanSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Cari produk, kategori, atau barcode...",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Info jumlah produk & pemilih layout (Daftar / Grid / Ringkas)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredProducts.size} produk",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LayoutModeChip(
                        icon = Icons.AutoMirrored.Rounded.ViewList,
                        label = ProductLayoutMode.LIST.label,
                        selected = layoutMode == ProductLayoutMode.LIST,
                        onClick = { onChangeLayoutMode(ProductLayoutMode.LIST) }
                    )
                    LayoutModeChip(
                        icon = Icons.Rounded.GridView,
                        label = ProductLayoutMode.GRID.label,
                        selected = layoutMode == ProductLayoutMode.GRID,
                        onClick = { onChangeLayoutMode(ProductLayoutMode.GRID) }
                    )
                    LayoutModeChip(
                        icon = Icons.Rounded.TableRows,
                        label = ProductLayoutMode.COMPACT.label,
                        selected = layoutMode == ProductLayoutMode.COMPACT,
                        onClick = { onChangeLayoutMode(ProductLayoutMode.COMPACT) }
                    )
                }
            }

            if (filteredProducts.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Inventory2,
                    title = "Belum ada produk",
                    subtitle = "Tekan tombol Tambah Produk untuk mulai mengisi stok warung Anda."
                )
            } else {
                when (layoutMode) {
                    ProductLayoutMode.LIST -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                InventoryProductCard(
                                    product = product,
                                    onEdit = {
                                        editingProduct = product
                                        showEditorSheet = true
                                    },
                                    onDelete = { deletingProduct = product }
                                )
                            }
                        }
                    }

                    ProductLayoutMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                InventoryGridCard(
                                    product = product,
                                    onEdit = {
                                        editingProduct = product
                                        showEditorSheet = true
                                    },
                                    onDelete = { deletingProduct = product }
                                )
                            }
                        }
                    }

                    ProductLayoutMode.COMPACT -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                InventoryCompactRow(
                                    product = product,
                                    onEdit = {
                                        editingProduct = product
                                        showEditorSheet = true
                                    },
                                    onDelete = { deletingProduct = product }
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingProduct = null
                showEditorSheet = true
            },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Tambah Produk", fontWeight = FontWeight.SemiBold) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showEditorSheet) {
        ProductEditorBottomSheet(
            initial = editingProduct,
            onDismiss = { showEditorSheet = false },
            onSave = { entity ->
                onSaveProduct(entity) {
                    showEditorSheet = false
                }
            }
        )
    }

    deletingProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProduct = null },
            title = { Text("Hapus Produk?") },
            text = {
                Text("Produk \"${target.name}\" akan dihapus dari daftar inventaris. Riwayat transaksi lama tetap aman.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(target)
                        deletingProduct = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProduct = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun LayoutModeChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            if (selected) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun InventoryProductCard(
    product: ProductEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    val profitColor = if (isDark) BrandColors.SuccessDark else BrandColors.Success
    val lowStockColor = when {
        product.stock <= 0 -> if (isDark) BrandColors.DangerDark else BrandColors.Danger
        product.stock <= 5 -> if (isDark) BrandColors.WarningDark else BrandColors.Warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = product.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (product.stock <= 0) "Stok Habis" else "Stok: ${product.stock}",
                        style = MaterialTheme.typography.labelMedium,
                        color = lowStockColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (product.barcode.isNotBlank()) {
                    Text(
                        text = "Barcode: ${product.barcode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Jual: ${FormatUtils.formatRupiah(product.sellingPrice)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Modal: ${FormatUtils.formatRupiah(product.capitalPrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Untung/pcs: ${FormatUtils.formatRupiah(product.profitPerUnit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = profitColor
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Hapus",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryGridCard(
    product: ProductEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    val profitColor = if (isDark) BrandColors.SuccessDark else BrandColors.Success
    val lowStockColor = when {
        product.stock <= 0 -> if (isDark) BrandColors.DangerDark else BrandColors.Danger
        product.stock <= 5 -> if (isDark) BrandColors.WarningDark else BrandColors.Warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Hapus",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = FormatUtils.formatRupiah(product.sellingPrice),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (product.stock <= 0) "Habis" else "Stok ${product.stock}",
                    style = MaterialTheme.typography.labelSmall,
                    color = lowStockColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "+${FormatUtils.formatNumber(product.profitPerUnit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = profitColor
                )
            }
        }
    }
}

@Composable
private fun InventoryCompactRow(
    product: ProductEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    val lowStockColor = when {
        product.stock <= 0 -> if (isDark) BrandColors.DangerDark else BrandColors.Danger
        product.stock <= 5 -> if (isDark) BrandColors.WarningDark else BrandColors.Warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${product.category} • ${if (product.stock <= 0) "Stok Habis" else "Stok ${product.stock}"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = lowStockColor
                )
            }

            Text(
                text = FormatUtils.formatRupiah(product.sellingPrice),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorBottomSheet(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK

    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var barcode by rememberSaveable(initial?.id) { mutableStateOf(initial?.barcode.orEmpty()) }
    var category by rememberSaveable(initial?.id) { mutableStateOf(initial?.category ?: "Sembako") }
    var capitalText by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.capitalPrice?.toString().orEmpty())
    }
    var sellingText by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.sellingPrice?.toString().orEmpty())
    }
    var stockText by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.stock?.toString() ?: "10")
    }
    var showScanner by remember { mutableStateOf(false) }

    val capital = FormatUtils.parseRupiahInput(capitalText)
    val selling = FormatUtils.parseRupiahInput(sellingText)
    val stock = stockText.filter { it.isDigit() }.toIntOrNull() ?: 0
    val isValid = name.trim().isNotEmpty() && selling > 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Tambah Produk Baru" else "Edit Produk",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama Produk *") },
                placeholder = { Text("Contoh: Indomie Goreng") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("Barcode (Opsional)") },
                    placeholder = { Text("Scan atau ketik kode") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = { showScanner = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scan Barcode",
                            tint = Color.White
                        )
                    }
                }
            }

            Text(
                text = "Kategori",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DEFAULT_CATEGORIES) { cat ->
                    FilterChip(
                        selected = category.equals(cat, ignoreCase = true),
                        onClick = { category = cat },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Nama Kategori") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = capitalText,
                    onValueChange = { capitalText = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga Modal") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                    supportingText = { Text(FormatUtils.formatRupiah(capital)) }
                )
                OutlinedTextField(
                    value = sellingText,
                    onValueChange = { sellingText = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga Jual *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                    supportingText = { Text(FormatUtils.formatRupiah(selling)) }
                )
            }

            OutlinedTextField(
                value = stockText,
                onValueChange = { stockText = it.filter { c -> c.isDigit() } },
                label = { Text("Jumlah Stok") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val entity = (initial ?: ProductEntity(
                        name = name.trim(),
                        barcode = barcode.trim(),
                        category = category.trim().ifEmpty { "Lainnya" },
                        capitalPrice = capital,
                        sellingPrice = selling,
                        stock = stock
                    )).copy(
                        name = name.trim(),
                        barcode = barcode.trim(),
                        category = category.trim().ifEmpty { "Lainnya" },
                        capitalPrice = capital,
                        sellingPrice = selling,
                        stock = stock
                    )
                    onSave(entity)
                },
                enabled = isValid,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = if (initial == null) "Simpan Produk" else "Perbarui Produk",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "Scan Barcode Produk",
            onBarcodeScanned = { code ->
                barcode = code
                showScanner = false
            },
            onDismiss = { showScanner = false }
        )
    }
}
