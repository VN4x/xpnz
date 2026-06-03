package com.xpnz.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.xpnz.expensetracker.ui.ExpenseTrackerNavHost
import com.xpnz.expensetracker.ui.theme.ExpenseTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ExpenseTrackerApp
        setContent {
            ExpenseTrackerTheme {
                ExpenseTrackerNavHost(
                    repository = app.repository,
                    settings = app.settings,
                )
            }
        }
    }
}
