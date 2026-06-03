package com.xpnz.expensetracker

import android.app.Application
import com.xpnz.expensetracker.data.ExpenseRepository
import com.xpnz.expensetracker.data.SettingsRepository
import com.xpnz.expensetracker.data.local.AppDatabase

class ExpenseTrackerApp : Application() {
    lateinit var repository: ExpenseRepository
        private set
    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
        repository = ExpenseRepository(AppDatabase.get(this), settings)
    }
}
