package com.personal.grow2570.data.repository

import com.personal.grow2570.data.backup.BackupManager
import com.personal.grow2570.data.calendar.CalendarRepository
import com.personal.grow2570.data.health.HealthConnectManager
import com.personal.grow2570.data.health.HealthSdkState
import com.personal.grow2570.data.local.BillingCycle
import com.personal.grow2570.data.local.CheckInStatus
import com.personal.grow2570.data.local.DailyTaskLogEntity
import com.personal.grow2570.data.local.ExerciseEntity
import com.personal.grow2570.data.local.ExerciseType
import com.personal.grow2570.data.local.ExpenseCategory
import com.personal.grow2570.data.local.GoalTag
import com.personal.grow2570.data.local.GoalTaskTemplateEntity
import com.personal.grow2570.data.local.GrowDatabase
import com.personal.grow2570.data.local.HealthSnapshotEntity
import com.personal.grow2570.data.local.QuarterlyMilestoneEntity
import com.personal.grow2570.data.local.RecurringBillEntity
import com.personal.grow2570.data.local.TransactionEntity
import com.personal.grow2570.data.local.TransactionType
import com.personal.grow2570.data.local.WeeklyReviewEntity
import com.personal.grow2570.data.local.WorkoutRoutineEntity
import com.personal.grow2570.data.local.WorkoutSessionEntity
import com.personal.grow2570.data.local.WorkoutSetEntity
import com.personal.grow2570.data.preferences.AppPreferences
import com.personal.grow2570.domain.model.PreviousExerciseHint
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

