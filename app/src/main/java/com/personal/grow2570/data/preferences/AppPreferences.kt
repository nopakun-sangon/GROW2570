package com.personal.grow2570.data.preferences

import android.content.Context
import com.personal.grow2570.domain.model.BudgetSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("grow_2570_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<BudgetSettings> = _settings.asStateFlow()

    private fun readSettings(): BudgetSettings {
        return BudgetSettings(
            dailyVariableBudgetBaht = prefs.getFloat(KEY_DAILY_BUDGET, 500f).toDouble(),
            monthlyTotalBudgetBaht = prefs.getFloat(KEY_MONTHLY_BUDGET, 25000f).toDouble(),
            dailyStepGoal = prefs.getInt(KEY_STEP_GOAL, 8000),
            eveningReminderEnabled = prefs.getBoolean(KEY_EVENING_REMINDER, true)
        )
    }

    fun updateSettings(
        dailyVariableBudget: Double,
        monthlyTotalBudget: Double,
        stepGoal: Int,
        eveningReminder: Boolean
    ) {
        prefs.edit()
            .putFloat(KEY_DAILY_BUDGET, dailyVariableBudget.toFloat())
            .putFloat(KEY_MONTHLY_BUDGET, monthlyTotalBudget.toFloat())
            .putInt(KEY_STEP_GOAL, stepGoal)
            .putBoolean(KEY_EVENING_REMINDER, eveningReminder)
            .apply()
        _settings.value = readSettings()
    }

    var isInitialSeeded: Boolean
        get() = prefs.getBoolean(KEY_SEEDED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SEEDED, value).apply()
        }

    companion object {
        private const val KEY_DAILY_BUDGET = "daily_variable_budget"
        private const val KEY_MONTHLY_BUDGET = "monthly_total_budget"
        private const val KEY_STEP_GOAL = "daily_step_goal"
        private const val KEY_EVENING_REMINDER = "evening_reminder_enabled"
        private const val KEY_SEEDED = "initial_seeded_v1"
    }
}

