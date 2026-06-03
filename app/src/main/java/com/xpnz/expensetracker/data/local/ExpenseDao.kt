package com.xpnz.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.xpnz.expensetracker.data.model.Expense
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ExpenseDao {
    @Query(
        """
        SELECT * FROM expenses
        WHERE isDeleted = 0
        AND (:vendor = '' OR vendor LIKE '%' || :vendor || '%')
        AND (:tag = '' OR tag LIKE '%' || :tag || '%')
        AND (:docNo = '' OR docNumber LIKE '%' || :docNo || '%')
        AND (:fromDate IS NULL OR date >= :fromDate)
        AND (:toDate IS NULL OR date <= :toDate)
        ORDER BY date DESC, localId DESC
        """,
    )
    fun observeFiltered(
        vendor: String,
        tag: String,
        docNo: String,
        fromDate: LocalDate?,
        toDate: LocalDate?,
    ): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE localId = :id AND isDeleted = 0")
    suspend fun getById(id: Long): Expense?

    @Query("SELECT * FROM expenses WHERE needsSync = 1 OR remoteId IS NULL")
    suspend fun getPendingSync(): List<Expense>

    @Query(
        """
        SELECT * FROM expenses
        WHERE isDeleted = 0
        AND date >= :fromDate AND date <= :toDate
        ORDER BY vendor ASC, date DESC
        """,
    )
    suspend fun getForReport(fromDate: LocalDate, toDate: LocalDate): List<Expense>

    @Query("SELECT COALESCE(MAX(rowNumber), 0) + 1 FROM expenses")
    suspend fun nextRowNumber(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense): Long

    @Update
    suspend fun update(expense: Expense)

    @Query("UPDATE expenses SET isDeleted = 1, needsSync = 1 WHERE localId = :id")
    suspend fun softDelete(id: Long)

    @Query("DELETE FROM expenses WHERE localId = :id")
    suspend fun hardDelete(id: Long)

    @Query("SELECT * FROM expenses WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getByRemoteId(remoteId: String): Expense?
}
