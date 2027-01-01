package com.personal.grow2570.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        """
        SELECT * FROM goal_task_templates
        WHERE isActive = 1 AND (isRecurringDaily = 1 OR specificDateIso = :dateIso)
        ORDER BY sortOrder ASC, id ASC
        """
    )
    fun observeTemplatesForDate(dateIso: String): Flow<List<GoalTaskTemplateEntity>>

    @Query("SELECT * FROM goal_task_templates ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTemplatesOnce(): List<GoalTaskTemplateEntity>

    @Query("SELECT COUNT(*) FROM goal_task_templates")
    suspend fun countTemplates(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: GoalTaskTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<GoalTaskTemplateEntity>)

    @Delete
    suspend fun deleteTemplate(template: GoalTaskTemplateEntity)

    @Query("SELECT * FROM daily_task_logs WHERE dateIso = :dateIso")
    fun observeLogsForDate(dateIso: String): Flow<List<DailyTaskLogEntity>>

    @Query("SELECT * FROM daily_task_logs WHERE dateIso = :dateIso")
    suspend fun getLogsForDateOnce(dateIso: String): List<DailyTaskLogEntity>

    @Query("SELECT * FROM daily_task_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeLogsBetween(startIso: String, endIso: String): Flow<List<DailyTaskLogEntity>>

    @Query("SELECT * FROM daily_task_logs ORDER BY dateIso ASC")
    suspend fun getAllLogsOnce(): List<DailyTaskLogEntity>

    @Query("SELECT * FROM daily_task_logs WHERE dateIso = :dateIso AND templateId = :templateId LIMIT 1")
    suspend fun getLogByDateAndTemplate(dateIso: String, templateId: Long): DailyTaskLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: DailyTaskLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<DailyTaskLogEntity>)

    @Query("SELECT * FROM quarterly_milestones ORDER BY id ASC")
    fun observeMilestones(): Flow<List<QuarterlyMilestoneEntity>>

    @Query("SELECT * FROM quarterly_milestones ORDER BY id ASC")
    suspend fun getAllMilestonesOnce(): List<QuarterlyMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: QuarterlyMilestoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestones(milestones: List<QuarterlyMilestoneEntity>)

    @Delete
    suspend fun deleteMilestone(milestone: QuarterlyMilestoneEntity)

    @Query("SELECT * FROM weekly_reviews WHERE weekStartIso = :weekStartIso LIMIT 1")
    fun observeWeeklyReview(weekStartIso: String): Flow<WeeklyReviewEntity?>

    @Query("SELECT * FROM weekly_reviews ORDER BY weekStartIso DESC")
    suspend fun getAllWeeklyReviewsOnce(): List<WeeklyReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeeklyReview(review: WeeklyReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeklyReviews(reviews: List<WeeklyReviewEntity>)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM exercises ORDER BY muscleGroup ASC, name ASC")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY id ASC")
    suspend fun getAllExercisesOnce(): List<ExerciseEntity>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun countExercises(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>): List<Long>

    @Query("SELECT * FROM workout_routines ORDER BY id ASC")
    fun observeRoutines(): Flow<List<WorkoutRoutineEntity>>

    @Query("SELECT * FROM workout_routines ORDER BY id ASC")
    suspend fun getAllRoutinesOnce(): List<WorkoutRoutineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: WorkoutRoutineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(routines: List<WorkoutRoutineEntity>)

    @Query("SELECT * FROM workout_sessions WHERE endTimeMs IS NULL ORDER BY startTimeMs DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE endTimeMs IS NOT NULL ORDER BY startTimeMs DESC")
    fun observeCompletedSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY startTimeMs ASC")
    suspend fun getAllSessionsOnce(): List<WorkoutSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSessionEntity>)

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY id ASC")
    fun observeSetsForSession(sessionId: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getSetsForSessionOnce(sessionId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets ORDER BY id ASC")
    suspend fun getAllSetsOnce(): List<WorkoutSetEntity>

    @Query(
        """
        SELECT * FROM workout_sets
        WHERE exerciseId = :exerciseId AND isCompleted = 1 AND sessionId != :excludeSessionId
        ORDER BY completedAtMs DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLastCompletedSetForExercise(
        exerciseId: Long,
        excludeSessionId: Long
    ): WorkoutSetEntity?

    @Query(
        """
        SELECT MAX(weightKg) FROM workout_sets
        WHERE exerciseId = :exerciseId AND isCompleted = 1 AND sessionId != :excludeSessionId
        """
    )
    suspend fun getMaxHistoricalWeight(exerciseId: Long, excludeSessionId: Long): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSet(workoutSet: WorkoutSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Delete
    suspend fun deleteSet(workoutSet: WorkoutSetEntity)
}

@Dao
interface HealthDao {
    @Query("SELECT * FROM health_snapshots WHERE dateIso = :dateIso LIMIT 1")
    fun observeHealthForDate(dateIso: String): Flow<HealthSnapshotEntity?>

    @Query("SELECT * FROM health_snapshots WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getHealthForDateOnce(dateIso: String): HealthSnapshotEntity?

    @Query("SELECT * FROM health_snapshots ORDER BY dateIso DESC LIMIT 30")
    fun observeRecentHealth(): Flow<List<HealthSnapshotEntity>>

    @Query("SELECT * FROM health_snapshots ORDER BY dateIso ASC")
    suspend fun getAllHealthOnce(): List<HealthSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHealth(snapshot: HealthSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthList(snapshots: List<HealthSnapshotEntity>)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM transactions WHERE dateIso = :dateIso ORDER BY timestampMs DESC")
    fun observeTransactionsForDate(dateIso: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC, timestampMs DESC")
    fun observeTransactionsBetween(startIso: String, endIso: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestampMs DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE dateIso = :dateIso")
    suspend fun countTransactionsForDate(dateIso: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<TransactionEntity>)

    @Delete
    suspend fun deleteTransaction(tx: TransactionEntity)

    @Query("SELECT * FROM recurring_bills WHERE isActive = 1 ORDER BY dueDayOfMonth ASC")
    fun observeRecurringBills(): Flow<List<RecurringBillEntity>>

    @Query("SELECT * FROM recurring_bills ORDER BY dueDayOfMonth ASC")
    suspend fun getAllRecurringBillsOnce(): List<RecurringBillEntity>

    @Query("SELECT COUNT(*) FROM recurring_bills")
    suspend fun countRecurringBills(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringBill(bill: RecurringBillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringBills(bills: List<RecurringBillEntity>)

    @Delete
    suspend fun deleteRecurringBill(bill: RecurringBillEntity)
}

