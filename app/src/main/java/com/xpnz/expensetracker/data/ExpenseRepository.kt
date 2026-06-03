package com.xpnz.expensetracker.data

import com.xpnz.expensetracker.data.local.AppDatabase
import com.xpnz.expensetracker.data.local.SavedTagEntity
import com.xpnz.expensetracker.data.model.Expense
import com.xpnz.expensetracker.data.model.ExpenseFilter
import com.xpnz.expensetracker.data.model.ReportPeriod
import com.xpnz.expensetracker.data.model.ReportSummary
import com.xpnz.expensetracker.data.model.VendorTotal
import com.xpnz.expensetracker.data.remote.AuthRequest
import com.xpnz.expensetracker.data.remote.PbExpenseBody
import com.xpnz.expensetracker.data.remote.PbTagBody
import com.xpnz.expensetracker.data.remote.PocketBaseApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

class ExpenseRepository(
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    private val expenseDao = db.expenseDao()
    private val tagDao = db.tagDao()
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun observeExpenses(filter: ExpenseFilter): Flow<List<Expense>> =
        expenseDao.observeFiltered(
            vendor = filter.vendorQuery.trim(),
            tag = filter.tagQuery.trim(),
            docNo = filter.docNumberQuery.trim(),
            fromDate = filter.dateFrom,
            toDate = filter.dateTo,
        )

    fun observeTags(): Flow<List<String>> = tagDao.observeAll()

    suspend fun getExpense(id: Long): Expense? = expenseDao.getById(id)

    suspend fun saveExpense(expense: Expense, saveTagToDropdown: Boolean): Long {
        val rowNumber = if (expense.localId == 0L) {
            expenseDao.nextRowNumber()
        } else {
            expense.rowNumber
        }
        val toSave = expense.copy(
            rowNumber = rowNumber,
            needsSync = true,
        )
        val id = if (toSave.localId == 0L) {
            expenseDao.insert(toSave)
        } else {
            expenseDao.update(toSave)
            toSave.localId
        }
        if (saveTagToDropdown && toSave.tag.isNotBlank()) {
            tagDao.insert(SavedTagEntity(name = toSave.tag.trim()))
            syncTagToServer(toSave.tag.trim())
        }
        syncToServer()
        return id
    }

    suspend fun deleteExpense(id: Long) {
        expenseDao.softDelete(id)
        syncToServer()
    }

    suspend fun login(email: String, password: String) {
        val api = requireApi()
        val response = api.login(AuthRequest(email, password))
        settings.setAuth(response.token, response.record.email)
        pullFromServer()
    }

    suspend fun pullFromServer() {
        val token = settings.authToken.first() ?: return
        val api = requireApi()
        val remote = api.listExpenses(bearer(token))
        remote.items.forEach { record ->
            val existing = expenseDao.getByRemoteId(record.id)
            val parsed = Expense(
                localId = existing?.localId ?: 0,
                remoteId = record.id,
                rowNumber = record.rowNumber,
                date = LocalDate.parse(record.date, dateFormatter),
                docNumber = record.docNumber,
                vendor = record.vendor,
                tag = record.tag,
                zeroVat = record.zeroVat,
                vat = record.vat,
                withVat = record.withVat,
                needsSync = false,
            )
            if (existing == null) expenseDao.insert(parsed) else expenseDao.update(parsed.copy(localId = existing.localId))
        }
        val tags = api.listTags(bearer(token))
        tags.items.forEach { record ->
            tagDao.insert(SavedTagEntity(name = record.name, remoteId = record.id))
        }
    }

    private suspend fun syncToServer() {
        val token = settings.authToken.first() ?: return
        val api = requireApi()
        expenseDao.getPendingSync().forEach { expense ->
            if (expense.isDeleted) {
                if (expense.remoteId != null) {
                    api.deleteExpense(bearer(token), expense.remoteId)
                }
                expenseDao.hardDelete(expense.localId)
                return@forEach
            }
            val body = PbExpenseBody(
                rowNumber = expense.rowNumber,
                date = expense.date.format(dateFormatter),
                docNumber = expense.docNumber,
                vendor = expense.vendor,
                tag = expense.tag,
                zeroVat = expense.zeroVat,
                vat = expense.vat,
                withVat = expense.withVat,
            )
            val remote = if (expense.remoteId == null) {
                api.createExpense(bearer(token), body)
            } else {
                api.updateExpense(bearer(token), expense.remoteId, body)
            }
            expenseDao.update(expense.copy(remoteId = remote.id, needsSync = false))
        }
    }

    private suspend fun syncTagToServer(name: String) {
        val token = settings.authToken.first() ?: return
        runCatching {
            requireApi().createTag(bearer(token), PbTagBody(name))
        }
    }

    suspend fun buildReport(
        period: ReportPeriod,
        customFrom: LocalDate?,
        customTo: LocalDate?,
    ): ReportSummary {
        val today = LocalDate.now()
        val (from, to, label) = when (period) {
            ReportPeriod.DAILY -> Triple(today, today, "Daily — ${formatDate(today)}")
            ReportPeriod.WEEKLY -> {
                val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val end = start.plusDays(6)
                Triple(start, end, "Weekly — ${formatDate(start)} – ${formatDate(end)}")
            }
            ReportPeriod.MONTHLY -> {
                val start = today.withDayOfMonth(1)
                val end = today.with(TemporalAdjusters.lastDayOfMonth())
                Triple(start, end, "Monthly — ${today.month} ${today.year}")
            }
            ReportPeriod.YEARLY -> {
                val start = today.withDayOfYear(1)
                val end = today.with(TemporalAdjusters.lastDayOfYear())
                Triple(start, end, "Yearly — ${today.year}")
            }
            ReportPeriod.CUSTOM -> {
                val start = customFrom ?: today
                val end = customTo ?: today
                Triple(start, end, "Custom — ${formatDate(start)} – ${formatDate(end)}")
            }
        }
        val entries = expenseDao.getForReport(from, to)
        val vendorMap = linkedMapOf<String, Pair<Double, Double>>()
        var totalZero = 0.0
        var totalWith = 0.0
        var totalVat = 0.0
        entries.forEach { e ->
            totalZero += e.zeroVat
            totalWith += e.withVat
            totalVat += e.vat
            val current = vendorMap[e.vendor] ?: (0.0 to 0.0)
            vendorMap[e.vendor] = (current.first + e.zeroVat) to (current.second + e.withVat)
        }
        return ReportSummary(
            periodLabel = label,
            dateFrom = from,
            dateTo = to,
            totalZeroVat = totalZero,
            totalWithVat = totalWith,
            totalVat = totalVat,
            vendorTotals = vendorMap.map { (vendor, totals) ->
                VendorTotal(vendor = vendor.ifBlank { "(no vendor)" }, zeroVat = totals.first, withVat = totals.second)
            }.sortedByDescending { it.withVat },
            entryCount = entries.size,
        )
    }

    private suspend fun requireApi(): PocketBaseApi {
        val baseUrl = settings.serverUrl.first()
        require(baseUrl.isNotBlank()) { "Set PocketBase server URL in Settings" }
        return Retrofit.Builder()
            .baseUrl("$baseUrl/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PocketBaseApi::class.java)
    }

    private fun bearer(token: String) = "Bearer $token"

    private fun formatDate(date: LocalDate) =
        date.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()))
}
