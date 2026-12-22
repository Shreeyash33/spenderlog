package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.budgetwidget.getAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * Internal receiver for handling budget override actions from widgets.
 *
 * This receiver is declared android:exported="false", so it cannot be triggered
 * by other applications. Only this app's own PendingIntents can deliver
 * ACTION_BUDGET_SET to it, preventing external apps from modifying the user's
 * budget.
 */
class InternalBudgetSetterReceiver : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent?.action
        if (action != ACTION_BUDGET_SET) return

        val value = intent.getDoubleExtra(EXTRA_VALUE, -1.0).takeIf { it >= 0.0 }
            ?: intent.getStringExtra(EXTRA_VALUE)?.toDoubleOrNull()?.takeIf { it >= 0.0 }
            ?: intent.getFloatExtra(EXTRA_VALUE, -1f).takeIf { it >= 0.0 }?.toDouble()

        if (value == null) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    val container = getAppContainer(appContext)
                    if (container.settingsRepository.budgetControl.first() == "OVERRIDE") {
                        container.settingsRepository.setDayBudgetOverride(value)
                        refreshAllWidgets(appContext)
                    }
                }
            } catch (e: Exception) {
                Log.e("InternalBudgetSetterReceiver", "Failed to set budget override", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Internal widget provider for the Budget setter widget.
 *
 * Declared android:exported="false" so it cannot be triggered by other applications.
 * Only this app's own PendingIntents can deliver APPWIDGET_UPDATE to it.
 */
class InternalBudgetSetterWidgetReceiver : AppWidgetProvider() {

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
 * Provides the AppWidgetProvider interface for the Budget setter widget.
 * This receiver is exported because the AppWidgetManager needs to deliver
 * APPWIDGET_UPDATE broadcasts to it. It only handles APPWIDGET_UPDATE actions
 * and delegates custom actions (ACTION_BUDGET_SET) to InternalBudgetSetterReceiver.
 */
class BudgetSetterWidgetProvider : AppWidgetProvider() {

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
            // Internal/custom actions are handled by InternalBudgetSetterReceiver,
            // which is not exported and cannot be triggered by other apps.
            return
        }
        super.onReceive(context, intent)
    }
}