package com.example.budgetwidget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** The budget amount for a single budget period (day, week, or month). */
@Entity(
    tableName = "budget_periods",
    indices = [
        Index("periodStart"),
        Index("periodType"),
        Index(value = ["periodStart", "periodType"], unique = true)
    ]
)
data class BudgetPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val periodStart: Long,
    val periodType: String
)
