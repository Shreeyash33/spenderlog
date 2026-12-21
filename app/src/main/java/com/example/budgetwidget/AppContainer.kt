package com.example.budgetwidget

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.budgetwidget.data.AppDatabase
import com.example.budgetwidget.data.BudgetPeriodDao
import com.example.budgetwidget.data.BudgetPeriodEntity
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.data.SavingsDao
import com.example.budgetwidget.data.SavingsEntity
import com.example.budgetwidget.data.SettingsRepository
import com.example.budgetwidget.data.TransactionDao
import com.example.budgetwidget.data.TransactionEntity
import kotlinx.coroutines.flow.Flow

class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    val transactionDao: TransactionDao by lazy {
        database.transactionDao()
    }

    val savingsDao: SavingsDao by lazy {
        database.savingsDao()
    }

    val budgetPeriodDao: BudgetPeriodDao by lazy {
        database.budgetPeriodDao()
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            val appContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: newInstance(appContext)
            }
        }

        private fun newInstance(context: Context): AppContainer {
            val app = context as? SpenderLogApplication
            return if (app != null) {
                app.appContainer
            } else {
                AppContainer(context).also { INSTANCE = it }
            }
        }
    }
}

fun getAppContainer(context: Context): AppContainer = AppContainer.getInstance(context)

class BudgetViewModel(private val container: AppContainer) : ViewModel() {

    fun observeSettings(): Flow<Settings> = container.settingsRepository.observeSettings()

    fun observeTransactions(): Flow<List<TransactionEntity>> = container.transactionDao.observeAll()

    fun observeSavings(): Flow<List<SavingsEntity>> = container.savingsDao.observeAll()

    fun observeBudgetPeriods(): Flow<List<BudgetPeriodEntity>> = container.budgetPeriodDao.observeAll()

    suspend fun addSavings(amount: Double, timestamp: Long) {
        container.savingsDao.insert(
            SavingsEntity(amount = amount, timestamp = timestamp)
        )
    }

    suspend fun updateSavings(id: Long, amount: Double, timestamp: Long) {
        container.savingsDao.update(
            SavingsEntity(id = id, amount = amount, timestamp = timestamp)
        )
    }

    suspend fun deleteSavings(saving: SavingsEntity) {
        container.savingsDao.delete(saving)
    }

    suspend fun addTransaction(amount: Double, timestamp: Long) {
        container.transactionDao.insert(
            TransactionEntity(amount = amount, timestamp = timestamp)
        )
    }

    suspend fun updateTransaction(id: Long, amount: Double, timestamp: Long) {
        container.transactionDao.update(
            TransactionEntity(id = id, amount = amount, timestamp = timestamp)
        )
    }

    suspend fun deleteTransaction(t: TransactionEntity) {
        container.transactionDao.delete(t)
    }

    suspend fun getDaySum(dayStart: Long, dayEnd: Long): Double {
        return container.transactionDao.sumBetween(dayStart, dayEnd)
    }

    suspend fun getBetween(start: Long, end: Long): List<TransactionEntity> {
        return container.transactionDao.getBetween(start, end)
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(BudgetViewModel::class.java)) {
                        return BudgetViewModel(
                            AppContainer.getInstance(application)
                        ) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class")
                }
            }
        }
    }
}
