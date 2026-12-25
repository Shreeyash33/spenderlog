package com.example.budgetwidget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetPeriodDao {

    @Insert
    suspend fun insert(budgetPeriod: BudgetPeriodEntity): Long

    @Update
    suspend fun update(budgetPeriod: BudgetPeriodEntity)

    @Delete
    suspend fun delete(budgetPeriod: BudgetPeriodEntity)

    @Query("SELECT * FROM budget_periods WHERE periodStart = :periodStart AND periodType = :periodType")
    suspend fun getByPeriod(periodStart: Long, periodType: String): BudgetPeriodEntity?

    @Query("SELECT * FROM budget_periods WHERE id = :id")
    suspend fun getById(id: Long): BudgetPeriodEntity?

    @Query("SELECT * FROM budget_periods WHERE periodStart BETWEEN :start AND :end ORDER BY periodStart ASC")
    suspend fun getBetween(start: Long, end: Long): List<BudgetPeriodEntity>

    @Query("SELECT * FROM budget_periods ORDER BY periodStart ASC")
    fun observeAll(): Flow<List<BudgetPeriodEntity>>

    @Query("DELETE FROM budget_periods WHERE periodStart BETWEEN :start AND :end")
    suspend fun deleteBetween(start: Long, end: Long): Int

    @Query("DELETE FROM budget_periods WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
