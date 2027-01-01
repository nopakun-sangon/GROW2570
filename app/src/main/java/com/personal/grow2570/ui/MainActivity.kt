package com.personal.grow2570.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.grow2570.data.local.ExpenseCategory
import com.personal.grow2570.data.local.GoalTag
import com.personal.grow2570.data.local.TransactionType
import com.personal.grow2570.ui.components.GrowCard
import com.personal.grow2570.ui.screens.CalendarScreen
import com.personal.grow2570.ui.screens.ExpenseScreen
import com.personal.grow2570.ui.screens.StatsScreen
import com.personal.grow2570.ui.screens.TodayScreen
import com.personal.grow2570.ui.screens.WorkoutScreen
import com.personal.grow2570.ui.theme.Grow2570Theme
import com.personal.grow2570.ui.theme.GrowBg
import com.personal.grow2570.ui.theme.GrowBorder
import com.personal.grow2570.ui.theme.GrowSurface
import com.personal.grow2570.ui.theme.GrowSurfaceElevated
import com.personal.grow2570.ui.theme.GrowTextMuted
import com.personal.grow2570.ui.theme.GrowTextPrimary
import com.personal.grow2570.ui.theme.GrowTextSecondary
import com.personal.grow2570.ui.theme.TagEnglishColor
import com.personal.grow2570.ui.theme.TagMoneyColor
import com.personal.grow2570.ui.theme.TagWorkoutColor

