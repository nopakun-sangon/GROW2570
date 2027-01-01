package com.personal.grow2570.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.grow2570.data.health.HealthSdkState
import com.personal.grow2570.data.local.CheckInStatus
import com.personal.grow2570.data.local.GoalTaskTemplateEntity
import com.personal.grow2570.data.local.HealthSnapshotEntity
import com.personal.grow2570.data.local.RecurringBillEntity
import com.personal.grow2570.data.local.TransactionEntity
import com.personal.grow2570.data.local.TransactionType
import com.personal.grow2570.data.local.WeeklyReviewEntity
import com.personal.grow2570.data.repository.GrowRepository
import com.personal.grow2570.domain.model.BudgetSettings
import com.personal.grow2570.domain.model.DeviceCalendarEvent
import com.personal.grow2570.domain.model.TodayTaskItem
import com.personal.grow2570.ui.components.CircularRingIndicator
import com.personal.grow2570.ui.components.GrowCard
import com.personal.grow2570.ui.components.SectionHeader
import com.personal.grow2570.ui.components.TagPill
import com.personal.grow2570.ui.theme.GrowBg
import com.personal.grow2570.ui.theme.GrowBorder
import com.personal.grow2570.ui.theme.GrowSurface
import com.personal.grow2570.ui.theme.GrowSurfaceElevated
import com.personal.grow2570.ui.theme.GrowTextMuted
import com.personal.grow2570.ui.theme.GrowTextPrimary
import com.personal.grow2570.ui.theme.GrowTextSecondary
import com.personal.grow2570.ui.theme.TagCommunicationColor
import com.personal.grow2570.ui.theme.TagEnglishColor
import com.personal.grow2570.ui.theme.TagMoneyColor
import com.personal.grow2570.ui.theme.TagWorkoutColor
import com.personal.grow2570.ui.theme.accentColor
import com.personal.grow2570.ui.theme.badgeColor
import com.personal.grow2570.ui.theme.formatMoneyBaht
import com.personal.grow2570.ui.theme.formatThaiBuddhistDate
import com.personal.grow2570.ui.theme.formatTimeHm
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

