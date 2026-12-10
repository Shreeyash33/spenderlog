package com.example.budgetwidget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsDao {

    @Insert
    suspend fun insert(saving: SavingsEntity): Long

    @Update
    suspend fun update(saving: SavingsEntity)

    @Delete
    suspend fun delete(saving: SavingsEntity)

    @Query("SELECT * FROM savings ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SavingsEntity>>

    @Query("SELECT * FROM savings WHERE timestamp BETWEEN :start AND :end")
    suspend fun getBetween(start: Long, end: Long): List<SavingsEntity>

    @Query("SELECT COALESCE(SUM(amount),0) FROM savings WHERE timestamp BETWEEN :start AND :end")
    suspend fun sumBetween(start: Long, end: Long): Double

    @Query("SELECT * FROM savings ORDER BY timestamp ASC")
    suspend fun getAll(): List<SavingsEntity>

    @Query("DELETE FROM savings WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long): Int

    @Query("SELECT COUNT(*) FROM savings WHERE timestamp < :cutoff")
    suspend fun countOlderThan(cutoff: Long): Int

    @Query("DELETE FROM savings")
    suspend fun deleteAll(): Int

    @Query("SELECT COUNT(*) FROM savings")
    suspend fun countAll(): Int

    @Query("DELETE FROM savings WHERE timestamp BETWEEN :start AND :end")
    suspend fun deleteBetween(start: Long, end: Long): Int

    @Query("SELECT COUNT(*) FROM savings WHERE timestamp BETWEEN :start AND :end")
    suspend fun countBetween(start: Long, end: Long): Int
}
