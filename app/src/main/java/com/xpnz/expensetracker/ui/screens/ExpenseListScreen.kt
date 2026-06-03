package com.xpnz.expensetracker.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xpnz.expensetracker.data.model.Expense
import com.xpnz.expensetracker.ui.viewmodel.ExpenseListViewModel
import java.text.NumberFormat
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(
    viewModel: ExpenseListViewModel,
    onAddManual: () -> Unit,
    onScanPhoto: () -> Unit,
    onEditExpense: (Long) -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onOcrReady: () -> Unit,
) {
    val expenses by viewModel.expenses.collectAsState()
    val filter by viewModel.filterState.collectAsState()
    val context = LocalContext.current
    var showFilters by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Expense?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.errorMessage.value) {
        viewModel.errorMessage.value?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.errorMessage.value = null
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            viewModel.importFromUri(context, it, onOcrReady)
        }
    }

    if (viewModel.isProcessing.value) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Processing document…") },
            text = { CircularProgressIndicator() },
            confirmButton = {},
        )
    }

    deleteTarget?.let { expense ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete entry #${expense.rowNumber}?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteExpense(expense.localId)
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Expenses") },
                actions = {
                    IconButton(onClick = onOpenReports) {
                        Icon(Icons.Default.Assessment, contentDescription = "Reports")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FloatingActionButton(onClick = onScanPhoto) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Scan")
                }
                FloatingActionButton(onClick = { filePicker.launch(arrayOf("image/*", "application/pdf", "text/xml", "application/xml")) }) {
                    Icon(Icons.Default.UploadFile, contentDescription = "Import")
                }
                FloatingActionButton(onClick = onAddManual) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TextButton(onClick = { showFilters = !showFilters }) {
                Text(if (showFilters) "Hide filters" else "Search & filter")
            }
            if (showFilters) {
                FilterPanel(filter, viewModel::updateFilter)
            }
            if (expenses.isEmpty()) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No expenses yet", style = MaterialTheme.typography.titleMedium)
                    Text("Scan, import, or add manually", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(expenses, key = { it.localId }) { expense ->
                        ExpenseCard(
                            expense = expense,
                            onClick = { onEditExpense(expense.localId) },
                            onDelete = { deleteTarget = expense },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPanel(
    filter: com.xpnz.expensetracker.data.model.ExpenseFilter,
    onUpdate: (com.xpnz.expensetracker.data.model.ExpenseFilter.() -> com.xpnz.expensetracker.data.model.ExpenseFilter) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = filter.vendorQuery,
            onValueChange = { q -> onUpdate { copy(vendorQuery = q) } },
            label = { Text("Vendor") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = filter.tagQuery,
            onValueChange = { q -> onUpdate { copy(tagQuery = q) } },
            label = { Text("Tag") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = filter.docNumberQuery,
            onValueChange = { q -> onUpdate { copy(docNumberQuery = q) } },
            label = { Text("Doc number") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = filter.dateFrom?.toString() ?: "",
                onValueChange = { v ->
                    onUpdate { copy(dateFrom = runCatching { java.time.LocalDate.parse(v) }.getOrNull()) }
                },
                label = { Text("From (yyyy-MM-dd)") },
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = filter.dateTo?.toString() ?: "",
                onValueChange = { v ->
                    onUpdate { copy(dateTo = runCatching { java.time.LocalDate.parse(v) }.getOrNull()) }
                },
                label = { Text("To") },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ExpenseCard(
    expense: Expense,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val currency = NumberFormat.getCurrencyInstance()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("#${expense.rowNumber} · ${expense.vendor.ifBlank { "—" }}", fontWeight = FontWeight.SemiBold)
                Text(
                    expense.date.format(DateTimeFormatter.ISO_LOCAL_DATE) +
                        if (expense.docNumber.isNotBlank()) " · ${expense.docNumber}" else "",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (expense.tag.isNotBlank()) {
                    Text("Tag: ${expense.tag}", style = MaterialTheme.typography.labelMedium)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(currency.format(expense.withVat), fontWeight = FontWeight.Bold)
                Text("ex VAT ${currency.format(expense.zeroVat)}", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
            }
        }
    }
}
