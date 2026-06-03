package com.xpnz.expensetracker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0,
    val remoteId: String? = null,
    val rowNumber: Int = 0,
    val date: LocalDate,
    val docNumber: String = "",
    val vendor: String = "",
    val tag: String = "",
    val zeroVat: Double = 0.0,
    val vat: Double = 0.0,
    val withVat: Double = 0.0,
    val attachmentPath: String? = null,
    val needsSync: Boolean = true,
    val isDeleted: Boolean = false,
)

data class SavedTag(
    val name: String,
    val remoteId: String? = null,
)

data class ExpenseFilter(
    val vendorQuery: String = "",
    val tagQuery: String = "",
    val docNumberQuery: String = "",
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null,
)

enum class ReportPeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    CUSTOM,
}

data class ReportSummary(
    val periodLabel: String,
    val dateFrom: LocalDate,
    val dateTo: LocalDate,
    val totalZeroVat: Double,
    val totalWithVat: Double,
    val totalVat: Double,
    val vendorTotals: List<VendorTotal>,
    val entryCount: Int,
)

data class VendorTotal(
    val vendor: String,
    val zeroVat: Double,
    val withVat: Double,
)
