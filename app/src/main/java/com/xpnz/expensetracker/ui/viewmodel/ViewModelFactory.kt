package com.xpnz.expensetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.xpnz.expensetracker.data.ExpenseRepository
import com.xpnz.expensetracker.data.SettingsRepository

class ViewModelFactory(
    private val repository: ExpenseRepository,
    private val settings: SettingsRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(ExpenseListViewModel::class.java) ->
            ExpenseListViewModel(repository) as T
        modelClass.isAssignableFrom(EditExpenseViewModel::class.java) ->
            EditExpenseViewModel(repository) as T
        modelClass.isAssignableFrom(ReportViewModel::class.java) ->
            ReportViewModel(repository) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(repository, settings) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
