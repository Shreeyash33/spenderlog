package com.example.budgetwidget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A saved amount of money, kept separately from expenditure transactions. */
@Entity(
    tableName = "savings",
    indices = [Index("timestamp")]
)
data class SavingsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val timestamp: Long
)
