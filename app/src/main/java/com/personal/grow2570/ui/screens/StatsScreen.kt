package com.personal.grow2570.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.grow2570.data.local.GoalTag
import com.personal.grow2570.data.local.WorkoutSessionEntity
import com.personal.grow2570.data.repository.GrowRepository
import com.personal.grow2570.domain.model.HeatmapDayCell
import com.personal.grow2570.domain.model.MilestoneProgressItem
import com.personal.grow2570.domain.model.TagStreakSummary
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
import com.personal.grow2570.ui.theme.TagWorkoutColor
import com.personal.grow2570.ui.theme.accentColor
import com.personal.grow2570.ui.theme.formatThaiShortDate

@Composable
fun StatsScreen(
    tagStreaks: List<TagStreakSummary>,
    heatmapCells: List<HeatmapDayCell>,
    milestones: List<MilestoneProgressItem>,
    completedWorkouts: List<WorkoutSessionEntity>,
    onAddMilestone: (quarter: String, tag: GoalTag, title: String, targetCount: Int) -> Unit
) {
    var showAddMilestoneDialog by remember { mutableStateOf(false) }

    val weeklyAvgPct = if (tagStreaks.isEmpty()) 0 else tagStreaks.map { it.weeklyCompletionPct }.average().toInt()
    val quarterlyAvgPct = if (milestones.isEmpty()) {
        0
    } else {
        (milestones.map { it.progressFraction }.average() * 100.0).toInt()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GrowBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "สถิติ & ความก้าวหน้าปี 2570",
                    color = GrowTextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Streak นับต่อเนื่องทั้งโหมดสำเร็จ (Done) และขั้นต่ำ (Min)",
                    color = GrowTextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Weekly & Quarterly Overall Progress Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GrowCard(modifier = Modifier.weight(1f)) {
                    Text("ความสม่ำเสมอ 7 วันล่าสุด", color = GrowTextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$weeklyAvgPct%",
                        color = TagWorkoutColor,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (weeklyAvgPct / 100f).coerceIn(0f, 1f) },
                        color = TagWorkoutColor,
                        trackColor = GrowBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }

                GrowCard(modifier = Modifier.weight(1f)) {
                    Text("ความคืบหน้ารายไตรมาส", color = GrowTextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$quarterlyAvgPct%",
                        color = TagEnglishColor,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (quarterlyAvgPct / 100f).coerceIn(0f, 1f) },
                        color = TagEnglishColor,
                        trackColor = GrowBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }

        // Streak Counter per Tag (2x2 Grid)
        item {
            SectionHeader(
                icon = Icons.Default.LocalFireDepartment,
                title = "Streak แยกตามเป้าหมาย (#Tags)",
                iconTint = TagCommunicationColor
            )
            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tagStreaks.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { st ->
                            val c = st.tag.accentColor()
                            GrowCard(modifier = Modifier.weight(1f)) {
                                TagPill(text = st.tag.displayTag, color = c)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "🔥 ${st.currentStreakDays} วันติด",
                                    color = GrowTextPrimary,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "สถิติสูงสุด ${st.bestStreakDays} วัน",
                                    color = GrowTextSecondary,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Done ${st.totalDoneCount} • Min ${st.totalMinimumCount}",
                                    color = GrowTextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // GitHub-style Contribution Heatmap
        item {
            SectionHeader(
                icon = Icons.Default.BarChart,
                title = "Contribution Heatmap (24 สัปดาห์)",
                iconTint = TagWorkoutColor
            )
            Spacer(modifier = Modifier.height(6.dp))

            GrowCard(modifier = Modifier.fillMaxWidth()) {
                val weeks = remember(heatmapCells) { heatmapCells.chunked(7) }
                val scrollState = rememberScrollState(initial = Int.MAX_VALUE)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weeks.forEach { weekDays ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            weekDays.forEach { dayCell ->
                                val cellColor = when (dayCell.intensityLevel) {
                                    0 -> GrowSurfaceElevated
                                    1 -> TagWorkoutColor.copy(alpha = 0.28f)
                                    2 -> TagWorkoutColor.copy(alpha = 0.50f)
                                    3 -> TagWorkoutColor.copy(alpha = 0.75f)
                                    else -> TagWorkoutColor
                                }
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(cellColor)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ยิ่งเช็กอินครบหลาย Tag สีเขียวยิ่งเข้ม",
                        color = GrowTextMuted,
                        fontSize = 11.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("น้อย", color = GrowTextMuted, fontSize = 10.sp)
                        listOf(0f, 0.28f, 0.55f, 1f).forEach { alpha ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (alpha == 0f) GrowSurfaceElevated
                                        else TagWorkoutColor.copy(alpha = alpha)
                                    )
                            )
                        }
                        Text("มาก", color = GrowTextMuted, fontSize = 10.sp)
                    }
                }
            }
        }

        // Workout Volume Progression Chart
        item {
            SectionHeader(
                icon = Icons.Default.FitnessCenter,
                title = "กราฟ Workout Volume (kg × reps)",
                iconTint = TagWorkoutColor
            )
            Spacer(modifier = Modifier.height(6.dp))

            GrowCard(modifier = Modifier.fillMaxWidth()) {
                val recentSessions = remember(completedWorkouts) {
                    completedWorkouts
                        .filter { it.totalVolumeKg > 0.0 }
                        .take(10)
                        .reversed()
                }

                if (recentSessions.isEmpty()) {
                    Text(
                        text = "ยังไม่มีข้อมูล Volume • เมื่อจบการฝึกในแท็บ 'ออกกำลัง' กราฟจะแสดงความก้าวหน้าอัตโนมัติ",
                        color = GrowTextSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    val maxVol = recentSessions.maxOf { it.totalVolumeKg }.coerceAtLeast(1.0)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val barCount = recentSessions.size
                        val slotWidth = size.width / barCount.coerceAtLeast(1)
                        val barWidth = (slotWidth * 0.56f).coerceAtMost(42.dp.toPx())

                        recentSessions.forEachIndexed { index, session ->
                            val ratio = (session.totalVolumeKg / maxVol).toFloat().coerceIn(0.08f, 1f)
                            val barHeight = size.height * ratio
                            val left = index * slotWidth + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = TagWorkoutColor,
                                topLeft = Offset(left, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "เริ่มต้น: ${formatThaiShortDate(recentSessions.first().dateIso)}",
                            color = GrowTextMuted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "ล่าสุด: ${GrowRepository.formatCleanNumber(recentSessions.last().totalVolumeKg)} kg",
                            color = TagWorkoutColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quarterly Milestones (OKRs 2570)
        item {
            SectionHeader(
                icon = Icons.Default.EmojiEvents,
                title = "เป้าหมายรายไตรมาส (Milestones 2570)",
                iconTint = TagEnglishColor,
                trailing = {
                    TextButton(onClick = { showAddMilestoneDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("เพิ่ม OKR", fontSize = 12.sp)
                    }
                }
            )
        }

        items(milestones, key = { "ms_${it.id}" }) { ms ->
            val tagColor = ms.tag.accentColor()
            GrowCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TagPill(text = ms.tag.displayTag, color = tagColor)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = ms.quarter, color = GrowTextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "${ms.currentCount} / ${ms.targetCount} ครั้ง (${(ms.progressFraction * 100).toInt()}%)",
                        color = tagColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = ms.title, color = GrowTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { ms.progressFraction },
                    color = tagColor,
                    trackColor = GrowBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }

    if (showAddMilestoneDialog) {
        var quarter by remember { mutableStateOf("Q1/2570") }
        var selectedTag by remember { mutableStateOf(GoalTag.DEVOPS) }
        var title by remember { mutableStateOf("") }
        var targetText by remember { mutableStateOf("50") }

        AlertDialog(
            onDismissRequest = { showAddMilestoneDialog = false },
            containerColor = GrowSurface,
            title = { Text("เพิ่มเป้าหมายไตรมาส (OKR)", color = GrowTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Q1/2570", "Q2/2570", "Q3/2570", "Q4/2570").forEach { q ->
                            FilterChip(
                                selected = quarter == q,
                                onClick = { quarter = q },
                                label = { Text(q.take(2), fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoalTag.entries.forEach { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                label = { Text(tag.displayTag, fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("เป้าหมาย (เช่น ซ้อมพูดภาษาอังกฤษครบ 60 วัน)") }
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it },
                        label = { Text("จำนวนครั้งเป้าหมายในไตรมาส") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddMilestone(
                                quarter,
                                selectedTag,
                                title,
                                targetText.toIntOrNull() ?: 30
                            )
                            showAddMilestoneDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("บันทึก", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMilestoneDialog = false }) {
                    Text("ยกเลิก", color = GrowTextSecondary)
                }
            }
        )
    }
}

