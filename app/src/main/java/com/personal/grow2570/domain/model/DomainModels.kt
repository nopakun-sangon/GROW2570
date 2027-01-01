package com.personal.grow2570.domain.model

import com.personal.grow2570.data.local.CheckInStatus
import com.personal.grow2570.data.local.ExerciseType
import com.personal.grow2570.data.local.GoalTag
import com.personal.grow2570.data.local.GoalTaskTemplateEntity
import com.personal.grow2570.data.local.WorkoutSetEntity

data class TodayTaskItem(
    val template: GoalTaskTemplateEntity,
    val status: CheckInStatus,
    val note: String
)

data class DeviceCalendarEvent(
    val id: Long,
    val title: String,
    val location: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val allDay: Boolean,
    val categoryHint: CalendarDotCategory
)

enum class CalendarDotCategory {
    WORKOUT,
    TASK_WORK,
    BILL
}

data class PreviousExerciseHint(
    val exerciseId: Long,
    val summaryText: String,
    val lastWeightKg: Double,
    val lastReps: Int,
    val maxHistoricalWeightKg: Double
)

data class ActiveExerciseGroup(
    val exerciseId: Long,
    val exerciseName: String,
    val exerciseType: ExerciseType,
    val defaultRestSec: Int,
    val previousHint: PreviousExerciseHint?,
    val sets: List<WorkoutSetEntity>
)

data class TagStreakSummary(
    val tag: GoalTag,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val totalDoneCount: Int,
    val totalMinimumCount: Int,
    val weeklyCompletionPct: Int
)

data class HeatmapDayCell(
    val dateIso: String,
    val completedCount: Int, // 0..4+
    val intensityLevel: Int  // 0..4
)

data class MilestoneProgressItem(
    val id: Long,
    val quarter: String,
    val tag: GoalTag,
    val title: String,
    val currentCount: Int,
    val targetCount: Int,
    val progressFraction: Float
)

data class BudgetSettings(
    val dailyVariableBudgetBaht: Double = 500.0,
    val monthlyTotalBudgetBaht: Double = 25000.0,
    val dailyStepGoal: Int = 8000,
    val eveningReminderEnabled: Boolean = true
)

