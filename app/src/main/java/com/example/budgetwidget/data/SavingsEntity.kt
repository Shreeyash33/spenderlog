package com.example.budgetwidget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A saved amount of money, kept separately from expenditure transactions. */
@Entity(
    tableName = "savings",
    indices = [
        Index("timestamp"),
        Index(
            value = ["origin", "generatedPeriodStart", "generatedPeriodType"],
            unique = true
        )
    ]
)
data class SavingsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val timestamp: Long,
    val origin: String? = null,
    val generatedPeriodStart: Long? = null,
    val generatedPeriodType: String? = null
) {
    companion object {
        const val ORIGIN_MANUAL = "MANUAL"
        const val ORIGIN_GENERATED = "GENERATED"
    }
}
