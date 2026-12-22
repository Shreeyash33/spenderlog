package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.getAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * Internal receiver for handling preset-add actions from widgets.
 *
 * This receiver is declared android:exported="false", so it cannot be triggered
 * by other applications. Only this app's own PendingIntents can deliver
 * ACTION_PRESET_ADD to it, preventing external apps from injecting arbitrary
 * transactions.
 */
class InternalTransactionReceiver : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent?.action
        if (action != ACTION_PRESET_ADD) return

        val amount = intent.getDoubleExtra(EXTRA_AMOUNT, -1.0)
            .takeIf { it > 0.0 }
            ?: intent.getStringExtra(EXTRA_AMOUNT)?.toDoubleOrNull()?.takeIf { it > 0.0 }
            ?: intent.getFloatExtra(EXTRA_AMOUNT, -1f).takeIf { it > 0.0 }?.toDouble()
            ?: -1.0

        if (amount <= 0.0) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    getAppContainer(appContext).transactionDao.insert(
                        TransactionEntity(
                            amount = amount,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                // Refresh widgets outside the lock so other taps aren't blocked.
                refreshAllWidgets(appContext)
            } catch (e: Exception) {
                Log.e("InternalTransactionReceiver", "Failed to insert preset transaction", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Internal widget provider for the Expense buttons widget.
 *
 * Declared android:exported="false" so it cannot be triggered by other applications.
 * Only this app's own PendingIntents can deliver APPWIDGET_UPDATE to it.
 */
class InternalExpenseButtonsWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        appWidgetManager.updateAppWidgetOptions(appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent?.action
        if (action != null && action != AppWidgetManager.ACTION_APPWIDGET_UPDATE) return
        super.onReceive(context, intent)
    }
}

/**
 * Provides the AppWidgetProvider interface for the Expense buttons widget.
 * This receiver is exported because the AppWidgetManager needs to deliver
 * APPWIDGET_UPDATE broadcasts to it. It only handles APPWIDGET_UPDATE actions
 * and delegates custom actions (ACTION_PRESET_ADD) to InternalTransactionReceiver.
 */
class ExpenseButtonsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        appWidgetManager.updateAppWidgetOptions(appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent?.action
        if (action != null && action != AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            // Internal/custom actions are handled by InternalTransactionReceiver,
            // which is not exported and cannot be triggered by other apps.
            return
        }
        super.onReceive(context, intent)
    }
}