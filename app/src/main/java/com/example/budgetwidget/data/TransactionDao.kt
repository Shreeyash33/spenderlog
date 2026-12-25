package com.example.budgetwidget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(t: TransactionEntity): Long

    @Update
    suspend fun update(t: TransactionEntity)

    @Delete
    suspend fun delete(t: TransactionEntity)

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE timestamp BETWEEN :start AND :end")
    suspend fun getBetween(start: Long, end: Long): List<TransactionEntity>

    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE timestamp BETWEEN :start AND :end")
    suspend fun sumBetween(start: Long, end: Long): Double

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: Long): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions ORDER BY timestamp ASC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("DELETE FROM transactions WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE timestamp < :cutoff")
    suspend fun countOlderThan(cutoff: Long): Int

    @Query("DELETE FROM transactions")
    suspend fun deleteAll(): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countAll(): Int

    @Query("DELETE FROM transactions WHERE timestamp BETWEEN :start AND :end")
    suspend fun deleteBetween(start: Long, end: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE timestamp BETWEEN :start AND :end")
    suspend fun countBetween(start: Long, end: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE timestamp = :timestamp AND amount = :amount)")
    suspend fun exists(timestamp: Long, amount: Double): Boolean

    @Insert
    @Transaction
    suspend fun insertAll(items: List<TransactionEntity>)
}