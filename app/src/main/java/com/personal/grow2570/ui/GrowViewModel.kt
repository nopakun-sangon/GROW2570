package com.personal.grow2570.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.personal.grow2570.data.repository.GrowRepository
import com.personal.grow2570.domain.model.ActiveExerciseGroup
import com.personal.grow2570.domain.model.BudgetSettings
import com.personal.grow2570.domain.model.CalendarDotCategory
import com.personal.grow2570.domain.model.DeviceCalendarEvent
import com.personal.grow2570.domain.model.HeatmapDayCell
import com.personal.grow2570.domain.model.MilestoneProgressItem
import com.personal.grow2570.domain.model.TagStreakSummary
import com.personal.grow2570.domain.model.TodayTaskItem
import com.personal.grow2570.worker.EveningReminderWorker
import com.personal.grow2570.worker.GrowNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class RestTimerState(
    val isRunning: Boolean = false,
    val remainingSec: Int = 0,
    val totalSec: Int = 90,
    val targetEndEpochMs: Long = 0L,
    val label: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class GrowViewModel(application: Application) : AndroidViewModel(application) {

    private val db = GrowDatabase.getInstance(application)
    private val prefs = AppPreferences(application)
    val healthManager = HealthConnectManager(application)
    private val calendarRepo = CalendarRepository(application)
    private val backupManager = BackupManager(db, prefs)

    val repository = GrowRepository(
        db = db,
        prefs = prefs,
        healthManager = healthManager,
        calendarRepository = calendarRepo,
        backupManager = backupManager
    )

    val todayDate: LocalDate = LocalDate.now()
    val todayIso: String = todayDate.toString()
    val currentWeekStartIso: String = todayDate
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .toString()

    // Status Toast / Banner
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    // Budget & App Settings
    val budgetSettings: StateFlow<BudgetSettings> = prefs.settings

    // Health Connect Status & Today's Snapshot
    private val _healthSdkState = MutableStateFlow(HealthSdkState.NOT_AVAILABLE)
    val healthSdkState: StateFlow<HealthSdkState> = _healthSdkState.asStateFlow()

    val todayHealth: StateFlow<HealthSnapshotEntity?> = repository.healthDao
        .observeHealthForDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Today's Tasks (Templates merged with Today's Check-in Logs)
    val todayTasks: StateFlow<List<TodayTaskItem>> = combine(
        repository.taskDao.observeTemplatesForDate(todayIso),
        repository.taskDao.observeLogsForDate(todayIso)
    ) { templates, logs ->
        val logMap = logs.associateBy { it.templateId }
        templates.map { tmpl ->
            val log = logMap[tmpl.id]
            TodayTaskItem(
                template = tmpl,
                status = log?.status ?: CheckInStatus.PENDING,
                note = log?.note.orEmpty()
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weekly Review
    val currentWeeklyReview: StateFlow<WeeklyReviewEntity?> = repository.taskDao
        .observeWeeklyReview(currentWeekStartIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Today's Transactions & Monthly Transactions
    val todayTransactions: StateFlow<List<TransactionEntity>> = repository.financeDao
        .observeTransactionsForDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val currentYearMonth = YearMonth.from(todayDate)
    val monthTransactions: StateFlow<List<TransactionEntity>> = repository.financeDao
        .observeTransactionsBetween(
            startIso = currentYearMonth.atDay(1).toString(),
            endIso = currentYearMonth.atEndOfMonth().toString()
        )
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringBills: StateFlow<List<RecurringBillEntity>> = repository.financeDao
        .observeRecurringBills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Workout State
    val exercises: StateFlow<List<ExerciseEntity>> = repository.workoutDao
        .observeExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<WorkoutRoutineEntity>> = repository.workoutDao
        .observeRoutines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<WorkoutSessionEntity?> = repository.workoutDao
        .observeActiveSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val completedSessions: StateFlow<List<WorkoutSessionEntity>> = repository.workoutDao
        .observeCompletedSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeExerciseGroups: StateFlow<List<ActiveExerciseGroup>> = combine(
        activeSession.flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.workoutDao.observeSetsForSession(session.id)
        },
        exercises,
        activeSession
    ) { sets, exerciseList, session ->
        if (session == null) return@combine emptyList()
        val exMap = exerciseList.associateBy { it.id }
        val grouped = sets.groupBy { it.exerciseId }
        grouped.map { (exId, exSets) ->
            val ex = exMap[exId]
            val prevHint = repository.getPreviousHintForExercise(exId, session.id)
            ActiveExerciseGroup(
                exerciseId = exId,
                exerciseName = ex?.name ?: exSets.first().exerciseName,
                exerciseType = ex?.type ?: exSets.first().exerciseType,
                defaultRestSec = ex?.defaultRestSec ?: 90,
                previousHint = prevHint,
                sets = exSets.sortedBy { it.setNumber }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Epoch-based Rest Timer (accurate across screen off / background)
    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()
    private var restTimerJob: Job? = null

    // Calendar State
    private val _hasCalendarPermission = MutableStateFlow(calendarRepo.hasReadPermission())
    val hasCalendarPermission: StateFlow<Boolean> = _hasCalendarPermission.asStateFlow()

    private val _todayCalendarEvents = MutableStateFlow<List<DeviceCalendarEvent>>(emptyList())
    val todayCalendarEvents: StateFlow<List<DeviceCalendarEvent>> = _todayCalendarEvents.asStateFlow()

    private val _selectedYearMonth = MutableStateFlow(YearMonth.from(todayDate))
    val selectedYearMonth: StateFlow<YearMonth> = _selectedYearMonth.asStateFlow()

    private val _selectedCalendarDate = MutableStateFlow(todayDate)
    val selectedCalendarDate: StateFlow<LocalDate> = _selectedCalendarDate.asStateFlow()

    private val _monthDeviceEvents = MutableStateFlow<List<DeviceCalendarEvent>>(emptyList())
    val monthDeviceEvents: StateFlow<List<DeviceCalendarEvent>> = _monthDeviceEvents.asStateFlow()

    // Combined Calendar Dots per Date (Device Calendar + Workouts + Recurring Bills)
    val calendarDotsByDate: StateFlow<Map<LocalDate, Set<CalendarDotCategory>>> = combine(
        _selectedYearMonth,
        _monthDeviceEvents,
        completedSessions,
        recurringBills
    ) { ym, deviceEvents, workouts, bills ->
        val map = mutableMapOf<LocalDate, MutableSet<CalendarDotCategory>>()
        val zone = ZoneId.systemDefault()

        deviceEvents.forEach { ev ->
            val d = Instant.ofEpochMilli(ev.startTimeMs).atZone(zone).toLocalDate()
            if (YearMonth.from(d) == ym) {
                map.getOrPut(d) { mutableSetOf() }.add(ev.categoryHint)
            }
        }

        workouts.forEach { ws ->
            runCatching { LocalDate.parse(ws.dateIso) }.getOrNull()?.let { d ->
                if (YearMonth.from(d) == ym) {
                    map.getOrPut(d) { mutableSetOf() }.add(CalendarDotCategory.WORKOUT)
                }
            }
        }

        bills.forEach { bill ->
            val appliesThisMonth = bill.cycle == BillingCycle.MONTHLY || bill.dueMonthOfYear == ym.monthValue
            if (appliesThisMonth) {
                val validDay = bill.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth())
                val d = ym.atDay(validDay)
                map.getOrPut(d) { mutableSetOf() }.add(CalendarDotCategory.BILL)
            }
        }

        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Stats & Summary State (365-day Logs -> Streaks, Heatmap, Milestones)
    private val oneYearLogsFlow = repository.taskDao.observeLogsBetween(
        startIso = todayDate.minusDays(364).toString(),
        endIso = todayIso
    )

    val tagStreaks: StateFlow<List<TagStreakSummary>> = oneYearLogsFlow
        .map { logs -> computeTagStreaks(logs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val heatmapCells: StateFlow<List<HeatmapDayCell>> = oneYearLogsFlow
        .map { logs -> computeHeatmapCells(logs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestoneProgress: StateFlow<List<MilestoneProgressItem>> = combine(
        repository.taskDao.observeMilestones(),
        oneYearLogsFlow
    ) { milestones, logs ->
        val validLogsByTag = logs
            .filter { it.status == CheckInStatus.DONE || it.status == CheckInStatus.MINIMUM }
            .groupBy { it.tag }

        milestones.map { m ->
            val autoCount = if (m.autoCountFromTag) validLogsByTag[m.tag]?.size ?: 0 else 0
            val current = (autoCount + m.manualBonusCount).coerceAtLeast(0)
            val target = m.targetCount.coerceAtLeast(1)
            MilestoneProgressItem(
                id = m.id,
                quarter = m.quarter,
                tag = m.tag,
                title = m.title,
                currentCount = current,
                targetCount = target,
                progressFraction = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        GrowNotificationHelper.ensureChannels(application)
        EveningReminderWorker.scheduleDaily2100(application)

        viewModelScope.launch {
            repository.ensureInitialSeed()
            refreshHealthConnect()
            refreshCalendarData()
        }
    }

    // ========================================================================
    // Actions: Health & Calendar
    // ========================================================================

    fun refreshHealthConnect() {
        viewModelScope.launch {
            _healthSdkState.value = repository.syncHealthConnectForToday()
        }
    }

    fun saveManualHealth(steps: Int, sleepHours: Double, heartRate: Int, weightKg: Double) {
        viewModelScope.launch {
            repository.saveManualHealthSnapshot(
                dateIso = todayIso,
                steps = steps,
                sleepHours = sleepHours,
                heartRateBpm = heartRate,
                weightKg = weightKg
            )
            showMessage("บันทึกข้อมูลสุขภาพวันนี้เรียบร้อย")
        }
    }

    fun refreshCalendarData() {
        _hasCalendarPermission.value = calendarRepo.hasReadPermission()
        if (!_hasCalendarPermission.value) return

        viewModelScope.launch {
            _todayCalendarEvents.value = calendarRepo.getEventsForDateRange(todayDate, todayDate)
            val ym = _selectedYearMonth.value
            _monthDeviceEvents.value = calendarRepo.getEventsForDateRange(
                ym.atDay(1),
                ym.atEndOfMonth()
            )
        }
    }

    fun selectCalendarMonth(yearMonth: YearMonth) {
        _selectedYearMonth.value = yearMonth
        if (YearMonth.from(_selectedCalendarDate.value) != yearMonth) {
            _selectedCalendarDate.value = yearMonth.atDay(1)
        }
        refreshCalendarData()
    }

    fun selectCalendarDate(date: LocalDate) {
        _selectedCalendarDate.value = date
    }

    fun addDeviceCalendarEvent(
        title: String,
        location: String,
        hour: Int,
        minute: Int,
        durationMinutes: Int
    ) {
        viewModelScope.launch {
            val date = _selectedCalendarDate.value
            val startMs = date.atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            val endMs = startMs + durationMinutes.coerceAtLeast(15) * 60_000L
            val ok = calendarRepo.insertCalendarEvent(
                title = title,
                location = location,
                description = "เพิ่มจากแอป GROW 2570",
                startTimeMs = startMs,
                endTimeMs = endMs
            )
            if (ok) {
                refreshCalendarData()
                showMessage("เพิ่มนัดหมายลงปฏิทินเครื่องเรียบร้อย")
            } else {
                showMessage("ไม่สามารถเขียนปฏิทินได้ (ตรวจสอบสิทธิ์หรือบัญชีปฏิทินในเครื่อง)")
            }
        }
    }

    // ========================================================================
    // Actions: Tasks, Check-ins, Milestones & Weekly Review
    // ========================================================================

    fun cycleOrSetTaskStatus(item: TodayTaskItem, newStatus: CheckInStatus? = null) {
        val next = newStatus ?: when (item.status) {
            CheckInStatus.PENDING -> CheckInStatus.DONE
            CheckInStatus.DONE -> CheckInStatus.MINIMUM
            CheckInStatus.MINIMUM -> CheckInStatus.SKIP
            CheckInStatus.SKIP -> CheckInStatus.PENDING
        }
        viewModelScope.launch {
            repository.setTaskCheckIn(
                dateIso = todayIso,
                template = item.template,
                status = next
            )
        }
    }

    fun updateTaskNote(item: TodayTaskItem, note: String) {
        viewModelScope.launch {
            repository.setTaskCheckIn(
                dateIso = todayIso,
                template = item.template,
                status = item.status,
                note = note.trim()
            )
            showMessage("บันทึกโน้ตเป้าหมายแล้ว")
        }
    }

    fun addGoalTask(
        tag: GoalTag,
        title: String,
        minimumHint: String,
        isRecurringDaily: Boolean
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.taskDao.upsertTemplate(
                GoalTaskTemplateEntity(
                    tag = tag,
                    title = title.trim(),
                    minimumHint = minimumHint.trim(),
                    isRecurringDaily = isRecurringDaily,
                    specificDateIso = if (isRecurringDaily) null else todayIso,
                    sortOrder = 10
                )
            )
            showMessage("เพิ่มเป้าหมาย ${tag.displayTag} เรียบร้อย")
        }
    }

    fun deleteGoalTask(template: GoalTaskTemplateEntity) {
        viewModelScope.launch {
            repository.taskDao.deleteTemplate(template)
            showMessage("ลบเป้าหมายเรียบร้อย")
        }
    }

    fun saveWeeklyReview(wins: String, blockers: String, nextFocus: String) {
        viewModelScope.launch {
            repository.saveWeeklyReview(currentWeekStartIso, wins, blockers, nextFocus)
            showMessage("บันทึก Weekly Review สัปดาห์นี้แล้ว")
        }
    }

    fun addOrUpdateMilestone(
        quarter: String,
        tag: GoalTag,
        title: String,
        targetCount: Int
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.taskDao.upsertMilestone(
                QuarterlyMilestoneEntity(
                    quarter = quarter,
                    tag = tag,
                    title = title.trim(),
                    targetCount = targetCount.coerceAtLeast(1)
                )
            )
            showMessage("บันทึกเป้าหมายไตรมาส $quarter แล้ว")
        }
    }

    // ========================================================================
    // Actions: Workout Tracker & Rest Timer
    // ========================================================================

    fun startWorkoutFromRoutine(routine: WorkoutRoutineEntity) {
        viewModelScope.launch {
            if (activeSession.value != null) {
                showMessage("มีเซสชันออกกำลังกายที่กำลังเปิดอยู่แล้ว")
                return@launch
            }
            val sessionId = repository.workoutDao.insertSession(
                WorkoutSessionEntity(
                    dateIso = todayIso,
                    title = routine.name,
                    startTimeMs = System.currentTimeMillis()
                )
            )
            val allEx = repository.workoutDao.getAllExercisesOnce().associateBy { it.id }
            val exIds = routine.exerciseIdsCsv
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }

            for (exId in exIds) {
                val ex = allEx[exId] ?: continue
                val prev = repository.getPreviousHintForExercise(ex.id, sessionId)
                // Pre-create 3 sets populated with previous weight/reps for fast 1-tap logging
                for (setNum in 1..3) {
                    repository.workoutDao.upsertSet(
                        WorkoutSetEntity(
                            sessionId = sessionId,
                            exerciseId = ex.id,
                            exerciseName = ex.name,
                            exerciseType = ex.type,
                            setNumber = setNum,
                            weightKg = prev?.lastWeightKg ?: 0.0,
                            reps = if (ex.type == ExerciseType.WEIGHT_REPS) (prev?.lastReps?.takeIf { it > 0 } ?: 10) else 0,
                            durationSec = if (ex.type == ExerciseType.TIME_DISTANCE) 600 else 0,
                            distanceKm = 0.0
                        )
                    )
                }
            }
            showMessage("เริ่ม ${routine.name} แล้ว! ลุยเลย 💪")
        }
    }

    fun startCustomWorkout(title: String) {
        viewModelScope.launch {
            if (activeSession.value != null) return@launch
            repository.workoutDao.insertSession(
                WorkoutSessionEntity(
                    dateIso = todayIso,
                    title = title.ifBlank { "Workout Session" },
                    startTimeMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun addExerciseToLibrary(name: String, muscleGroup: String, type: ExerciseType, restSec: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.workoutDao.upsertExercise(
                ExerciseEntity(
                    name = name.trim(),
                    muscleGroup = muscleGroup.ifBlank { "ทั่วไป" },
                    type = type,
                    defaultRestSec = restSec.coerceIn(15, 300)
                )
            )
            // If a session is active, automatically add 1st set to current session
            activeSession.value?.let { session ->
                addExerciseToActiveSession(
                    ExerciseEntity(
                        id = newId,
                        name = name.trim(),
                        muscleGroup = muscleGroup.ifBlank { "ทั่วไป" },
                        type = type,
                        defaultRestSec = restSec.coerceIn(15, 300)
                    ),
                    session.id
                )
            }
            showMessage("เพิ่มท่า ${name.trim()} ในคลังเรียบร้อย")
        }
    }

    fun addExerciseToActiveSession(exercise: ExerciseEntity, sessionIdOverride: Long? = null) {
        val sessionId = sessionIdOverride ?: activeSession.value?.id ?: return
        viewModelScope.launch {
            val existingSets = repository.workoutDao.getSetsForSessionOnce(sessionId)
                .filter { it.exerciseId == exercise.id }
            val nextSetNum = (existingSets.maxOfOrNull { it.setNumber } ?: 0) + 1
            val prev = repository.getPreviousHintForExercise(exercise.id, sessionId)

            repository.workoutDao.upsertSet(
                WorkoutSetEntity(
                    sessionId = sessionId,
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    exerciseType = exercise.type,
                    setNumber = nextSetNum,
                    weightKg = existingSets.lastOrNull()?.weightKg ?: prev?.lastWeightKg ?: 0.0,
                    reps = existingSets.lastOrNull()?.reps
                        ?: prev?.lastReps?.takeIf { it > 0 }
                        ?: if (exercise.type == ExerciseType.WEIGHT_REPS) 10 else 0,
                    durationSec = existingSets.lastOrNull()?.durationSec
                        ?: if (exercise.type == ExerciseType.TIME_DISTANCE) 600 else 0,
                    distanceKm = existingSets.lastOrNull()?.distanceKm ?: 0.0
                )
            )
        }
    }

    fun updateAndToggleSet(
        workoutSet: WorkoutSetEntity,
        weightKg: Double,
        reps: Int,
        durationSec: Int,
        distanceKm: Double,
        markCompleted: Boolean,
        restSeconds: Int
    ) {
        viewModelScope.launch {
            val maxHistorical = repository.workoutDao.getMaxHistoricalWeight(
                workoutSet.exerciseId,
                workoutSet.sessionId
            ) ?: 0.0
            val isNewPr = markCompleted &&
                workoutSet.exerciseType == ExerciseType.WEIGHT_REPS &&
                weightKg > 0.0 &&
                weightKg > maxHistorical &&
                maxHistorical > 0.0

            repository.workoutDao.upsertSet(
                workoutSet.copy(
                    weightKg = weightKg.coerceAtLeast(0.0),
                    reps = reps.coerceAtLeast(0),
                    durationSec = durationSec.coerceAtLeast(0),
                    distanceKm = distanceKm.coerceAtLeast(0.0),
                    isCompleted = markCompleted,
                    isPr = isNewPr,
                    completedAtMs = if (markCompleted) System.currentTimeMillis() else null
                )
            )

            if (markCompleted) {
                startRestTimer(restSeconds, workoutSet.exerciseName)
                if (isNewPr) {
                    showMessage("🏆 New PR! ${workoutSet.exerciseName} ${GrowRepository.formatCleanNumber(weightKg)} kg!")
                }
            }
        }
    }

    fun deleteWorkoutSet(workoutSet: WorkoutSetEntity) {
        viewModelScope.launch {
            repository.workoutDao.deleteSet(workoutSet)
        }
    }

    fun finishActiveWorkout() {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            cancelRestTimer()
            repository.finishWorkoutSession(session)
            showMessage("จบการฝึก! ซิงก์ #Workout = สำเร็จ (Done) อัตโนมัติแล้ว 🎉")
        }
    }

    fun discardActiveWorkout() {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            cancelRestTimer()
            repository.workoutDao.deleteSession(session)
            showMessage("ยกเลิกเซสชันออกกำลังกายแล้ว")
        }
    }

    fun startRestTimer(seconds: Int, label: String = "") {
        val total = seconds.coerceIn(10, 600)
        val endEpoch = System.currentTimeMillis() + total * 1000L
        _restTimer.value = RestTimerState(
            isRunning = true,
            remainingSec = total,
            totalSec = total,
            targetEndEpochMs = endEpoch,
            label = label
        )
        restTimerJob?.cancel()
        restTimerJob = viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val current = _restTimer.value
                if (!current.isRunning) break
                val remMs = current.targetEndEpochMs - now
                if (remMs <= 0L) {
                    _restTimer.value = RestTimerState(isRunning = false)
                    GrowNotificationHelper.showRestTimerFinishedNotification(getApplication())
                    break
                } else {
                    val remSec = ((remMs + 999L) / 1000L).toInt()
                    if (remSec != current.remainingSec) {
                        _restTimer.value = current.copy(remainingSec = remSec)
                    }
                }
                delay(250L)
            }
        }
    }

    fun adjustRestTimer(deltaSec: Int) {
        val cur = _restTimer.value
        if (!cur.isRunning) return
        val newEnd = (cur.targetEndEpochMs + deltaSec * 1000L)
            .coerceAtLeast(System.currentTimeMillis() + 1000L)
        val newRem = (((newEnd - System.currentTimeMillis()) + 999L) / 1000L).toInt()
        _restTimer.value = cur.copy(
            targetEndEpochMs = newEnd,
            remainingSec = newRem,
            totalSec = maxOf(cur.totalSec, newRem)
        )
    }

    fun cancelRestTimer() {
        restTimerJob?.cancel()
        _restTimer.value = RestTimerState(isRunning = false)
    }

    // ========================================================================
    // Actions: Expense Tracker & Recurring Bills
    // ========================================================================

    fun addTransaction(
        type: TransactionType,
        amount: Double,
        category: ExpenseCategory,
        note: String
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.financeDao.insertTransaction(
                TransactionEntity(
                    dateIso = todayIso,
                    timestampMs = System.currentTimeMillis(),
                    type = type,
                    amount = amount,
                    category = if (type == TransactionType.INCOME) ExpenseCategory.INCOME else category,
                    note = note.trim().ifBlank { category.thaiLabel }
                )
            )
            showMessage("บันทึก${type.thaiLabel} ฿${GrowRepository.formatCleanNumber(amount)} แล้ว")
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.financeDao.deleteTransaction(tx)
        }
    }

    fun addRecurringBill(
        title: String,
        amount: Double,
        category: ExpenseCategory,
        cycle: BillingCycle,
        dueDay: Int
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            repository.financeDao.upsertRecurringBill(
                RecurringBillEntity(
                    title = title.trim(),
                    amount = amount,
                    category = category,
                    cycle = cycle,
                    dueDayOfMonth = dueDay.coerceIn(1, 31)
                )
            )
            showMessage("เพิ่มบิลประจำ ${title.trim()} แล้ว")
        }
    }

    fun payRecurringBill(bill: RecurringBillEntity) {
        viewModelScope.launch {
            repository.markRecurringBillPaid(bill, todayDate)
            showMessage("บันทึกจ่ายบิล '${bill.title}' เรียบร้อย")
        }
    }

    fun deleteRecurringBill(bill: RecurringBillEntity) {
        viewModelScope.launch {
            repository.financeDao.deleteRecurringBill(bill)
        }
    }

    // ========================================================================
    // Actions: Settings, JSON Backup/Restore & CSV Export
    // ========================================================================

    fun saveSettings(
        dailyVariableBudget: Double,
        monthlyTotalBudget: Double,
        stepGoal: Int,
        eveningReminder: Boolean
    ) {
        prefs.updateSettings(
            dailyVariableBudget = dailyVariableBudget.coerceAtLeast(50.0),
            monthlyTotalBudget = monthlyTotalBudget.coerceAtLeast(500.0),
            stepGoal = stepGoal.coerceIn(1000, 50000),
            eveningReminder = eveningReminder
        )
        showMessage("บันทึกการตั้งค่าแล้ว")
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = backupManager.exportFullBackupJson()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                showMessage("สำรองข้อมูล JSON สำเร็จครบทุกตาราง ✅")
            }.onFailure {
                showMessage("สำรองข้อมูลไม่สำเร็จ: ${it.localizedMessage}")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
                val count = backupManager.importFullBackupJson(json)
                showMessage("กู้คืนข้อมูลสำเร็จ ($count รายการ) ✅")
            }.onFailure {
                showMessage("กู้คืนข้อมูลไม่สำเร็จ: ${it.localizedMessage}")
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val csv = backupManager.exportTransactionsCsv()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                showMessage("ส่งออกไฟล์ CSV รายรับ-รายจ่ายสำเร็จ ✅")
            }.onFailure {
                showMessage("ส่งออก CSV ไม่สำเร็จ: ${it.localizedMessage}")
            }
        }
    }

    // ========================================================================
    // Analytics Helpers (Streaks counting DONE + MINIMUM & 20-Week Heatmap)
    // ========================================================================

    private fun computeTagStreaks(logs: List<DailyTaskLogEntity>): List<TagStreakSummary> {
        val validByTagAndDate = logs
            .filter { it.status == CheckInStatus.DONE || it.status == CheckInStatus.MINIMUM }
            .groupBy { it.tag }

        val weekStart = todayDate.minusDays(6)

        return GoalTag.entries.map { tag ->
            val tagLogs = logs.filter { it.tag == tag }
            val activeDates = validByTagAndDate[tag]
                ?.mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
                ?.toSet()
                .orEmpty()

            // Current Streak (counts backward from today; if today is not yet checked in, continues from yesterday)
            var currentStreak = 0
            var cursor = if (todayDate in activeDates) todayDate else todayDate.minusDays(1)
            while (cursor in activeDates) {
                currentStreak++
                cursor = cursor.minusDays(1)
            }

            // Best Streak
            var bestStreak = 0
            var running = 0
            var prevDate: LocalDate? = null
            activeDates.sorted().forEach { d ->
                running = if (prevDate != null && prevDate!!.plusDays(1) == d) running + 1 else 1
                if (running > bestStreak) bestStreak = running
                prevDate = d
            }

            val weekDaysHit = (0..6).count { offset -> weekStart.plusDays(offset.toLong()) in activeDates }
            val weeklyPct = ((weekDaysHit / 7.0) * 100.0).toInt()

            TagStreakSummary(
                tag = tag,
                currentStreakDays = currentStreak,
                bestStreakDays = bestStreak,
                totalDoneCount = tagLogs.count { it.status == CheckInStatus.DONE },
                totalMinimumCount = tagLogs.count { it.status == CheckInStatus.MINIMUM },
                weeklyCompletionPct = weeklyPct
            )
        }
    }

    private fun computeHeatmapCells(logs: List<DailyTaskLogEntity>): List<HeatmapDayCell> {
        // Align to 24 full weeks (168 days) ending on the end of current week (Sunday) for a clean 7-row GitHub grid
        val countByDate = logs
            .filter { it.status == CheckInStatus.DONE || it.status == CheckInStatus.MINIMUM }
            .groupingBy { it.dateIso }
            .eachCount()

        val endSunday = todayDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val startMonday = endSunday.minusWeeks(23).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        val cells = mutableListOf<HeatmapDayCell>()
        var cursor = startMonday
        while (!cursor.isAfter(endSunday)) {
            val iso = cursor.toString()
            val c = countByDate[iso] ?: 0
            val level = when {
                c <= 0 -> 0
                c == 1 -> 1
                c == 2 -> 2
                c == 3 -> 3
                else -> 4
            }
            cells += HeatmapDayCell(
                dateIso = iso,
                completedCount = c,
                intensityLevel = level
            )
            cursor = cursor.plusDays(1)
        }
        return cells
    }
}

