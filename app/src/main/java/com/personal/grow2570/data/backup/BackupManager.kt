package com.personal.grow2570.data.backup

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupManager(
    private val db: GrowDatabase,
    private val prefs: AppPreferences
) {

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "GROW 2570")
        root.put("schemaVersion", 1)
        root.put("exportedAtMs", System.currentTimeMillis())

        // Settings
        val s = prefs.settings.value
        root.put(
            "settings",
            JSONObject().apply {
                put("dailyVariableBudgetBaht", s.dailyVariableBudgetBaht)
                put("monthlyTotalBudgetBaht", s.monthlyTotalBudgetBaht)
                put("dailyStepGoal", s.dailyStepGoal)
                put("eveningReminderEnabled", s.eveningReminderEnabled)
            }
        )

        // 1. Task Templates
        root.put(
            "taskTemplates",
            JSONArray().apply {
                db.taskDao().getAllTemplatesOnce().forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("tag", item.tag.name)
                            put("title", item.title)
                            put("minimumHint", item.minimumHint)
                            put("isRecurringDaily", item.isRecurringDaily)
                            put("specificDateIso", item.specificDateIso ?: JSONObject.NULL)
                            put("isActive", item.isActive)
                            put("sortOrder", item.sortOrder)
                        }
                    )
                }
            }
        )

        // 2. Daily Task Logs
        root.put(
            "dailyTaskLogs",
            JSONArray().apply {
                db.taskDao().getAllLogsOnce().forEach { log ->
                    put(
                        JSONObject().apply {
                            put("id", log.id)
                            put("dateIso", log.dateIso)
                            put("templateId", log.templateId)
                            put("tag", log.tag.name)
                            put("status", log.status.name)
                            put("note", log.note)
                            put("updatedAtMs", log.updatedAtMs)
                        }
                    )
                }
            }
        )

        // 3. Milestones
        root.put(
            "milestones",
            JSONArray().apply {
                db.taskDao().getAllMilestonesOnce().forEach { m ->
                    put(
                        JSONObject().apply {
                            put("id", m.id)
                            put("quarter", m.quarter)
                            put("tag", m.tag.name)
                            put("title", m.title)
                            put("targetCount", m.targetCount)
                            put("manualBonusCount", m.manualBonusCount)
                            put("autoCountFromTag", m.autoCountFromTag)
                        }
                    )
                }
            }
        )

        // 4. Weekly Reviews
        root.put(
            "weeklyReviews",
            JSONArray().apply {
                db.taskDao().getAllWeeklyReviewsOnce().forEach { r ->
                    put(
                        JSONObject().apply {
                            put("weekStartIso", r.weekStartIso)
                            put("wins", r.wins)
                            put("blockers", r.blockers)
                            put("nextFocus", r.nextFocus)
                            put("updatedAtMs", r.updatedAtMs)
                        }
                    )
                }
            }
        )

        // 5. Exercises & Routines & Sessions & Sets
        root.put(
            "exercises",
            JSONArray().apply {
                db.workoutDao().getAllExercisesOnce().forEach { ex ->
                    put(
                        JSONObject().apply {
                            put("id", ex.id)
                            put("name", ex.name)
                            put("muscleGroup", ex.muscleGroup)
                            put("type", ex.type.name)
                            put("defaultRestSec", ex.defaultRestSec)
                        }
                    )
                }
            }
        )

        root.put(
            "workoutRoutines",
            JSONArray().apply {
                db.workoutDao().getAllRoutinesOnce().forEach { rt ->
                    put(
                        JSONObject().apply {
                            put("id", rt.id)
                            put("name", rt.name)
                            put("subtitle", rt.subtitle)
                            put("exerciseIdsCsv", rt.exerciseIdsCsv)
                        }
                    )
                }
            }
        )

        root.put(
            "workoutSessions",
            JSONArray().apply {
                db.workoutDao().getAllSessionsOnce().forEach { ws ->
                    put(
                        JSONObject().apply {
                            put("id", ws.id)
                            put("dateIso", ws.dateIso)
                            put("title", ws.title)
                            put("startTimeMs", ws.startTimeMs)
                            put("endTimeMs", ws.endTimeMs ?: JSONObject.NULL)
                            put("totalVolumeKg", ws.totalVolumeKg)
                            put("durationMinutes", ws.durationMinutes)
                            put("note", ws.note)
                        }
                    )
                }
            }
        )

        root.put(
            "workoutSets",
            JSONArray().apply {
                db.workoutDao().getAllSetsOnce().forEach { st ->
                    put(
                        JSONObject().apply {
                            put("id", st.id)
                            put("sessionId", st.sessionId)
                            put("exerciseId", st.exerciseId)
                            put("exerciseName", st.exerciseName)
                            put("exerciseType", st.exerciseType.name)
                            put("setNumber", st.setNumber)
                            put("weightKg", st.weightKg)
                            put("reps", st.reps)
                            put("durationSec", st.durationSec)
                            put("distanceKm", st.distanceKm)
                            put("isCompleted", st.isCompleted)
                            put("isPr", st.isPr)
                            put("completedAtMs", st.completedAtMs ?: JSONObject.NULL)
                        }
                    )
                }
            }
        )

        // 6. Health Snapshots
        root.put(
            "healthSnapshots",
            JSONArray().apply {
                db.healthDao().getAllHealthOnce().forEach { h ->
                    put(
                        JSONObject().apply {
                            put("dateIso", h.dateIso)
                            put("steps", h.steps)
                            put("stepGoal", h.stepGoal)
                            put("sleepHours", h.sleepHours)
                            put("heartRateBpm", h.heartRateBpm)
                            put("weightKg", h.weightKg)
                            put("source", h.source)
                            put("syncedAtMs", h.syncedAtMs)
                        }
                    )
                }
            }
        )

        // 7. Transactions & Recurring Bills
        root.put(
            "transactions",
            JSONArray().apply {
                db.financeDao().getAllTransactionsOnce().forEach { tx ->
                    put(
                        JSONObject().apply {
                            put("id", tx.id)
                            put("dateIso", tx.dateIso)
                            put("timestampMs", tx.timestampMs)
                            put("type", tx.type.name)
                            put("amount", tx.amount)
                            put("category", tx.category.name)
                            put("note", tx.note)
                            put("recurringBillId", tx.recurringBillId ?: JSONObject.NULL)
                        }
                    )
                }
            }
        )

        root.put(
            "recurringBills",
            JSONArray().apply {
                db.financeDao().getAllRecurringBillsOnce().forEach { b ->
                    put(
                        JSONObject().apply {
                            put("id", b.id)
                            put("title", b.title)
                            put("amount", b.amount)
                            put("category", b.category.name)
                            put("cycle", b.cycle.name)
                            put("dueDayOfMonth", b.dueDayOfMonth)
                            put("dueMonthOfYear", b.dueMonthOfYear)
                            put("lastPaidPeriod", b.lastPaidPeriod)
                            put("isActive", b.isActive)
                        }
                    )
                }
            }
        )

        root.toString(2)
    }

    suspend fun importFullBackupJson(jsonText: String): Int = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonText)
        var importedRecords = 0

        root.optJSONObject("settings")?.let { s ->
            prefs.updateSettings(
                dailyVariableBudget = s.optDouble("dailyVariableBudgetBaht", 500.0),
                monthlyTotalBudget = s.optDouble("monthlyTotalBudgetBaht", 25000.0),
                stepGoal = s.optInt("dailyStepGoal", 8000),
                eveningReminder = s.optBoolean("eveningReminderEnabled", true)
            )
        }

        root.optJSONArray("taskTemplates")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                GoalTaskTemplateEntity(
                    id = o.getLong("id"),
                    tag = GoalTag.valueOf(o.getString("tag")),
                    title = o.getString("title"),
                    minimumHint = o.optString("minimumHint", ""),
                    isRecurringDaily = o.optBoolean("isRecurringDaily", true),
                    specificDateIso = if (o.isNull("specificDateIso")) null else o.optString("specificDateIso"),
                    isActive = o.optBoolean("isActive", true),
                    sortOrder = o.optInt("sortOrder", 0)
                )
            }
            db.taskDao().insertTemplates(list)
            importedRecords += list.size
        }

        root.optJSONArray("dailyTaskLogs")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DailyTaskLogEntity(
                    id = o.getLong("id"),
                    dateIso = o.getString("dateIso"),
                    templateId = o.getLong("templateId"),
                    tag = GoalTag.valueOf(o.getString("tag")),
                    status = CheckInStatus.valueOf(o.getString("status")),
                    note = o.optString("note", ""),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }
            db.taskDao().insertLogs(list)
            importedRecords += list.size
        }

        root.optJSONArray("milestones")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                QuarterlyMilestoneEntity(
                    id = o.getLong("id"),
                    quarter = o.getString("quarter"),
                    tag = GoalTag.valueOf(o.getString("tag")),
                    title = o.getString("title"),
                    targetCount = o.getInt("targetCount"),
                    manualBonusCount = o.optInt("manualBonusCount", 0),
                    autoCountFromTag = o.optBoolean("autoCountFromTag", true)
                )
            }
            db.taskDao().insertMilestones(list)
            importedRecords += list.size
        }

        root.optJSONArray("weeklyReviews")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WeeklyReviewEntity(
                    weekStartIso = o.getString("weekStartIso"),
                    wins = o.optString("wins", ""),
                    blockers = o.optString("blockers", ""),
                    nextFocus = o.optString("nextFocus", ""),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }
            db.taskDao().insertWeeklyReviews(list)
            importedRecords += list.size
        }

        root.optJSONArray("exercises")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ExerciseEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    muscleGroup = o.getString("muscleGroup"),
                    type = ExerciseType.valueOf(o.getString("type")),
                    defaultRestSec = o.optInt("defaultRestSec", 90)
                )
            }
            db.workoutDao().insertExercises(list)
            importedRecords += list.size
        }

        root.optJSONArray("workoutRoutines")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WorkoutRoutineEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    subtitle = o.optString("subtitle", ""),
                    exerciseIdsCsv = o.getString("exerciseIdsCsv")
                )
            }
            db.workoutDao().insertRoutines(list)
            importedRecords += list.size
        }

        root.optJSONArray("workoutSessions")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WorkoutSessionEntity(
                    id = o.getLong("id"),
                    dateIso = o.getString("dateIso"),
                    title = o.getString("title"),
                    startTimeMs = o.getLong("startTimeMs"),
                    endTimeMs = if (o.isNull("endTimeMs")) null else o.getLong("endTimeMs"),
                    totalVolumeKg = o.optDouble("totalVolumeKg", 0.0),
                    durationMinutes = o.optInt("durationMinutes", 0),
                    note = o.optString("note", "")
                )
            }
            db.workoutDao().insertSessions(list)
            importedRecords += list.size
        }

        root.optJSONArray("workoutSets")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WorkoutSetEntity(
                    id = o.getLong("id"),
                    sessionId = o.getLong("sessionId"),
                    exerciseId = o.getLong("exerciseId"),
                    exerciseName = o.getString("exerciseName"),
                    exerciseType = ExerciseType.valueOf(o.getString("exerciseType")),
                    setNumber = o.getInt("setNumber"),
                    weightKg = o.optDouble("weightKg", 0.0),
                    reps = o.optInt("reps", 0),
                    durationSec = o.optInt("durationSec", 0),
                    distanceKm = o.optDouble("distanceKm", 0.0),
                    isCompleted = o.optBoolean("isCompleted", false),
                    isPr = o.optBoolean("isPr", false),
                    completedAtMs = if (o.isNull("completedAtMs")) null else o.getLong("completedAtMs")
                )
            }
            db.workoutDao().insertSets(list)
            importedRecords += list.size
        }

        root.optJSONArray("healthSnapshots")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HealthSnapshotEntity(
                    dateIso = o.getString("dateIso"),
                    steps = o.optInt("steps", 0),
                    stepGoal = o.optInt("stepGoal", 8000),
                    sleepHours = o.optDouble("sleepHours", 0.0),
                    heartRateBpm = o.optInt("heartRateBpm", 0),
                    weightKg = o.optDouble("weightKg", 0.0),
                    source = o.optString("source", "Manual"),
                    syncedAtMs = o.optLong("syncedAtMs", System.currentTimeMillis())
                )
            }
            db.healthDao().insertHealthList(list)
            importedRecords += list.size
        }

        root.optJSONArray("transactions")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                TransactionEntity(
                    id = o.getLong("id"),
                    dateIso = o.getString("dateIso"),
                    timestampMs = o.getLong("timestampMs"),
                    type = TransactionType.valueOf(o.getString("type")),
                    amount = o.getDouble("amount"),
                    category = ExpenseCategory.valueOf(o.getString("category")),
                    note = o.optString("note", ""),
                    recurringBillId = if (o.isNull("recurringBillId")) null else o.getLong("recurringBillId")
                )
            }
            db.financeDao().insertTransactions(list)
            importedRecords += list.size
        }

        root.optJSONArray("recurringBills")?.let { arr ->
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RecurringBillEntity(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    amount = o.getDouble("amount"),
                    category = ExpenseCategory.valueOf(o.getString("category")),
                    cycle = BillingCycle.valueOf(o.getString("cycle")),
                    dueDayOfMonth = o.getInt("dueDayOfMonth"),
                    dueMonthOfYear = o.optInt("dueMonthOfYear", 1),
                    lastPaidPeriod = o.optString("lastPaidPeriod", ""),
                    isActive = o.optBoolean("isActive", true)
                )
            }
            db.financeDao().insertRecurringBills(list)
            importedRecords += list.size
        }

        importedRecords
    }

    suspend fun exportTransactionsCsv(): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        // UTF-8 BOM for Microsoft Excel Thai compatibility
        sb.append('\uFEFF')
        sb.appendLine("Date,Type,CategoryTag,CategoryName,AmountBaht,Note")
        db.financeDao().getAllTransactionsOnce().forEach { tx ->
            val safeNote = tx.note.replace("\"", "\"\"")
            sb.appendLine(
                "${tx.dateIso},${tx.type.name},${tx.category.tagLabel},${tx.category.thaiLabel},${tx.amount},\"$safeNote\""
            )
        }
        sb.toString()
    }
}