enum class GrowBottomTab(val label: String, val icon: ImageVector) {
    TODAY("วันนี้", Icons.Default.Home),
    WORKOUT("ออกกำลัง", Icons.Default.FitnessCenter),
    CALENDAR("ปฏิทิน", Icons.Default.DateRange),
    FINANCE("การเงิน", Icons.Default.MonetizationOn),
    STATS("สถิติ", Icons.Default.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Grow2570Theme {
                Grow2570App()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Grow2570App(vm: GrowViewModel = viewModel()) {
    var currentTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentTab = GrowBottomTab.entries[currentTabIndex]

    var showQuickActionSheet by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showQuickExpenseDialog by remember { mutableStateOf(false) }
    var showSettingsAndBackupDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    // Collect UI States
    val budgetSettings by vm.budgetSettings.collectAsStateWithLifecycle()
    val healthState by vm.healthSdkState.collectAsStateWithLifecycle()
    val todayHealth by vm.todayHealth.collectAsStateWithLifecycle()
    val todayTasks by vm.todayTasks.collectAsStateWithLifecycle()
    val weeklyReview by vm.currentWeeklyReview.collectAsStateWithLifecycle()
    val todayTransactions by vm.todayTransactions.collectAsStateWithLifecycle()
    val monthTransactions by vm.monthTransactions.collectAsStateWithLifecycle()
    val recurringBills by vm.recurringBills.collectAsStateWithLifecycle()

    val exercises by vm.exercises.collectAsStateWithLifecycle()
    val routines by vm.routines.collectAsStateWithLifecycle()
    val activeSession by vm.activeSession.collectAsStateWithLifecycle()
    val activeGroups by vm.activeExerciseGroups.collectAsStateWithLifecycle()
    val completedSessions by vm.completedSessions.collectAsStateWithLifecycle()
    val restTimer by vm.restTimer.collectAsStateWithLifecycle()

    val hasCalendarPerm by vm.hasCalendarPermission.collectAsStateWithLifecycle()
    val todayCalendarEvents by vm.todayCalendarEvents.collectAsStateWithLifecycle()
    val selectedYearMonth by vm.selectedYearMonth.collectAsStateWithLifecycle()
    val selectedCalendarDate by vm.selectedCalendarDate.collectAsStateWithLifecycle()
    val monthDeviceEvents by vm.monthDeviceEvents.collectAsStateWithLifecycle()
    val calendarDots by vm.calendarDotsByDate.collectAsStateWithLifecycle()

    val tagStreaks by vm.tagStreaks.collectAsStateWithLifecycle()
    val heatmapCells by vm.heatmapCells.collectAsStateWithLifecycle()
    val milestoneProgress by vm.milestoneProgress.collectAsStateWithLifecycle()

    // Runtime Permission Launchers
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        vm.refreshHealthConnect()
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshCalendarData()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // SAF Backup / Restore / CSV Launchers (Zero Storage Permission Needed)
    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportBackupToUri(uri)
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importBackupFromUri(uri)
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) vm.exportCsvToUri(uri)
    }

    val requestCalendarPermissions = {
        calendarPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_CALENDAR,
                Manifest.permission.WRITE_CALENDAR
            )
        )
    }

    val requestHealthPermissions = {
        runCatching {
            healthPermissionLauncher.launch(vm.healthManager.requiredPermissions)
        }.onFailure {
            vm.showMessage("อุปกรณ์นี้ยังไม่ได้ติดตั้งแอป Health Connect (ใช้โหมดบันทึกเองได้)")
        }
        Unit
    }

    Scaffold(
        containerColor = GrowBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (currentTab == GrowBottomTab.TODAY) {
                FloatingActionButton(
                    onClick = { showQuickActionSheet = true },
                    containerColor = TagWorkoutColor,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(58.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "เมนูลัด GROW 2570",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 1.dp, color = GrowBorder)
                NavigationBar(
                    containerColor = GrowSurface,
                    tonalElevation = 0.dp
                ) {
                    GrowBottomTab.entries.forEachIndexed { index, tab ->
                        val selected = currentTabIndex == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTabIndex = index },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TagWorkoutColor,
                                selectedTextColor = TagWorkoutColor,
                                indicatorColor = TagWorkoutColor.copy(alpha = 0.14f),
                                unselectedIconColor = GrowTextMuted,
                                unselectedTextColor = GrowTextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                GrowBottomTab.TODAY -> TodayScreen(
                    todayDate = vm.todayDate,
                    healthState = healthState,
                    healthSnapshot = todayHealth,
                    budgetSettings = budgetSettings,
                    hasCalendarPermission = hasCalendarPerm,
                    todayEvents = todayCalendarEvents,
                    recurringBills = recurringBills,
                    todayTasks = todayTasks,
                    todayTransactions = todayTransactions,
                    weeklyReview = weeklyReview,
                    onHealthBadgeClick = requestHealthPermissions,
                    onSaveManualHealth = vm::saveManualHealth,
                    onRequestCalendarPermission = requestCalendarPermissions,
                    onCycleTaskStatus = vm::cycleOrSetTaskStatus,
                    onSaveTaskNote = vm::updateTaskNote,
                    onDeleteTask = vm::deleteGoalTask,
                    onSaveWeeklyReview = vm::saveWeeklyReview,
                    onOpenSettingsAndBackup = { showSettingsAndBackupDialog = true }
                )

                GrowBottomTab.WORKOUT -> WorkoutScreen(
                    exercises = exercises,
                    routines = routines,
                    activeSession = activeSession,
                    activeGroups = activeGroups,
                    completedSessions = completedSessions,
                    restTimer = restTimer,
                    onStartRoutine = vm::startWorkoutFromRoutine,
                    onStartCustomWorkout = vm::startCustomWorkout,
                    onAddExerciseToLibrary = vm::addExerciseToLibrary,
                    onAddSetForExercise = { ex -> vm.addExerciseToActiveSession(ex) },
                    onUpdateSet = vm::updateAndToggleSet,
                    onDeleteSet = vm::deleteWorkoutSet,
                    onFinishWorkout = vm::finishActiveWorkout,
                    onDiscardWorkout = vm::discardActiveWorkout,
                    onAdjustRestTimer = vm::adjustRestTimer,
                    onCancelRestTimer = vm::cancelRestTimer
                )

                GrowBottomTab.CALENDAR -> CalendarScreen(
                    todayDate = vm.todayDate,
                    selectedMonth = selectedYearMonth,
                    selectedDate = selectedCalendarDate,
                    hasCalendarPermission = hasCalendarPerm,
                    monthDeviceEvents = monthDeviceEvents,
                    completedWorkouts = completedSessions,
                    recurringBills = recurringBills,
                    dotsByDate = calendarDots,
                    onSelectMonth = vm::selectCalendarMonth,
                    onSelectDate = vm::selectCalendarDate,
                    onRequestCalendarPermission = requestCalendarPermissions,
                    onRefreshCalendar = vm::refreshCalendarData,
                    onAddDeviceEvent = vm::addDeviceCalendarEvent
                )

                GrowBottomTab.FINANCE -> ExpenseScreen(
                    todayDate = vm.todayDate,
                    budgetSettings = budgetSettings,
                    todayTransactions = todayTransactions,
                    monthTransactions = monthTransactions,
                    recurringBills = recurringBills,
                    onAddTransaction = vm::addTransaction,
                    onDeleteTransaction = vm::deleteTransaction,
                    onAddRecurringBill = vm::addRecurringBill,
                    onPayRecurringBill = vm::payRecurringBill,
                    onDeleteRecurringBill = vm::deleteRecurringBill,
                    onExportCsv = {
                        csvExportLauncher.launch("grow2570_expenses_${vm.todayIso}.csv")
                    }
                )

                GrowBottomTab.STATS -> StatsScreen(
                    tagStreaks = tagStreaks,
                    heatmapCells = heatmapCells,
                    milestones = milestoneProgress,
                    completedWorkouts = completedSessions,
                    onAddMilestone = vm::addOrUpdateMilestone
                )
            }
        }
    }

    // Floating Action Button (+) Quick Action Sheet
    if (showQuickActionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickActionSheet = false },
            containerColor = GrowSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "เมนูลัด GROW 2570",
                    color = GrowTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                GrowCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = GrowSurfaceElevated,
                    onClick = {
                        showQuickActionSheet = false
                        showAddTaskDialog = true
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TrackChanges, contentDescription = null, tint = TagEnglishColor)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("เพิ่มงาน / เป้าหมายใหม่", color = GrowTextPrimary, fontWeight = FontWeight.Bold)
                            Text("เลือก Tag (#English, #DevOps, #Communication, #Workout)", color = GrowTextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                GrowCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = GrowSurfaceElevated,
                    onClick = {
                        showQuickActionSheet = false
                        showQuickExpenseDialog = true
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = TagMoneyColor)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("บันทึกรายจ่ายด่วน", color = GrowTextPrimary, fontWeight = FontWeight.Bold)
                            Text("จดค่าอาหาร / เดินทาง / บิล ใน 3 วินาที", color = GrowTextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                GrowCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = GrowSurfaceElevated,
                    onClick = {
                        showQuickActionSheet = false
                        currentTabIndex = GrowBottomTab.WORKOUT.ordinal
                        if (activeSession == null && routines.isNotEmpty()) {
                            vm.startWorkoutFromRoutine(routines.first())
                        }
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = TagWorkoutColor)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("เริ่มออกกำลังกายทันที", color = GrowTextPrimary, fontWeight = FontWeight.Bold)
                            Text("เปิดตารางฝึกพร้อมตัวจับเวลาพักเซ็ตอัตโนมัติ", color = GrowTextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Add Task Dialog
    if (showAddTaskDialog) {
        var selectedTag by remember { mutableStateOf(GoalTag.DEVOPS) }
        var title by remember { mutableStateOf("") }
        var minHint by remember { mutableStateOf("") }
        var recurringDaily by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            containerColor = GrowSurface,
            title = { Text("เพิ่มงาน / เป้าหมายใหม่", color = GrowTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoalTag.entries.forEach { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                label = { Text(tag.displayTag, fontSize = 12.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("ชื่องาน (เช่น ฝึกพูดอังกฤษ 15 นาที)") }
                    )
                    OutlinedTextField(
                        value = minHint,
                        onValueChange = { minHint = it },
                        label = { Text("เกณฑ์ขั้นต่ำ Minimum (เช่น อย่างน้อย 5 นาที)") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ทำซ้ำทุกวัน (Daily Habit)", color = GrowTextSecondary, fontSize = 13.sp)
                        Switch(checked = recurringDaily, onCheckedChange = { recurringDaily = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            vm.addGoalTask(selectedTag, title, minHint, recurringDaily)
                            showAddTaskDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("เพิ่มเป้าหมาย", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) {
                    Text("ยกเลิก", color = GrowTextSecondary)
                }
            }
        )
    }

    // Quick Expense Dialog from FAB
    if (showQuickExpenseDialog) {
        var amountText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(ExpenseCategory.FOOD) }

        AlertDialog(
            onDismissRequest = { showQuickExpenseDialog = false },
            containerColor = GrowSurface,
            title = { Text("บันทึกรายจ่ายด่วน", color = GrowTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ExpenseCategory.FOOD,
                            ExpenseCategory.TRANSPORT,
                            ExpenseCategory.CAR,
                            ExpenseCategory.UTILITIES,
                            ExpenseCategory.LEARNING
                        ).forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.tagLabel, fontSize = 12.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("จำนวนเงิน (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("รายการ (เช่น ข้าวกลางวัน / กาแฟ)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            vm.addTransaction(TransactionType.EXPENSE, amt, category, noteText)
                            showQuickExpenseDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagMoneyColor)
                ) {
                    Text("บันทึกรายจ่าย", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickExpenseDialog = false }) {
                    Text("ยกเลิก", color = GrowTextSecondary)
                }
            }
        )
    }

    // Profile / Settings & Offline JSON Backup-Restore Dialog
    if (showSettingsAndBackupDialog) {
        var dailyBudgetText by remember(budgetSettings) {
            mutableStateOf(budgetSettings.dailyVariableBudgetBaht.toInt().toString())
        }
        var monthlyBudgetText by remember(budgetSettings) {
            mutableStateOf(budgetSettings.monthlyTotalBudgetBaht.toInt().toString())
        }
        var stepGoalText by remember(budgetSettings) {
            mutableStateOf(budgetSettings.dailyStepGoal.toString())
        }
        var reminderEnabled by remember(budgetSettings) {
            mutableStateOf(budgetSettings.eveningReminderEnabled)
        }

        AlertDialog(
            onDismissRequest = { showSettingsAndBackupDialog = false },
            containerColor = GrowSurface,
            title = {
                Text(
                    "ตั้งค่าระบบ & สำรองข้อมูล (Offline-First)",
                    color = GrowTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dailyBudgetText,
                        onValueChange = { dailyBudgetText = it },
                        label = { Text("งบรายวัน #Food+#Transport (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = monthlyBudgetText,
                        onValueChange = { monthlyBudgetText = it },
                        label = { Text("งบรวมรายเดือนทั้งหมด (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = stepGoalText,
                        onValueChange = { stepGoalText = it },
                        label = { Text("เป้าหมายก้าวเดินต่อวัน") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("เตือนเช็กอินช่วงค่ำ (21:00)", color = GrowTextSecondary, fontSize = 13.sp)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }

                    HorizontalDivider(color = GrowBorder)

                    Text(
                        text = "สำรองข้อมูลลงไฟล์ JSON (ย้ายเครื่องได้ 100%)",
                        color = GrowTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showSettingsAndBackupDialog = false
                                backupExportLauncher.launch("grow2570_backup_${vm.todayIso}.json")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Backup", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                showSettingsAndBackupDialog = false
                                backupImportLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.saveSettings(
                            dailyVariableBudget = dailyBudgetText.toDoubleOrNull() ?: 500.0,
                            monthlyTotalBudget = monthlyBudgetText.toDoubleOrNull() ?: 25000.0,
                            stepGoal = stepGoalText.toIntOrNull() ?: 8000,
                            eveningReminder = reminderEnabled
                        )
                        showSettingsAndBackupDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("บันทึกตั้งค่า", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsAndBackupDialog = false }) {
                    Text("ปิด", color = GrowTextSecondary)
                }
            }
        )
    }
}

