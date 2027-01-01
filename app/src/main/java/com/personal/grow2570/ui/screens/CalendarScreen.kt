package com.personal.grow2570.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.grow2570.data.local.BillingCycle
import com.personal.grow2570.data.local.RecurringBillEntity
import com.personal.grow2570.data.local.WorkoutSessionEntity
import com.personal.grow2570.data.repository.GrowRepository
import com.personal.grow2570.domain.model.CalendarDotCategory
import com.personal.grow2570.domain.model.DeviceCalendarEvent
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
import com.personal.grow2570.ui.theme.TagEnglishColor
import com.personal.grow2570.ui.theme.TagMoneyColor
import com.personal.grow2570.ui.theme.TagWorkoutColor
import com.personal.grow2570.ui.theme.formatMoneyBaht
import com.personal.grow2570.ui.theme.formatThaiBuddhistDate
import com.personal.grow2570.ui.theme.formatThaiMonthYear
import com.personal.grow2570.ui.theme.formatTimeHm
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun CalendarScreen(
    todayDate: LocalDate,
    selectedMonth: YearMonth,
    selectedDate: LocalDate,
    hasCalendarPermission: Boolean,
    monthDeviceEvents: List<DeviceCalendarEvent>,
    completedWorkouts: List<WorkoutSessionEntity>,
    recurringBills: List<RecurringBillEntity>,
    dotsByDate: Map<LocalDate, Set<CalendarDotCategory>>,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRefreshCalendar: () -> Unit,
    onAddDeviceEvent: (title: String, location: String, hour: Int, minute: Int, durationMinutes: Int) -> Unit
) {
    var showAddEventDialog by remember { mutableStateOf(false) }

    val zone = remember { ZoneId.systemDefault() }
    val selectedDayDeviceEvents = remember(monthDeviceEvents, selectedDate) {
        monthDeviceEvents.filter { ev ->
            val d = Instant.ofEpochMilli(ev.startTimeMs).atZone(zone).toLocalDate()
            d == selectedDate
        }
    }
    val selectedDayWorkouts = remember(completedWorkouts, selectedDate) {
        val iso = selectedDate.toString()
        completedWorkouts.filter { it.dateIso == iso }
    }
    val selectedDayBills = remember(recurringBills, selectedDate) {
        val ym = YearMonth.from(selectedDate)
        recurringBills.filter { bill ->
            val applies = bill.cycle == BillingCycle.MONTHLY || bill.dueMonthOfYear == ym.monthValue
            val day = bill.dueDayOfMonth.coerceIn(1, ym.lengthOfMonth())
            applies && day == selectedDate.dayOfMonth
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GrowBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ปฏิทิน & ตารางชีวิต",
                        color = GrowTextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ซิงก์ Google / Samsung Calendar ในเครื่อง + ออกกำลัง + บิล",
                        color = GrowTextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row {
                    IconButton(onClick = onRefreshCalendar) {
                        Icon(Icons.Default.Refresh, contentDescription = "ซิงก์ปฏิทิน", tint = GrowTextSecondary)
                    }
                    if (hasCalendarPermission) {
                        OutlinedButton(onClick = { showAddEventDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("นัดหมาย", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (!hasCalendarPermission) {
            item {
                GrowCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = TagEnglishColor
                ) {
                    Text(
                        text = "เชื่อมต่อปฏิทินในเครื่อง (Android Calendar Provider)",
                        color = GrowTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "แสดงนัดหมายงานและเพิ่มตารางออกกำลังลงใน Google / Samsung Calendar โดยตรง ไม่ต้องตั้งค่า OAuth",
                        color = GrowTextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRequestCalendarPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = TagEnglishColor)
                    ) {
                        Text("อนุญาตสิทธิ์ปฏิทิน", color = Color(0xFF041521), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Monthly Calendar Grid Card
        item {
            GrowCard(modifier = Modifier.fillMaxWidth()) {
                // Month Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectMonth(selectedMonth.minusMonths(1)) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "เดือนก่อน", tint = GrowTextPrimary)
                    }
                    Text(
                        text = formatThaiMonthYear(selectedMonth.year, selectedMonth.monthValue),
                        color = GrowTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onSelectMonth(selectedMonth.plusMonths(1)) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "เดือนถัดไป", tint = GrowTextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Weekday Labels (Sun..Sat)
                val weekHeaders = listOf("อา", "จ", "อ", "พ", "พฤ", "ศ", "ส")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEach { label ->
                        Text(
                            text = label,
                            color = GrowTextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Days Grid
                val firstOfMonth = selectedMonth.atDay(1)
                val leadingEmpty = firstOfMonth.dayOfWeek.value % 7 // Sunday = 0
                val totalDays = selectedMonth.lengthOfMonth()
                val totalSlots = ((leadingEmpty + totalDays + 6) / 7) * 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (weekRow in 0 until (totalSlots / 7)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (col in 0..6) {
                                val slotIndex = weekRow * 7 + col
                                val dayNum = slotIndex - leadingEmpty + 1
                                if (dayNum !in 1..totalDays) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val cellDate = selectedMonth.atDay(dayNum)
                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == todayDate
                                    val dots = dotsByDate[cellDate].orEmpty()

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> TagWorkoutColor.copy(alpha = 0.24f)
                                                    isToday -> GrowSurfaceElevated
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(1.dp, TagWorkoutColor, RoundedCornerShape(10.dp))
                                                } else Modifier
                                            )
                                            .clickable { onSelectDate(cellDate) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = dayNum.toString(),
                                                color = when {
                                                    isSelected -> TagWorkoutColor
                                                    isToday -> TagEnglishColor
                                                    else -> GrowTextPrimary
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (CalendarDotCategory.WORKOUT in dots) {
                                                    DotCircle(TagWorkoutColor)
                                                }
                                                if (CalendarDotCategory.TASK_WORK in dots) {
                                                    DotCircle(TagEnglishColor)
                                                }
                                                if (CalendarDotCategory.BILL in dots) {
                                                    DotCircle(TagMoneyColor)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Dot Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LegendItem(color = TagWorkoutColor, label = "ออกกำลังกาย")
                    LegendItem(color = TagEnglishColor, label = "งาน / นัดหมาย")
                    LegendItem(color = TagMoneyColor, label = "บิลรายจ่าย")
                }
            }
        }

        // Agenda for Selected Date
        item {
            SectionHeader(
                icon = Icons.Default.DateRange,
                title = "รายการวันที่ ${formatThaiBuddhistDate(selectedDate)}"
            )
        }

        if (selectedDayDeviceEvents.isEmpty() && selectedDayWorkouts.isEmpty() && selectedDayBills.isEmpty()) {
            item {
                GrowCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "ไม่มีนัดหมายหรือบิลในวันนี้",
                        color = GrowTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(selectedDayDeviceEvents, key = { "ev_${it.id}_${it.startTimeMs}" }) { ev ->
                val dotColor = when (ev.categoryHint) {
                    CalendarDotCategory.WORKOUT -> TagWorkoutColor
                    CalendarDotCategory.BILL -> TagMoneyColor
                    CalendarDotCategory.TASK_WORK -> TagEnglishColor
                }
                GrowCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TagPill(
                            text = if (ev.allDay) "ทั้งวัน" else "${formatTimeHm(ev.startTimeMs)} - ${formatTimeHm(ev.endTimeMs)}",
                            color = dotColor
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(ev.title, color = GrowTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            if (ev.location.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = GrowTextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(ev.location, color = GrowTextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            items(selectedDayWorkouts, key = { "wk_${it.id}" }) { wk ->
                GrowCard(modifier = Modifier.fillMaxWidth(), borderColor = TagWorkoutColor.copy(alpha = 0.5f)) {
                    TagPill(text = "#Workout สำเร็จ", color = TagWorkoutColor)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(wk.title, color = GrowTextPrimary, fontWeight = FontWeight.Bold)
                    Text(
                        "ระยะเวลา ${wk.durationMinutes} นาที • Volume ${GrowRepository.formatCleanNumber(wk.totalVolumeKg)} kg",
                        color = GrowTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            items(selectedDayBills, key = { "bill_${it.id}" }) { bill ->
                GrowCard(modifier = Modifier.fillMaxWidth(), borderColor = TagMoneyColor.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            TagPill(text = "บิลครบกำหนด (${bill.cycle.thaiLabel})", color = TagMoneyColor)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(bill.title, color = GrowTextPrimary, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "฿${formatMoneyBaht(bill.amount)}",
                            color = TagMoneyColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    if (showAddEventDialog) {
        var title by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var hourText by remember { mutableStateOf("18") }
        var minText by remember { mutableStateOf("00") }
        var durationText by remember { mutableStateOf("60") }

        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            containerColor = GrowSurface,
            title = {
                Text(
                    "เพิ่มนัดหมาย (${formatThaiBuddhistDate(selectedDate)})",
                    color = GrowTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("หัวข้อนัดหมาย (เช่น เวทเทรนนิ่ง Upper Body)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("สถานที่ (เช่น ฟิตเนส / ห้องประชุม)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { hourText = it },
                            label = { Text("ชั่วโมง (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = it },
                            label = { Text("นาที") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text("ระยะเวลา (นาที)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddDeviceEvent(
                                title,
                                location,
                                hourText.toIntOrNull() ?: 18,
                                minText.toIntOrNull() ?: 0,
                                durationText.toIntOrNull() ?: 60
                            )
                            showAddEventDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("บันทึกลงปฏิทินเครื่อง", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEventDialog = false }) {
                    Text("ยกเลิก", color = GrowTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DotCircle(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DotCircle(color)
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, color = GrowTextSecondary, fontSize = 11.sp)
    }
}

