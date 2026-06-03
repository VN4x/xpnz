package com.xpnz.expensetracker.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xpnz.expensetracker.data.ExpenseRepository
import com.xpnz.expensetracker.data.model.Expense
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class EditExpenseViewModel(
    private val repository: ExpenseRepository,
) : ViewModel() {
    val tags = repository.observeTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var date = mutableStateOf(LocalDate.now())
    var docNumber = mutableStateOf("")
    var vendor = mutableStateOf("")
    var tag = mutableStateOf("")
    var zeroVat = mutableStateOf("")
    var vat = mutableStateOf("")
    var withVat = mutableStateOf("")
    var saveTagToDropdown = mutableStateOf(true)
    var rowNumber = mutableStateOf(0)
    var localId = mutableStateOf(0L)
    var isLoading = mutableStateOf(false)
    var errorMessage = mutableStateOf<String?>(null)

    fun loadFromDraft(expense: Expense) {
        localId.value = expense.localId
        rowNumber.value = expense.rowNumber
        date.value = expense.date
        docNumber.value = expense.docNumber
        vendor.value = expense.vendor
        tag.value = expense.tag
        zeroVat.value = formatAmount(expense.zeroVat)
        vat.value = formatAmount(expense.vat)
        withVat.value = formatAmount(expense.withVat)
    }

    fun loadExpense(id: Long) {
        viewModelScope.launch {
            isLoading.value = true
            repository.getExpense(id)?.let { e ->
                loadFromDraft(e)
            }
            isLoading.value = false
        }
    }

    fun recalcFromZeroAndVat() {
        val z = zeroVat.value.toDoubleOrNull() ?: 0.0
        val v = vat.value.toDoubleOrNull() ?: 0.0
        withVat.value = formatAmount(z + v)
    }

    fun recalcFromTotal() {
        val t = withVat.value.toDoubleOrNull() ?: 0.0
        val v = vat.value.toDoubleOrNull() ?: 0.0
        zeroVat.value = formatAmount((t - v).coerceAtLeast(0.0))
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val z = zeroVat.value.toDoubleOrNull() ?: 0.0
            val v = vat.value.toDoubleOrNull() ?: 0.0
            val t = withVat.value.toDoubleOrNull() ?: (z + v)
            val expense = Expense(
                localId = localId.value,
                rowNumber = rowNumber.value,
                date = date.value,
                docNumber = docNumber.value.trim(),
                vendor = vendor.value.trim(),
                tag = tag.value.trim(),
                zeroVat = z,
                vat = v,
                withVat = t,
            )
            runCatching {
                repository.saveExpense(expense, saveTagToDropdown.value)
                onDone()
            }.onFailure { errorMessage.value = it.message }
        }
    }

    private fun formatAmount(v: Double) =
        if (v == 0.0) "" else "%.2f".format(v)
}