@Composable
fun TodayScreen(
    todayDate: LocalDate,
    healthState: HealthSdkState,
    healthSnapshot: HealthSnapshotEntity?,
    budgetSettings: BudgetSettings,
    hasCalendarPermission: Boolean,
    todayEvents: List<DeviceCalendarEvent>,
    recurringBills: List<RecurringBillEntity>,
    todayTasks: List<TodayTaskItem>,
    todayTransactions: List<TransactionEntity>,
    weeklyReview: WeeklyReviewEntity?,
    onHealthBadgeClick: () -> Unit,
    onSaveManualHealth: (steps: Int, sleepHours: Double, heartRate: Int, weightKg: Double) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onCycleTaskStatus: (TodayTaskItem, CheckInStatus?) -> Unit,
    onSaveTaskNote: (TodayTaskItem, String) -> Unit,
    onDeleteTask: (GoalTaskTemplateEntity) -> Unit,
    onSaveWeeklyReview: (wins: String, blockers: String, nextFocus: String) -> Unit,
    onOpenSettingsAndBackup: () -> Unit
) {
    var showManualHealthDialog by remember { mutableStateOf(false) }
    var editingTaskForNote by remember { mutableStateOf<TodayTaskItem?>(null) }
    var showWeeklyReviewEditor by remember {
        mutableStateOf(todayDate.dayOfWeek == DayOfWeek.SUNDAY)
    }

    val steps = healthSnapshot?.steps ?: 0
    val stepGoal = budgetSettings.dailyStepGoal.coerceAtLeast(1)
    val sleepHours = healthSnapshot?.sleepHours ?: 0.0
    val heartRate = healthSnapshot?.heartRateBpm ?: 0
    val weightKg = healthSnapshot?.weightKg ?: 0.0

    // Daily Variable Spend (#Food + #Transport) so fixed bills don't distort daily allowance
    val todayVariableSpend = todayTransactions
        .filter { it.type == TransactionType.EXPENSE && it.category.isDailyVariable }
        .sumOf { it.amount }

    val upcomingBillsTodayOrSoon = remember(recurringBills, todayDate) {
        recurringBills.filter { bill ->
            val diff = bill.dueDayOfMonth - todayDate.dayOfMonth
            diff in 0..3
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GrowBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top App Bar (Logo + Avatar/Settings Button)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TagWorkoutColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = TagWorkoutColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "GROW 2570",
                        color = GrowTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSettingsAndBackup() },
                    shape = CircleShape,
                    color = GrowSurfaceElevated,
                    border = BorderStroke(1.dp, GrowBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "ตั้งค่าและสำรองข้อมูล",
                            tint = TagEnglishColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Date Header + Health Connect Status Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatThaiBuddhistDate(todayDate),
                        color = GrowTextPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "แผนพัฒนาตนเอง & สุขภาพ",
                        color = GrowTextSecondary,
                        fontSize = 13.sp
                    )
                }

                val isConnected = healthState == HealthSdkState.CONNECTED
                val pillBorder = if (isConnected) TagWorkoutColor.copy(alpha = 0.6f) else GrowBorder
                val pillBg = if (isConnected) Color(0xFF0E2920) else GrowSurface
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (healthState == HealthSdkState.PERMISSIONS_NEEDED ||
                                healthState == HealthSdkState.CONNECTED
                            ) {
                                onHealthBadgeClick()
                            } else {
                                showManualHealthDialog = true
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = pillBg,
                    border = BorderStroke(1.dp, pillBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = TagWorkoutColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Health Connect",
                                color = GrowTextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = healthState.badgeText,
                                color = if (isConnected) TagWorkoutColor else TagCommunicationColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3. Health & Daily Budget 3-Card Strip (1:1 with Mockup) + Secondary Vitals Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Steps Card
                    GrowCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = 12.dp,
                        onClick = { showManualHealthDialog = true }
                    ) {
                        CircularRingIndicator(
                            progress = steps.toFloat() / stepGoal.toFloat(),
                            size = 28.dp,
                            color = TagWorkoutColor
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "ก้าวเดิน", color = GrowTextSecondary, fontSize = 12.sp)
                        Text(
                            text = String.format(Locale.US, "%,d", steps),
                            color = TagWorkoutColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "/ ${String.format(Locale.US, "%,d", stepGoal)} ก้าว",
                            color = GrowTextMuted,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }

                    // Sleep Card
                    val sleepQuality = when {
                        sleepHours >= 7.0 -> "(ดี)"
                        sleepHours >= 5.5 -> "(พอใช้)"
                        sleepHours > 0.0 -> "(น้อย)"
                        else -> "(แตะบันทึก)"
                    }
                    GrowCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = 12.dp,
                        onClick = { showManualHealthDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = TagEnglishColor,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "การนอน", color = GrowTextSecondary, fontSize = 12.sp)
                        Text(
                            text = "${GrowRepository.formatCleanNumber(sleepHours)} ชม.",
                            color = TagEnglishColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = sleepQuality,
                            color = GrowTextMuted,
                            fontSize = 11.sp
                        )
                    }

                    // Daily Variable Spend Card
                    val overDaily = todayVariableSpend > budgetSettings.dailyVariableBudgetBaht
                    GrowCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = 12.dp
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = TagMoneyColor,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "รายจ่ายวันนี้", color = GrowTextSecondary, fontSize = 12.sp)
                        Text(
                            text = "฿${formatMoneyBaht(todayVariableSpend)}",
                            color = if (overDaily) TagMoneyColor else Color(0xFFFB7185),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "/ ฿${formatMoneyBaht(budgetSettings.dailyVariableBudgetBaht)}",
                            color = GrowTextMuted,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }

                // Secondary Vitals Strip (Heart Rate & Weight from Health Connect / Manual)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showManualHealthDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    color = GrowSurface,
                    border = BorderStroke(1.dp, GrowBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "❤️ ชีพจร: ${if (heartRate > 0) "$heartRate bpm" else "--"}",
                            color = GrowTextSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "⚖️ น้ำหนัก: ${if (weightKg > 0) "${GrowRepository.formatCleanNumber(weightKg)} kg" else "--"}",
                            color = GrowTextSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "แก้ไข/ซิงก์",
                            color = TagEnglishColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 4. Calendar Preview Card
        item {
            GrowCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = GrowTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ปฏิทินวันนี้",
                            color = GrowTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!hasCalendarPermission) {
                        Text(
                            text = "เชื่อมต่อปฏิทิน",
                            color = TagEnglishColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onRequestCalendarPermission() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!hasCalendarPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GrowSurfaceElevated)
                            .clickable { onRequestCalendarPermission() }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "แตะเพื่ออนุญาตอ่านนัดหมายจาก Google / Samsung Calendar ในเครื่อง (ไม่ต้องใช้ OAuth)",
                            color = GrowTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else if (todayEvents.isEmpty() && upcomingBillsTodayOrSoon.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GrowSurfaceElevated)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "วันนี้ไม่มีนัดหมายในปฏิทิน — โฟกัสเป้าหมายส่วนตัวได้เต็มที่",
                            color = GrowTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        todayEvents.take(3).forEach { ev ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GrowSurfaceElevated)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                val timePrefix = if (ev.allDay) "ทั้งวัน" else formatTimeHm(ev.startTimeMs)
                                Text(
                                    text = "$timePrefix - ${ev.title}",
                                    color = GrowTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (ev.location.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = GrowTextMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = ev.location,
                                            color = GrowTextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        upcomingBillsTodayOrSoon.forEach { bill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TagMoneyColor.copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "🔔 บิลครบกำหนดวันที่ ${bill.dueDayOfMonth}: ${bill.title}",
                                    color = GrowTextPrimary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "฿${formatMoneyBaht(bill.amount)}",
                                    color = TagMoneyColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Daily Task & Tag Check-in Section Header
        item {
            val completedCount = todayTasks.count {
                it.status == CheckInStatus.DONE || it.status == CheckInStatus.MINIMUM
            }
            SectionHeader(
                icon = Icons.Default.TrackChanges,
                title = "เป้าหมายวันนี้ (Tags)",
                trailing = {
                    Text(
                        text = "$completedCount/${todayTasks.size} สำเร็จ",
                        color = TagWorkoutColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        }

        // Task Cards (Done / Minimum / Skip + Note)
        items(todayTasks, key = { it.template.id }) { item ->
            TodayTaskCheckInCard(
                item = item,
                onTapCycle = { onCycleTaskStatus(item, null) },
                onSelectStatus = { st -> onCycleTaskStatus(item, st) },
                onEditNote = { editingTaskForNote = item }
            )
        }

        // 6. Weekly Review Reflection Card
        item {
            GrowCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = TagCommunicationColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ทบทวนประจำสัปดาห์ (Weekly Review)",
                            color = GrowTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (showWeeklyReviewEditor) "ซ่อน" else "เปิดเขียน",
                        color = TagEnglishColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            showWeeklyReviewEditor = !showWeeklyReviewEditor
                        }
                    )
                }

                if (showWeeklyReviewEditor) {
                    var wins by remember(weeklyReview) { mutableStateOf(weeklyReview?.wins.orEmpty()) }
                    var blockers by remember(weeklyReview) { mutableStateOf(weeklyReview?.blockers.orEmpty()) }
                    var nextFocus by remember(weeklyReview) { mutableStateOf(weeklyReview?.nextFocus.orEmpty()) }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = wins,
                        onValueChange = { wins = it },
                        label = { Text("1. สิ่งที่ทำได้ดีสัปดาห์นี้") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = blockers,
                        onValueChange = { blockers = it },
                        label = { Text("2. อุปสรรค / สิ่งที่ทำให้หลุดแผน") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nextFocus,
                        onValueChange = { nextFocus = it },
                        label = { Text("3. โฟกัสหลักสัปดาห์หน้า") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveWeeklyReview(wins, blockers, nextFocus)
                            showWeeklyReviewEditor = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("บันทึกสรุปสัปดาห์", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                    }
                } else if (weeklyReview != null && weeklyReview.nextFocus.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "🎯 โฟกัสสัปดาห์นี้: ${weeklyReview.nextFocus}",
                        color = GrowTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 7. Recent Expenses Today Section
        item {
            SectionHeader(
                icon = Icons.Default.CreditCard,
                title = "รายจ่ายล่าสุด"
            )
            Spacer(modifier = Modifier.height(6.dp))
            GrowCard(modifier = Modifier.fillMaxWidth()) {
                val expensesOnly = todayTransactions.filter { it.type == TransactionType.EXPENSE }
                if (expensesOnly.isEmpty()) {
                    Text(
                        text = "ยังไม่มีรายจ่ายวันนี้ • กดปุ่ม + ด้านขวาล่างเพื่อจดด่วน",
                        color = GrowTextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        expensesOnly.take(4).forEach { tx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "฿${formatMoneyBaht(tx.amount)}",
                                    color = GrowTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = " • ${tx.note} ",
                                    color = GrowTextPrimary,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "(${tx.category.tagLabel})",
                                    color = GrowTextMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Manual Health Update Dialog (Fallback for Waydroid / Non-HC Devices)
    if (showManualHealthDialog) {
        var stepsText by remember(steps) { mutableStateOf(steps.toString()) }
        var sleepText by remember(sleepHours) { mutableStateOf(GrowRepository.formatCleanNumber(sleepHours)) }
        var hrText by remember(heartRate) { mutableStateOf(if (heartRate > 0) heartRate.toString() else "") }
        var weightText by remember(weightKg) { mutableStateOf(if (weightKg > 0) GrowRepository.formatCleanNumber(weightKg) else "") }

        AlertDialog(
            onDismissRequest = { showManualHealthDialog = false },
            containerColor = GrowSurface,
            title = { Text("ข้อมูลสุขภาพวันนี้", color = GrowTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (healthState.isAvailable) {
                        OutlinedButton(
                            onClick = {
                                showManualHealthDialog = false
                                onHealthBadgeClick()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ซิงก์อัตโนมัติจาก Health Connect", color = TagWorkoutColor)
                        }
                    }
                    OutlinedTextField(
                        value = stepsText,
                        onValueChange = { stepsText = it },
                        label = { Text("ก้าวเดินวันนี้ (Steps)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sleepText,
                        onValueChange = { sleepText = it },
                        label = { Text("ชั่วโมงการนอน (เช่น 7.2)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hrText,
                        onValueChange = { hrText = it },
                        label = { Text("ชีพจรล่าสุด (bpm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("น้ำหนักตัว (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveManualHealth(
                            stepsText.toIntOrNull() ?: 0,
                            sleepText.toDoubleOrNull() ?: 0.0,
                            hrText.toIntOrNull() ?: 0,
                            weightText.toDoubleOrNull() ?: 0.0
                        )
                        showManualHealthDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("บันทึก", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualHealthDialog = false }) {
                    Text("ยกเลิก", color = GrowTextSecondary)
                }
            }
        )
    }

    // Task Note + Direct Status Picker Dialog
    editingTaskForNote?.let { target ->
        var noteInput by remember(target) { mutableStateOf(target.note) }
        var chosenStatus by remember(target) { mutableStateOf(target.status) }

        AlertDialog(
            onDismissRequest = { editingTaskForNote = null },
            containerColor = GrowSurface,
            title = {
                Text(
                    text = "${target.template.tag.displayTag} • เช็กอิน & โน้ต",
                    color = GrowTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = target.template.title, color = GrowTextSecondary, fontSize = 14.sp)
                    if (target.template.minimumHint.isNotBlank()) {
                        Text(
                            text = "💡 ${target.template.minimumHint}",
                            color = TagEnglishColor,
                            fontSize = 12.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            CheckInStatus.DONE to "Done",
                            CheckInStatus.MINIMUM to "Min",
                            CheckInStatus.SKIP to "Skip",
                            CheckInStatus.PENDING to "รอทำ"
                        ).forEach { (st, label) ->
                            FilterChip(
                                selected = chosenStatus == st,
                                onClick = { chosenStatus = st },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = st.badgeColor().copy(alpha = 0.24f),
                                    selectedLabelColor = st.badgeColor()
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("โน้ตสั้นๆ วันนี้ (เช่น ได้ศัพท์ 5 คำ / ติดประชุม)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextButton(
                        onClick = {
                            onDeleteTask(target.template)
                            editingTaskForNote = null
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = TagMoneyColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ลบเป้าหมายนี้ออกจากรายการ", color = TagMoneyColor, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCycleTaskStatus(target, chosenStatus)
                        onSaveTaskNote(target.copy(status = chosenStatus), noteInput)
                        editingTaskForNote = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("บันทึก", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTaskForNote = null }) {
                    Text("ปิด", color = GrowTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TodayTaskCheckInCard(
    item: TodayTaskItem,
    onTapCycle: () -> Unit,
    onSelectStatus: (CheckInStatus) -> Unit,
    onEditNote: () -> Unit
) {
    val tagColor = item.template.tag.accentColor()
    val statusColor = item.status.badgeColor()
    val isChecked = item.status == CheckInStatus.DONE || item.status == CheckInStatus.MINIMUM

    GrowCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (item.status == CheckInStatus.DONE) {
            TagWorkoutColor.copy(alpha = 0.45f)
        } else if (item.status == CheckInStatus.MINIMUM) {
            TagEnglishColor.copy(alpha = 0.45f)
        } else {
            GrowBorder
        },
        onClick = onTapCycle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagPill(text = item.template.tag.displayTag, color = tagColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onEditNote,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "จดโน้ตหรือเลือกสถานะ",
                            tint = GrowTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = item.template.title,
                    color = GrowTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (item.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "📝 ${item.note}",
                        color = TagEnglishColor,
                        fontSize = 12.sp
                    )
                } else if (item.status == CheckInStatus.PENDING && item.template.minimumHint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.template.minimumHint,
                        color = GrowTextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = item.status.thaiLabel,
                    tint = if (item.status == CheckInStatus.PENDING) GrowTextMuted else statusColor,
                    modifier = Modifier.size(26.dp)
                )
                if (item.status != CheckInStatus.PENDING) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.status.thaiLabel,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

