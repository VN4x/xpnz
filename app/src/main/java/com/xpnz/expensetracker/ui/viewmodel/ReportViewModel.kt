package com.xpnz.expensetracker.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xpnz.expensetracker.data.ExpenseRepository
import com.xpnz.expensetracker.data.model.ReportPeriod
import com.xpnz.expensetracker.data.model.ReportSummary
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReportViewModel(
    private val repository: ExpenseRepository,
) : ViewModel() {
    var selectedPeriod = mutableStateOf(ReportPeriod.MONTHLY)
    var customFrom = mutableStateOf(LocalDate.now().withDayOfMonth(1))
    var customTo = mutableStateOf(LocalDate.now())
    var report = mutableStateOf<ReportSummary?>(null)
    var isLoading = mutableStateOf(false)

    init {
        loadReport()
    }

    fun loadReport() {
        viewModelScope.launch {
            isLoading.value = true
            report.value = repository.buildReport(
                selectedPeriod.value,
                customFrom.value,
                customTo.value,
            )
            isLoading.value = false
        }
    }
}
