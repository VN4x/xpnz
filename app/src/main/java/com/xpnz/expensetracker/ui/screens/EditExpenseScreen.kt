package com.xpnz.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xpnz.expensetracker.data.model.Expense
import com.xpnz.expensetracker.ui.viewmodel.EditExpenseViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditExpenseScreen(
    viewModel: EditExpenseViewModel,
    expenseId: Long?,
    draftFromOcr: Expense? = null,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val tags by viewModel.tags.collectAsState()
    var tagExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(expenseId, draftFromOcr) {
        when {
            draftFromOcr != null -> viewModel.loadFromDraft(draftFromOcr)
            expenseId != null && expenseId > 0 -> viewModel.loadExpense(expenseId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (expenseId != null && expenseId > 0) "Edit expense" else "New expense") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.save(onSaved) }) {
                        Text("Save")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (viewModel.rowNumber.value > 0) {
                Text("Row #${viewModel.rowNumber.value}", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedTextField(
                value = viewModel.date.value.toString(),
                onValueChange = { v ->
                    runCatching { java.time.LocalDate.parse(v) }.onSuccess { viewModel.date.value = it }
                },
                label = { Text("Date (yyyy-MM-dd)") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = viewModel.docNumber.value,
                onValueChange = { viewModel.docNumber.value = it },
                label = { Text("Document number") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = viewModel.vendor.value,
                onValueChange = { viewModel.vendor.value = it },
                label = { Text("Vendor") },
                modifier = Modifier.fillMaxWidth(),
            )
            ExposedDropdownMenuBox(expanded = tagExpanded, onExpandedChange = { tagExpanded = it }) {
                OutlinedTextField(
                    value = viewModel.tag.value,
                    onValueChange = { viewModel.tag.value = it },
                    label = { Text("Reference tag") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(tagExpanded) },
                )
                DropdownMenu(
                    expanded = tagExpanded,
                    onDismissRequest = { tagExpanded = false },
                    modifier = Modifier.exposedDropdownSize(),
                ) {
                    tags.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t) },
                            onClick = {
                                viewModel.tag.value = t
                                tagExpanded = false
                            },
                        )
                    }
                }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Switch(checked = viewModel.saveTagToDropdown.value, onCheckedChange = { viewModel.saveTagToDropdown.value = it })
                Text("Save tag to dropdown", modifier = Modifier.padding(start = 8.dp))
            }
            OutlinedTextField(
                value = viewModel.zeroVat.value,
                onValueChange = {
                    viewModel.zeroVat.value = it
                    viewModel.recalcFromZeroAndVat()
                },
                label = { Text("Amount ex VAT") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = viewModel.vat.value,
                onValueChange = {
                    viewModel.vat.value = it
                    viewModel.recalcFromZeroAndVat()
                },
                label = { Text("VAT") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = viewModel.withVat.value,
                onValueChange = {
                    viewModel.withVat.value = it
                    viewModel.recalcFromTotal()
                },
                label = { Text("Total inc VAT") },
                modifier = Modifier.fillMaxWidth(),
            )
            viewModel.errorMessage.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
