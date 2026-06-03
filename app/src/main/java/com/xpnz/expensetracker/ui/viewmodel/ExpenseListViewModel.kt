package com.xpnz.expensetracker.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xpnz.expensetracker.data.ExpenseRepository
import com.xpnz.expensetracker.data.model.Expense
import com.xpnz.expensetracker.data.model.ExpenseFilter
import com.xpnz.expensetracker.ocr.OcrParser
import com.xpnz.expensetracker.ocr.TextRecognitionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExpenseListViewModel(
    private val repository: ExpenseRepository,
) : ViewModel() {
    private val filter = MutableStateFlow(ExpenseFilter())
    val filterState: StateFlow<ExpenseFilter> = filter.asStateFlow()

    val expenses = filter
        .flatMapLatest { repository.observeExpenses(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ocrDraft = mutableStateOf<Expense?>(null)
    val isProcessing = mutableStateOf(false)
    val errorMessage = mutableStateOf<String?>(null)

    fun updateFilter(update: ExpenseFilter.() -> ExpenseFilter) {
        filter.value = filter.value.update()
    }

    fun clearOcrDraft() {
        ocrDraft.value = null
    }

    fun processBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            isProcessing.value = true
            runCatching {
                val text = TextRecognitionHelper.recognizeBitmap(bitmap)
                val parsed = OcrParser.parse(text)
                ocrDraft.value = OcrParser.toExpenseDraft(parsed)
            }.onFailure { errorMessage.value = it.message }
            isProcessing.value = false
        }
    }

    fun importFromUri(context: Context, uri: Uri, onReady: () -> Unit) {
        viewModelScope.launch {
            isProcessing.value = true
            runCatching {
                val text = TextRecognitionHelper.recognizeUri(context, uri)
                val parsed = OcrParser.parse(text)
                ocrDraft.value = OcrParser.toExpenseDraft(parsed)
                onReady()
            }.onFailure { errorMessage.value = it.message }
            isProcessing.value = false
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch { repository.deleteExpense(id) }
    }
}
