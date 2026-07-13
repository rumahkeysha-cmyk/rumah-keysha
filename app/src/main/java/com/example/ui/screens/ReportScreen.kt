package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Category
import com.example.data.model.Transaction
import com.example.ui.viewmodel.CuankuViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: CuankuViewModel,
    filteredTransactions: List<Transaction>,
    categories: List<Category>,
    onTransactionClick: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit
) {
    val context = LocalContext.current
    
    // Search & filter values connected to ViewModel StateFlows
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val filterCategoryId by viewModel.filterCategoryId.collectAsState()
    val filterTimeRange by viewModel.filterTimeRange.collectAsState()

    var showExportDialog by remember { mutableStateOf(false) }
    var exportResultText by remember { mutableStateOf("") }
    var selectedExportFormat by remember { mutableStateOf("") }

    var categoryMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("report_screen_container"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Laporan Transaksi",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

                // Export Button
                IconButton(
                    onClick = { showExportDialog = true },
                    modifier = Modifier.background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Export Laporan",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Search Bar & Filter pills
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchQuery.value = it },
                placeholder = { Text("Cari transaksi...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_search_input"),
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )
        }

        // Time Range Filter Pills Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val ranges = listOf("HARIAN", "MINGGUAN", "BULANAN", "TAHUNAN", "SEMUA")
                ranges.forEach { range ->
                    val isSelected = filterTimeRange == range
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.filterTimeRange.value = range },
                        label = { Text(range, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Category & Type Filter Dropdowns Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Type filter dropdown / buttons
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("ALL", "PEMASUKAN", "PENGELUARAN").forEach { type ->
                        val isSelected = filterType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer 
                                            else MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clickable { viewModel.filterType.value = type }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (type == "ALL") "Semua" else if (type == "PEMASUKAN") "Masuk" else "Keluar",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer 
                                        else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Category filter dropdown menu
                Box(modifier = Modifier.weight(0.7f)) {
                    val currentCat = categories.firstOrNull { it.id == filterCategoryId }
                    TextButton(
                        onClick = { categoryMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (filterCategoryId != null) MaterialTheme.colorScheme.primaryContainer 
                                        else MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium
                            )
                    ) {
                        Text(
                            text = currentCat?.let { "${it.icon} ${it.name}" } ?: "Kategori Filter",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = if (filterCategoryId != null) MaterialTheme.colorScheme.onPrimaryContainer 
                                    else MaterialTheme.colorScheme.primary
                        )
                    }

                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Semua Kategori") },
                            onClick = {
                                viewModel.filterCategoryId.value = null
                                categoryMenuExpanded = false
                            }
                        )
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text("${cat.icon} ${cat.name}") },
                                onClick = {
                                    viewModel.filterCategoryId.value = cat.id
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Transactions List Header
        item {
            Text(
                text = "Daftar Hasil Pencarian (${filteredTransactions.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Filtered Transactions List
        if (filteredTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tidak ada transaksi yang cocok.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredTransactions) { tx ->
                TransactionRowItem(
                    tx = tx,
                    onClick = { onTransactionClick(tx) },
                    onDelete = { onDeleteTransaction(tx) }
                )
            }
        }
    }

    // Export Dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Ekspor Laporan Keuangan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "Pilih format ekspor laporan keuangan untuk periode ${filterTimeRange}:",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                selectedExportFormat = "PDF"
                                exportResultText = viewModel.generateReportText("PDF")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedExportFormat == "PDF") MaterialTheme.colorScheme.primary 
                                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text(
                                "Format PDF",
                                color = if (selectedExportFormat == "PDF") Color.White 
                                        else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Button(
                            onClick = {
                                selectedExportFormat = "EXCEL"
                                exportResultText = viewModel.generateReportText("EXCEL")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedExportFormat == "EXCEL") MaterialTheme.colorScheme.primary 
                                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text(
                                "Format Excel (CSV)",
                                color = if (selectedExportFormat == "EXCEL") Color.White 
                                        else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (exportResultText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Hasil Ekspor (Simulasi Direct File):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        OutlinedTextField(
                            value = exportResultText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            textStyle = MaterialTheme.typography.bodySmall,
                            maxLines = 10
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.showToast("Laporan berhasil diekspor dan disimpan ke local!")
                        showExportDialog = false
                        exportResultText = ""
                        selectedExportFormat = ""
                    },
                    enabled = exportResultText.isNotEmpty()
                ) {
                    Text("Unduh File")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExportDialog = false
                        exportResultText = ""
                        selectedExportFormat = ""
                    }
                ) {
                    Text("Tutup")
                }
            }
        )
    }
}
