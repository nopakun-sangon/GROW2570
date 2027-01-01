package com.personal.grow2570.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// ============================================================================
// 1. Enums (Shared across Modules)
// ============================================================================

enum class GoalTag(
    val displayTag: String,
    val thaiLabel: String
) {
    DEVOPS("#DevOps", "DevOps & Cloud"),
    ENGLISH("#English", "ภาษาอังกฤษ"),
    COMMUNICATION("#Communication", "การสื่อสาร"),
    WORKOUT("#Workout", "ออกกำลังกาย")
}

enum class CheckInStatus(
    val shortLabel: String,
    val thaiLabel: String
) {
    PENDING("Pending", "รอเช็กอิน"),
    DONE("Done", "สำเร็จ (Done)"),
    MINIMUM("Min", "ขั้นต่ำ (Min)"),
    SKIP("Skip", "ข้าม (Skip)")
}

enum class ExerciseType(val thaiLabel: String) {
    WEIGHT_REPS("น้ำหนัก × จำนวนครั้ง (kg × reps)"),
    TIME_DISTANCE("เวลา / ระยะทาง (นาที / km)")
}

enum class TransactionType(val thaiLabel: String) {
    EXPENSE("รายจ่าย"),
    INCOME("รายรับ")
}

enum class ExpenseCategory(
    val tagLabel: String,
    val thaiLabel: String,
    val isDailyVariable: Boolean
) {
    FOOD("#Food", "อาหาร & กาแฟ", true),
    TRANSPORT("#Transport", "เดินทาง", true),
    CAR("#Car", "รถยนต์ & น้ำมัน", false),
    UTILITIES("#Utilities", "น้ำ/ไฟ/อินเทอร์เน็ต", false),
    LEARNING("#Learning", "หนังสือ & คอร์สเรียน", false),
    INCOME("#Income", "รายรับทั่วไป", false)
}

enum class BillingCycle(val thaiLabel: String) {
    MONTHLY("รายเดือน"),
    YEARLY("รายปี")
}

// ============================================================================
// 2. Module 1: Daily Goals, Task Check-ins, Quarterly Milestones & Weekly Review
// ============================================================================

@Entity(tableName = "goal_task_templates")
data class GoalTaskTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tag: GoalTag,
    val title: String,
    val minimumHint: String = "",
    val isRecurringDaily: Boolean = true,
    val specificDateIso: String? = null,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "daily_task_logs",
    indices = [
        Index(value = ["dateIso", "templateId"], unique = true),
        Index(value = ["dateIso"]),
        Index(value = ["tag"])
    ]
)
data class DailyTaskLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val templateId: Long,
    val tag: GoalTag,
    val status: CheckInStatus = CheckInStatus.PENDING,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "quarterly_milestones")
data class QuarterlyMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quarter: String, // e.g., "Q1/2570"
    val tag: GoalTag,
    val title: String,
    val targetCount: Int,
    val manualBonusCount: Int = 0,
    val autoCountFromTag: Boolean = true
)

@Entity(tableName = "weekly_reviews")
data class WeeklyReviewEntity(
    @PrimaryKey val weekStartIso: String,
    val wins: String,
    val blockers: String,
    val nextFocus: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

// ============================================================================
// 3. Module 2: Workout Library, Routines, Sessions & Sets
// ============================================================================

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: String,
    val type: ExerciseType,
    val defaultRestSec: Int = 90
)

@Entity(tableName = "workout_routines")
data class WorkoutRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subtitle: String,
    val exerciseIdsCsv: String
)

@Entity(
    tableName = "workout_sessions",
    indices = [Index(value = ["dateIso"])]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long? = null,
    val totalVolumeKg: Double = 0.0,
    val durationMinutes: Int = 0,
    val note: String = ""
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["exerciseId"])
    ]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val exerciseType: ExerciseType,
    val setNumber: Int,
    val weightKg: Double = 0.0,
    val reps: Int = 0,
    val durationSec: Int = 0,
    val distanceKm: Double = 0.0,
    val isCompleted: Boolean = false,
    val isPr: Boolean = false,
    val completedAtMs: Long? = null
)

// ============================================================================
// 4. Module 3: Health Connect Daily Snapshot (Offline Cache + Manual Fallback)
// ============================================================================

@Entity(tableName = "health_snapshots")
data class HealthSnapshotEntity(
    @PrimaryKey val dateIso: String,
    val steps: Int = 0,
    val stepGoal: Int = 8000,
    val sleepHours: Double = 0.0,
    val heartRateBpm: Int = 0,
    val weightKg: Double = 0.0,
    val source: String = "Manual",
    val syncedAtMs: Long = System.currentTimeMillis()
)

// ============================================================================
// 5. Module 4: Expense Tracker & Recurring Bills
// ============================================================================

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["dateIso"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val type: TransactionType,
    val amount: Double,
    val category: ExpenseCategory,
    val note: String,
    val recurringBillId: Long? = null
)

@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val category: ExpenseCategory,
    val cycle: BillingCycle,
    val dueDayOfMonth: Int,
    val dueMonthOfYear: Int = 1,
    val lastPaidPeriod: String = "",
    val isActive: Boolean = true
)

