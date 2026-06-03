package com.xpnz.expensetracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.xpnz.expensetracker.data.ExpenseRepository
import com.xpnz.expensetracker.data.SettingsRepository
import com.xpnz.expensetracker.ui.screens.CameraCaptureScreen
import com.xpnz.expensetracker.ui.screens.EditExpenseScreen
import com.xpnz.expensetracker.ui.screens.ExpenseListScreen
import com.xpnz.expensetracker.ui.screens.ReportScreen
import com.xpnz.expensetracker.ui.screens.SettingsScreen
import com.xpnz.expensetracker.ui.viewmodel.EditExpenseViewModel
import com.xpnz.expensetracker.ui.viewmodel.ExpenseListViewModel
import com.xpnz.expensetracker.ui.viewmodel.ReportViewModel
import com.xpnz.expensetracker.ui.viewmodel.SettingsViewModel
import com.xpnz.expensetracker.ui.viewmodel.ViewModelFactory

object Routes {
    const val LIST = "list"
    const val EDIT = "edit/{expenseId}"
    const val EDIT_NEW = "edit/new"
    const val EDIT_OCR = "edit/ocr"
    const val CAMERA = "camera"
    const val REPORT = "report"
    const val SETTINGS = "settings"

    fun edit(id: Long) = "edit/$id"
}

@Composable
fun ExpenseTrackerNavHost(
    repository: ExpenseRepository,
    settings: SettingsRepository,
) {
    val navController = rememberNavController()
    val factory = remember { ViewModelFactory(repository, settings) }

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            val vm: ExpenseListViewModel = viewModel(factory = factory)
            ExpenseListScreen(
                viewModel = vm,
                onAddManual = { navController.navigate(Routes.EDIT_NEW) },
                onScanPhoto = { navController.navigate(Routes.CAMERA) },
                onEditExpense = { navController.navigate(Routes.edit(it)) },
                onOpenReports = { navController.navigate(Routes.REPORT) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOcrReady = { navController.navigate(Routes.EDIT_OCR) },
            )
        }
        composable(Routes.CAMERA) {
            CameraCaptureScreen(
                onCaptured = { bitmap ->
                    val vm: ExpenseListViewModel = viewModel(factory = factory)
                    vm.processBitmap(bitmap)
                    navController.popBackStack()
                    navController.navigate(Routes.EDIT_OCR)
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.EDIT_NEW) {
            val vm: EditExpenseViewModel = viewModel(factory = factory)
            EditExpenseScreen(
                viewModel = vm,
                expenseId = null,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.EDIT_OCR) {
            val listVm: ExpenseListViewModel = viewModel(factory = factory)
            val vm: EditExpenseViewModel = viewModel(factory = factory)
            EditExpenseScreen(
                viewModel = vm,
                expenseId = null,
                draftFromOcr = listVm.ocrDraft.value,
                onSaved = {
                    listVm.clearOcrDraft()
                    navController.popBackStack(Routes.LIST, false)
                },
                onBack = {
                    listVm.clearOcrDraft()
                    navController.popBackStack()
                },
            )
        }
        composable(
            Routes.EDIT,
            arguments = listOf(navArgument("expenseId") { type = NavType.LongType }),
        ) { entry ->
            val vm: EditExpenseViewModel = viewModel(factory = factory)
            EditExpenseScreen(
                viewModel = vm,
                expenseId = entry.arguments?.getLong("expenseId"),
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.REPORT) {
            val vm: ReportViewModel = viewModel(factory = factory)
            ReportScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(factory = factory)
            SettingsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