class GrowRepository(
    val db: GrowDatabase,
    val prefs: AppPreferences,
    val healthManager: HealthConnectManager,
    val calendarRepository: CalendarRepository,
    val backupManager: BackupManager
) {
    val taskDao = db.taskDao()
    val workoutDao = db.workoutDao()
    val healthDao = db.healthDao()
    val financeDao = db.financeDao()

    suspend fun ensureInitialSeed() {
        if (prefs.isInitialSeeded && taskDao.countTemplates() > 0) return

        // 1. Seed Default 4 Core Daily Goal Templates (matching GROW 2570 Mockup)
        if (taskDao.countTemplates() == 0) {
            val defaultTemplates = listOf(
                GoalTaskTemplateEntity(
                    tag = GoalTag.DEVOPS,
                    title = "ทบทวน K8s & Prometheus",
                    minimumHint = "ขั้นต่ำ: อ่าน Docs / สรุปคำสั่ง 10 นาที",
                    isRecurringDaily = true,
                    sortOrder = 1
                ),
                GoalTaskTemplateEntity(
                    tag = GoalTag.ENGLISH,
                    title = "ฟัง Tech Podcast 15 นาที",
                    minimumHint = "ขั้นต่ำ: ฟังหรือจดศัพท์ 5 นาที",
                    isRecurringDaily = true,
                    sortOrder = 2
                ),
                GoalTaskTemplateEntity(
                    tag = GoalTag.COMMUNICATION,
                    title = "ซ้อมอัปเดตงานแบบกระชับ 3 ข้อ",
                    minimumHint = "ขั้นต่ำ: จด Bullet สรุปงานวันนี้",
                    isRecurringDaily = true,
                    sortOrder = 3
                ),
                GoalTaskTemplateEntity(
                    tag = GoalTag.WORKOUT,
                    title = "เวทเทรนนิ่ง Upper Body (30-45 นาที)",
                    minimumHint = "ขั้นต่ำ: ยืดเหยียด / เดินครบเป้าก้าวเดิน",
                    isRecurringDaily = true,
                    sortOrder = 4
                )
            )
            taskDao.insertTemplates(defaultTemplates)

            // Seed Q1/2570 Milestones
            taskDao.insertMilestones(
                listOf(
                    QuarterlyMilestoneEntity(
                        quarter = "Q1/2570",
                        tag = GoalTag.DEVOPS,
                        title = "ทำ Lab Kubernetes, Prometheus & CI/CD สะสมครบ 60 วัน",
                        targetCount = 60
                    ),
                    QuarterlyMilestoneEntity(
                        quarter = "Q1/2570",
                        tag = GoalTag.ENGLISH,
                        title = "ฝึกฟัง Tech Podcast / Shadowing ภาษาอังกฤษ 75 วัน",
                        targetCount = 75
                    ),
                    QuarterlyMilestoneEntity(
                        quarter = "Q1/2570",
                        tag = GoalTag.COMMUNICATION,
                        title = "ซ้อมสรุปงานแบบ Structured Update ครบ 60 ครั้ง",
                        targetCount = 60
                    ),
                    QuarterlyMilestoneEntity(
                        quarter = "Q1/2570",
                        tag = GoalTag.WORKOUT,
                        title = "ออกกำลังกายเวทเทรนนิ่ง + คาร์ดิโอครบ 45 ครั้งในไตรมาส",
                        targetCount = 45
                    )
                )
            )
        }

        // 2. Seed Exercise Library & 1-Tap Workout Routines
        if (workoutDao.countExercises() == 0) {
            val ids = workoutDao.insertExercises(
                listOf(
                    ExerciseEntity(
                        name = "Barbell / Dumbbell Bench Press",
                        muscleGroup = "อก (Chest)",
                        type = ExerciseType.WEIGHT_REPS,
                        defaultRestSec = 90
                    ),
                    ExerciseEntity(
                        name = "Lat Pulldown",
                        muscleGroup = "หลัง (Back)",
                        type = ExerciseType.WEIGHT_REPS,
                        defaultRestSec = 90
                    ),
                    ExerciseEntity(
                        name = "Seated Dumbbell Shoulder Press",
                        muscleGroup = "ไหล่ (Shoulders)",
                        type = ExerciseType.WEIGHT_REPS,
                        defaultRestSec = 90
                    ),
                    ExerciseEntity(
                        name = "Seated Cable Row",
                        muscleGroup = "หลัง (Back)",
                        type = ExerciseType.WEIGHT_REPS,
                        defaultRestSec = 75
                    ),
                    ExerciseEntity(
                        name = "Goblet / Barbell Squat",
                        muscleGroup = "ขา (Legs)",
                        type = ExerciseType.WEIGHT_REPS,
                        defaultRestSec = 120
                    ),
                    ExerciseEntity(
                        name = "Romanian Deadlift (RDL)",
                        muscleGroup = "ขาหลัง (Hamstrings)",
                        type = ExerciseType.WEIGHT_REPS,
                        defaultRestSec = 120
                    ),
                    ExerciseEntity(
                        name = "เดินชัน / วิ่งลู่ (Zone 2 Cardio)",
                        muscleGroup = "คาร์ดิโอ (Cardio)",
                        type = ExerciseType.TIME_DISTANCE,
                        defaultRestSec = 60
                    ),
                    ExerciseEntity(
                        name = "Plank Core Hold",
                        muscleGroup = "แกนกลาง (Core)",
                        type = ExerciseType.TIME_DISTANCE,
                        defaultRestSec = 60
                    )
                )
            )
            if (ids.size >= 8) {
                workoutDao.insertRoutines(
                    listOf(
                        WorkoutRoutineEntity(
                            name = "Upper Body A (อก • หลัง • ไหล่)",
                            subtitle = "4 ท่าหลัก • ประมาณ 40 นาที",
                            exerciseIdsCsv = "${ids[0]},${ids[1]},${ids[2]},${ids[3]}"
                        ),
                        WorkoutRoutineEntity(
                            name = "Lower Body & Core (ขา • แกนกลาง)",
                            subtitle = "3 ท่าหลัก • ประมาณ 35 นาที",
                            exerciseIdsCsv = "${ids[4]},${ids[5]},${ids[7]}"
                        ),
                        WorkoutRoutineEntity(
                            name = "Cardio Zone 2 & Mobility",
                            subtitle = "เผาผลาญไขมัน + แกนกลาง • 30 นาที",
                            exerciseIdsCsv = "${ids[6]},${ids[7]}"
                        )
                    )
                )
            }
        }

        // 3. Seed Sample Recurring Bills
        if (financeDao.countRecurringBills() == 0) {
            financeDao.insertRecurringBills(
                listOf(
                    RecurringBillEntity(
                        title = "ค่าอินเทอร์เน็ตบ้าน & มือถือ",
                        amount = 699.0,
                        category = ExpenseCategory.UTILITIES,
                        cycle = BillingCycle.MONTHLY,
                        dueDayOfMonth = 15
                    ),
                    RecurringBillEntity(
                        title = "Cloud / AI Dev Subscription",
                        amount = 720.0,
                        category = ExpenseCategory.LEARNING,
                        cycle = BillingCycle.MONTHLY,
                        dueDayOfMonth = 5
                    ),
                    RecurringBillEntity(
                        title = "ประกันรถยนต์ & ภาษีประจำปี",
                        amount = 14500.0,
                        category = ExpenseCategory.CAR,
                        cycle = BillingCycle.YEARLY,
                        dueDayOfMonth = 20,
                        dueMonthOfYear = 6
                    )
                )
            )
        }

        prefs.isInitialSeeded = true
    }

    suspend fun setTaskCheckIn(
        dateIso: String,
        template: GoalTaskTemplateEntity,
        status: CheckInStatus,
        note: String? = null
    ) {
        val existing = taskDao.getLogByDateAndTemplate(dateIso, template.id)
        val mergedNote = note ?: existing?.note.orEmpty()
        taskDao.upsertLog(
            DailyTaskLogEntity(
                id = existing?.id ?: 0,
                dateIso = dateIso,
                templateId = template.id,
                tag = template.tag,
                status = status,
                note = mergedNote,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun syncHealthConnectForToday(): HealthSdkState {
        val state = healthManager.getConnectionState()
        val today = LocalDate.now()
        val existing = healthDao.getHealthForDateOnce(today.toString())
        val stepGoal = prefs.settings.value.dailyStepGoal

        if (state == HealthSdkState.CONNECTED) {
            val fresh = healthManager.readTodaySnapshot(
                date = today,
                stepGoal = stepGoal,
                fallbackExisting = existing
            )
            if (fresh != null) {
                healthDao.upsertHealth(fresh)
            }
        } else if (existing == null) {
            healthDao.upsertHealth(
                HealthSnapshotEntity(
                    dateIso = today.toString(),
                    steps = 0,
                    stepGoal = stepGoal,
                    sleepHours = 0.0,
                    heartRateBpm = 0,
                    weightKg = 0.0,
                    source = "Manual"
                )
            )
        }
        return state
    }

    suspend fun saveManualHealthSnapshot(
        dateIso: String,
        steps: Int,
        sleepHours: Double,
        heartRateBpm: Int,
        weightKg: Double
    ) {
        val stepGoal = prefs.settings.value.dailyStepGoal
        healthDao.upsertHealth(
            HealthSnapshotEntity(
                dateIso = dateIso,
                steps = steps.coerceAtLeast(0),
                stepGoal = stepGoal,
                sleepHours = sleepHours.coerceIn(0.0, 24.0),
                heartRateBpm = heartRateBpm.coerceIn(0, 240),
                weightKg = weightKg.coerceIn(0.0, 300.0),
                source = "Manual",
                syncedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun getPreviousHintForExercise(
        exerciseId: Long,
        currentSessionId: Long
    ): PreviousExerciseHint? {
        val lastSet = workoutDao.getLastCompletedSetForExercise(exerciseId, currentSessionId)
            ?: return null
        val maxWeight = workoutDao.getMaxHistoricalWeight(exerciseId, currentSessionId) ?: 0.0
        val summary = when (lastSet.exerciseType) {
            ExerciseType.WEIGHT_REPS -> "${formatCleanNumber(lastSet.weightKg)} kg × ${lastSet.reps}"
            ExerciseType.TIME_DISTANCE -> {
                val mins = (lastSet.durationSec / 60.0 * 10.0).roundToInt() / 10.0
                "${formatCleanNumber(mins)} นาที • ${formatCleanNumber(lastSet.distanceKm)} km"
            }
        }
        return PreviousExerciseHint(
            exerciseId = exerciseId,
            summaryText = summary,
            lastWeightKg = lastSet.weightKg,
            lastReps = lastSet.reps,
            maxHistoricalWeightKg = maxWeight
        )
    }

    /**
     * Cross-Module Auto-Sync:
     * When a workout session is finished:
     * 1. Computes totalVolumeKg & durationMinutes
     * 2. Marks today's #Workout check-in task as DONE automatically!
     * 3. Writes ExerciseSessionRecord back to Health Connect (if granted)
     */
    suspend fun finishWorkoutSession(session: WorkoutSessionEntity, note: String = "") {
        val sets = workoutDao.getSetsForSessionOnce(session.id)
        val completedSets = sets.filter { it.isCompleted }
        val totalVolume = completedSets.sumOf { set ->
            if (set.exerciseType == ExerciseType.WEIGHT_REPS) set.weightKg * set.reps else 0.0
        }
        val endMs = System.currentTimeMillis()
        val durationMin = ((endMs - session.startTimeMs) / 60_000L).toInt().coerceAtLeast(1)

        val finished = session.copy(
            endTimeMs = endMs,
            totalVolumeKg = totalVolume,
            durationMinutes = durationMin,
            note = note.ifBlank { session.note }
        )
        workoutDao.updateSession(finished)

        // Auto check-in today's #Workout goal task as DONE
        val todayIso = session.dateIso
        val workoutTemplates = taskDao.getAllTemplatesOnce()
            .filter { it.isActive && it.tag == GoalTag.WORKOUT }
        workoutTemplates.forEach { tmpl ->
            val autoNote = "ซิงก์อัตโนมัติจาก ${session.title} (${durationMin} นาที • Vol ${formatCleanNumber(totalVolume)} kg)"
            setTaskCheckIn(
                dateIso = todayIso,
                template = tmpl,
                status = CheckInStatus.DONE,
                note = autoNote
            )
        }

        // Optional write-back to Health Connect
        healthManager.writeWorkoutSession(
            title = session.title,
            startTimeMs = session.startTimeMs,
            endTimeMs = endMs,
            notes = "Total Volume: ${formatCleanNumber(totalVolume)} kg (${completedSets.size} sets)"
        )
    }

    suspend fun markRecurringBillPaid(bill: RecurringBillEntity, date: LocalDate = LocalDate.now()) {
        val periodKey = if (bill.cycle == BillingCycle.MONTHLY) {
            YearMonth.from(date).toString() // e.g. "2027-01"
        } else {
            date.year.toString() // e.g. "2027"
        }

        financeDao.insertTransaction(
            TransactionEntity(
                dateIso = date.toString(),
                timestampMs = System.currentTimeMillis(),
                type = TransactionType.EXPENSE,
                amount = bill.amount,
                category = bill.category,
                note = "บิลประจำ: ${bill.title}",
                recurringBillId = bill.id
            )
        )
        financeDao.upsertRecurringBill(bill.copy(lastPaidPeriod = periodKey))
    }

    suspend fun saveWeeklyReview(weekStartIso: String, wins: String, blockers: String, nextFocus: String) {
        taskDao.upsertWeeklyReview(
            WeeklyReviewEntity(
                weekStartIso = weekStartIso,
                wins = wins.trim(),
                blockers = blockers.trim(),
                nextFocus = nextFocus.trim(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    companion object {
        fun formatCleanNumber(value: Double): String {
            return if (value % 1.0 == 0.0) {
                value.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.1f", value)
            }
        }
    }
}

