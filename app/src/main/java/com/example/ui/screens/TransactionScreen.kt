package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Category
import com.example.data.model.Transaction
import com.example.ui.viewmodel.CuankuViewModel
import com.example.ui.viewmodel.ParsedTransaction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionScreen(
    viewModel: CuankuViewModel,
    categories: List<Category>,
    selectedTx: Transaction?,
    onSaveSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Form inputs state
    var title by remember { mutableStateOf(selectedTx?.title ?: "") }
    var amountStr by remember { mutableStateOf(selectedTx?.amount?.toInt()?.toString() ?: "") }
    var transactionType by remember { mutableStateOf(selectedTx?.type ?: "PENGELUARAN") }
    var selectedCategoryId by remember { mutableStateOf(selectedTx?.categoryId ?: 0) }
    var note by remember { mutableStateOf(selectedTx?.note ?: "") }
    var timestamp by remember { mutableStateOf(selectedTx?.timestamp ?: System.currentTimeMillis()) }

    // Dropdowns / UI states
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    
    // Auto-record / voice state
    var isRecordingActive by remember { mutableStateOf(false) }
    var voiceInputText by remember { mutableStateOf("") }
    var autoParseTextResult by remember { mutableStateOf<ParsedTransaction?>(null) }
    
    // Scanner simulation state
    var isScanningActive by remember { mutableStateOf(false) }
    var scanningProgress by remember { mutableStateOf(0f) }

    // Update Category selection when list loads or type changes
    val filteredCategories = categories.filter { it.type == transactionType }
    LaunchedEffect(transactionType, categories) {
        if (selectedCategoryId == 0 || categories.none { it.id == selectedCategoryId && it.type == transactionType }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id ?: 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(scrollState)
            .testTag("transaction_screen_container"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Form Title
        Text(
            text = if (selectedTx != null) "Edit Transaksi" else "Tambah Transaksi",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Type selection Tabs
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButton(
                selected = transactionType == "PENGELUARAN",
                onClick = { transactionType = "PENGELUARAN" },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("Pengeluaran")
            }
            SegmentedButton(
                selected = transactionType == "PEMASUKAN",
                onClick = { transactionType = "PEMASUKAN" },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Pemasukan")
            }
        }

        // SMART AUTOMATED FEATURES CARD
        if (selectedTx == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "✨ Fitur Cerdas Otomatis",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Gunakan suara atau scan struk untuk mengisi form ini secara instan!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Voice/Text input button
                        Button(
                            onClick = { 
                                isRecordingActive = true
                                voiceInputText = ""
                                autoParseTextResult = null
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Suara / Teks", color = MaterialTheme.colorScheme.onSurface)
                        }

                        // Scan Receipt button
                        Button(
                            onClick = {
                                isScanningActive = true
                                scanningProgress = 0f
                                coroutineScope.launch {
                                    while (scanningProgress < 1f) {
                                        delay(150)
                                        scanningProgress += 0.1f
                                    }
                                    isScanningActive = false
                                    val parsed = viewModel.scanReceiptSimulation("mock_uri")
                                    title = parsed.title
                                    amountStr = parsed.amount.toInt().toString()
                                    transactionType = parsed.type
                                    selectedCategoryId = parsed.categoryId
                                    viewModel.showToast("Struk berhasil di-scan: ${parsed.title}")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Struk", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // SCANNING PROGRESS LOADER
        if (isScanningActive) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Sedang memindai nota / struk belanja...", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { scanningProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // TEXT / VOICE DIALOG INPUT
        if (isRecordingActive) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Ketik atau Katakan Sesuatu:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Contoh: 'beli nasi goreng 15000', 'gaji sampingan 350000'",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = voiceInputText,
                        onValueChange = { 
                            voiceInputText = it
                            autoParseTextResult = viewModel.parseAutomatedText(it)
                        },
                        placeholder = { Text("Ketik disini atau simulasi input suara...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Voice Simulator buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { 
                                voiceInputText = "beli kopi kenangan 45000"
                                autoParseTextResult = viewModel.parseAutomatedText(voiceInputText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("🗣️ Kopi 45rb", color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = { 
                                voiceInputText = "gaji bulanan dari kantor 8500000"
                                autoParseTextResult = viewModel.parseAutomatedText(voiceInputText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("🗣️ Gaji 8.5Jt", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    // Parse feedback
                    autoParseTextResult?.let { parsed ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Hasil Deteksi Otomatis:", style = MaterialTheme.typography.labelMedium)
                                    Text("Judul: ${parsed.title}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("Nominal: Rp ${String.format("%,.0f", parsed.amount)}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Jenis: ${parsed.type} | Kategori: ${parsed.categoryName}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = {
                                        title = parsed.title
                                        amountStr = parsed.amount.toInt().toString()
                                        transactionType = parsed.type
                                        selectedCategoryId = parsed.categoryId
                                        isRecordingActive = false
                                        viewModel.showToast("Form berhasil diisi otomatis!")
                                    }
                                ) {
                                    Text("Terapkan")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { isRecordingActive = false }) {
                            Text("Tutup")
                        }
                    }
                }
            }
        }

        // STANDARD TRANSACTION FORM CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title Input
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Transaksi") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_title_input"),
                    singleLine = true,
                    shape = MaterialTheme.shapes.large
                )

                // Amount Input
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Nominal (Rp)") },
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_amount_input"),
                    singleLine = true,
                    shape = MaterialTheme.shapes.large
                )

                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded }
                ) {
                    val currentCat = categories.firstOrNull { it.id == selectedCategoryId }
                    OutlinedTextField(
                        value = currentCat?.let { "${it.icon} ${it.name}" } ?: "Pilih Kategori",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    )
                    ExposedDropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        filteredCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text("${cat.icon} ${cat.name}") },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Note Input
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan / Keterangan") },
                    leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                )

                // Form Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("Batal")
                    }

                    Button(
                        onClick = {
                            val nominal = amountStr.toDoubleOrNull() ?: 0.0
                            val cat = categories.firstOrNull { it.id == selectedCategoryId }
                            val catName = cat?.name ?: "Lain-lain"
                            
                            if (selectedTx != null) {
                                viewModel.updateTransaction(
                                    id = selectedTx.id,
                                    title = title,
                                    amount = nominal,
                                    type = transactionType,
                                    categoryId = selectedCategoryId,
                                    categoryName = catName,
                                    note = note,
                                    timestamp = timestamp
                                )
                            } else {
                                viewModel.addTransaction(
                                    title = title,
                                    amount = nominal,
                                    type = transactionType,
                                    categoryId = selectedCategoryId,
                                    categoryName = catName,
                                    note = note
                                )
                            }
                            onSaveSuccess()
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
