package com.kasirwarung.pos.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kasirwarung.pos.data.db.entity.KasbonEntity
import com.kasirwarung.pos.service.AppThemeStyle
import com.kasirwarung.pos.ui.components.EmptyStateView
import com.kasirwarung.pos.ui.components.SegmentedToggle
import com.kasirwarung.pos.ui.components.SoftCard
import com.kasirwarung.pos.ui.theme.BrandColors
import com.kasirwarung.pos.ui.theme.LocalAppThemeStyle
import com.kasirwarung.pos.util.FormatUtils

@Composable
fun KasbonScreen(
    storeName: String,
    kasbonList: List<KasbonEntity>,
    onAddManualKasbon: (String, String, Long, String, () -> Unit) -> Unit,
    onRecordInstallment: (Long, Long, String) -> Unit,
    onSettleKasbon: (Long) -> Unit,
    onDeleteKasbon: (KasbonEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Aktif, 1 = Lunas
    var showAddSheet by remember { mutableStateOf(false) }
    var installmentTarget by remember { mutableStateOf<KasbonEntity?>(null) }
    var settleTarget by remember { mutableStateOf<KasbonEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<KasbonEntity?>(null) }

    val activeList = remember(kasbonList) { kasbonList.filter { !it.isSettled } }
    val settledList = remember(kasbonList) { kasbonList.filter { it.isSettled } }
    val totalActiveDebt = remember(activeList) { activeList.sumOf { it.remainingDebt } }
    val shownList = if (tabIndex == 0) activeList else settledList

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // Active Debt Summary Card
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Total Kasbon Belum Lunas",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormatUtils.formatRupiah(totalActiveDebt),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${activeList.size} pelanggan aktif • ${settledList.size} sudah lunas",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }

            SegmentedToggle(
                options = listOf("Aktif (${activeList.size})", "Lunas (${settledList.size})"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it }
            )

            if (shownList.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.MenuBook,
                    title = if (tabIndex == 0) "Tidak ada kasbon aktif" else "Belum ada kasbon lunas",
                    subtitle = if (tabIndex == 0) {
                        "Catatan hutang dari kasir atau tambah manual akan muncul di sini."
                    } else {
                        "Pelanggan yang sudah melunasi kasbon akan tersimpan di tab ini."
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(shownList, key = { it.id }) { kasbon ->
                        KasbonCard(
                            kasbon = kasbon,
                            onTagihWa = {
                                val waUrl = FormatUtils.buildKasbonWhatsAppUrl(
                                    customerName = kasbon.customerName,
                                    customerPhone = kasbon.customerPhone,
                                    remainingDebt = kasbon.remainingDebt,
                                    storeName = storeName
                                )
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    onShowMessage("Tidak dapat membuka WhatsApp di perangkat ini")
                                }
                            },
                            onCicil = { installmentTarget = kasbon },
                            onLunas = { settleTarget = kasbon },
                            onDelete = { deleteTarget = kasbon }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Catat Kasbon", fontWeight = FontWeight.SemiBold) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showAddSheet) {
        AddManualKasbonSheet(
            onDismiss = { showAddSheet = false },
            onSave = { name, phone, amount, note ->
                onAddManualKasbon(name, phone, amount, note) {
                    showAddSheet = false
                }
            }
        )
    }

    installmentTarget?.let { target ->
        InstallmentDialog(
            kasbon = target,
            onDismiss = { installmentTarget = null },
            onConfirm = { amount, note ->
                onRecordInstallment(target.id, amount, note)
                installmentTarget = null
            }
        )
    }

    settleTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { settleTarget = null },
            title = { Text("Tandai Lunas?") },
            text = {
                Text(
                    "Sisa kasbon ${target.customerName} sebesar " +
                        "${FormatUtils.formatRupiah(target.remainingDebt)} akan ditandai lunas sepenuhnya."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSettleKasbon(target.id)
                        settleTarget = null
                    }
                ) {
                    Text("Ya, Lunas")
                }
            },
            dismissButton = {
                TextButton(onClick = { settleTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus Catatan Kasbon?") },
            text = {
                Text("Catatan kasbon atas nama ${target.customerName} akan dihapus permanen.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteKasbon(target)
                        deleteTarget = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun KasbonCard(
    kasbon: KasbonEntity,
    onTagihWa: () -> Unit,
    onCicil: () -> Unit,
    onLunas: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    val statusBg = if (kasbon.isSettled) {
        if (isDark) BrandColors.SuccessContainerDark else BrandColors.SuccessContainerLight
    } else {
        if (isDark) BrandColors.WarningContainerDark else BrandColors.WarningContainerLight
    }
    val statusInk = if (kasbon.isSettled) {
        if (isDark) BrandColors.SuccessDark else BrandColors.Success
    } else {
        if (isDark) BrandColors.WarningDark else BrandColors.Warning
    }

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kasbon.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = FormatUtils.formatShortDateTime(kasbon.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (kasbon.customerPhone.isNotBlank()) {
                        Text(
                            text = "WA: ${kasbon.customerPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = if (kasbon.isSettled) "LUNAS" else "BELUM LUNAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusInk,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (kasbon.isSettled) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(34.dp)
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

            if (kasbon.note.isNotBlank()) {
                Text(
                    text = "Catatan: ${kasbon.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (kasbon.isSettled) "Total Kasbon" else "Sisa Hutang",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatRupiah(
                            if (kasbon.isSettled) kasbon.totalDebt else kasbon.remainingDebt
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (kasbon.isSettled) statusInk else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (kasbon.paidAmount > 0L && !kasbon.isSettled) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Sudah dicicil",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${FormatUtils.formatRupiah(kasbon.paidAmount)} / ${FormatUtils.formatRupiah(kasbon.totalDebt)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (!kasbon.isSettled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTagihWa,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandColors.WhatsAppDarkGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.15f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tagih WA", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onCicil,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cicil", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onLunas,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lunas", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallmentDialog(
    kasbon: KasbonEntity,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    var amountText by rememberSaveable(kasbon.id) { mutableStateOf("") }
    var note by rememberSaveable(kasbon.id) { mutableStateOf("") }
    val amount = FormatUtils.parseRupiahInput(amountText)
    val isValid = amount in 1L..kasbon.remainingDebt

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Cicilan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${kasbon.customerName} • Sisa: ${FormatUtils.formatRupiah(kasbon.remainingDebt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal Cicilan (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    supportingText = {
                        Text(
                            if (amount > kasbon.remainingDebt) {
                                "Melebihi sisa hutang"
                            } else {
                                FormatUtils.formatRupiah(amount)
                            }
                        )
                    }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (Opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(amount, note) },
                enabled = isValid
            ) {
                Text("Simpan Cicilan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddManualKasbonSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalAppThemeStyle.current == AppThemeStyle.IOS_DARK
    var customerName by rememberSaveable { mutableStateOf("") }
    var customerPhone by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    val amount = FormatUtils.parseRupiahInput(amountText)
    val isValid = customerName.trim().isNotEmpty() && amount > 0L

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
                text = "Catat Kasbon Manual",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text("Nama Pelanggan *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                label = { Text("Nomor WhatsApp (Opsional)") },
                placeholder = { Text("081234567890") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                label = { Text("Total Kasbon (Rp) *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text(FormatUtils.formatRupiah(amount)) }
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan Belanja (Opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(customerName, customerPhone, amount, note) },
                enabled = isValid,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("Simpan Kasbon", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
