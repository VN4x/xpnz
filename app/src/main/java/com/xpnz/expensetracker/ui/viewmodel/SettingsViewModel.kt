package com.xpnz.expensetracker.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xpnz.expensetracker.data.ExpenseRepository
import com.xpnz.expensetracker.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: ExpenseRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    var serverUrl = mutableStateOf("")
    var email = mutableStateOf("")
    var password = mutableStateOf("")
    var statusMessage = mutableStateOf<String?>(null)
    var isLoading = mutableStateOf(false)

    init {
        viewModelScope.launch {
            serverUrl.value = settings.serverUrl.first()
            settings.userEmail.first()?.let { email.value = it }
        }
    }

    fun saveServerUrl() {
        viewModelScope.launch {
            settings.setServerUrl(serverUrl.value)
            statusMessage.value = "Server URL saved"
        }
    }

    fun login() {
        viewModelScope.launch {
            isLoading.value = true
            runCatching {
                settings.setServerUrl(serverUrl.value)
                repository.login(email.value.trim(), password.value)
                statusMessage.value = "Logged in and synced"
            }.onFailure { statusMessage.value = it.message }
            isLoading.value = false
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            isLoading.value = true
            runCatching {
                repository.pullFromServer()
                statusMessage.value = "Sync complete"
            }.onFailure { statusMessage.value = it.message }
            isLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            settings.clearAuth()
            statusMessage.value = "Logged out"
        }
    }
}
