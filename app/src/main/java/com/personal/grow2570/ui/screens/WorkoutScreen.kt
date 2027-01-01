package com.personal.grow2570.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.grow2570.data.local.ExerciseEntity
import com.personal.grow2570.data.local.ExerciseType
import com.personal.grow2570.data.local.WorkoutRoutineEntity
import com.personal.grow2570.data.local.WorkoutSessionEntity
import com.personal.grow2570.data.local.WorkoutSetEntity
import com.personal.grow2570.data.repository.GrowRepository
import com.personal.grow2570.domain.model.ActiveExerciseGroup
import com.personal.grow2570.ui.RestTimerState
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
import com.personal.grow2570.ui.theme.formatThaiShortDate

@Composable
fun WorkoutScreen(
    exercises: List<ExerciseEntity>,
    routines: List<WorkoutRoutineEntity>,
    activeSession: WorkoutSessionEntity?,
    activeGroups: List<ActiveExerciseGroup>,
    completedSessions: List<WorkoutSessionEntity>,
    restTimer: RestTimerState,
    onStartRoutine: (WorkoutRoutineEntity) -> Unit,
    onStartCustomWorkout: (String) -> Unit,
    onAddExerciseToLibrary: (name: String, muscleGroup: String, type: ExerciseType, restSec: Int) -> Unit,
    onAddSetForExercise: (ExerciseEntity) -> Unit,
    onUpdateSet: (
        set: WorkoutSetEntity,
        weightKg: Double,
        reps: Int,
        durationSec: Int,
        distanceKm: Double,
        completed: Boolean,
        restSec: Int
    ) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit,
    onFinishWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit,
    onAdjustRestTimer: (Int) -> Unit,
    onCancelRestTimer: () -> Unit
) {
    var showExercisePickerDialog by remember { mutableStateOf(false) }
    var showCreateExerciseDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GrowBg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = if (restTimer.isRunning) 150.dp else 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Workout Tracker",
                            color = GrowTextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "บันทึกเซ็ต • เทียบสถิติครั้งก่อน • จับเวลาพักอัตโนมัติ",
                            color = GrowTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(onClick = { showCreateExerciseDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("เพิ่มท่าใหม่", fontSize = 12.sp)
                    }
                }
            }

            if (activeSession == null) {
                // Routine Templates (1-Tap Start)
                item {
                    SectionHeader(
                        icon = Icons.Default.FitnessCenter,
                        title = "เริ่มฝึกจากตาราง (1-Tap Routines)",
                        iconTint = TagWorkoutColor
                    )
                }

                items(routines, key = { it.id }) { routine ->
                    GrowCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onStartRoutine(routine) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                TagPill(text = "#Workout Routine", color = TagWorkoutColor)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = routine.name,
                                    color = GrowTextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = routine.subtitle,
                                    color = GrowTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Button(
                                onClick = { onStartRoutine(routine) },
                                colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                            ) {
                                Text("เริ่มฝึก", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { onStartCustomWorkout("Freestyle Workout") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("เริ่มเซสชันเปล่า (เลือกท่าเอง)")
                    }
                }

                // Recent Workout History
                if (completedSessions.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionHeader(
                            icon = Icons.Default.EmojiEvents,
                            title = "ประวัติการฝึกล่าสุด",
                            iconTint = TagCommunicationColor
                        )
                    }
                    items(completedSessions.take(8), key = { it.id }) { session ->
                        GrowCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = session.title,
                                        color = GrowTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${formatThaiShortDate(session.dateIso)} • ${session.durationMinutes} นาที",
                                        color = GrowTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = "Vol ${GrowRepository.formatCleanNumber(session.totalVolumeKg)} kg",
                                    color = TagWorkoutColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // Active Workout Session Header
                item {
                    GrowCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = TagWorkoutColor
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                TagPill(text = "🟢 กำลังฝึกซ้อม", color = TagWorkoutColor)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = activeSession.title,
                                    color = GrowTextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "กดจบการฝึกแล้วระบบจะเช็กอิน #Workout = Done ให้อัตโนมัติ",
                                    color = GrowTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onFinishWorkout,
                                colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF04130E))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("จบการฝึก & ซิงก์", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onDiscardWorkout) {
                                Text("ยกเลิก", color = TagMoneyColor)
                            }
                        }
                    }
                }

                // Exercise Groups & Set Logging Rows
                items(activeGroups, key = { it.exerciseId }) { group ->
                    val exerciseObj = exercises.find { it.id == group.exerciseId }
                    ExerciseSetLoggerCard(
                        group = group,
                        onAddSet = {
                            if (exerciseObj != null) onAddSetForExercise(exerciseObj)
                        },
                        onUpdateSet = onUpdateSet,
                        onDeleteSet = onDeleteSet
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { showExercisePickerDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("เพิ่มท่าออกกำลังกายในเซสชันนี้")
                    }
                }
            }
        }

        // Floating Countdown Rest Timer Dock (Epoch-accurate)
        if (restTimer.isRunning) {
            RestTimerFloatingBar(
                state = restTimer,
                onMinus15 = { onAdjustRestTimer(-15) },
                onPlus15 = { onAdjustRestTimer(15) },
                onSkip = onCancelRestTimer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }

    // Exercise Library Picker Dialog
    if (showExercisePickerDialog) {
        AlertDialog(
            onDismissRequest = { showExercisePickerDialog = false },
            containerColor = GrowSurface,
            title = { Text("เลือกท่าออกกำลังกาย", color = GrowTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(exercises, key = { it.id }) { ex ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(GrowSurfaceElevated)
                                .clickable {
                                    onAddSetForExercise(ex)
                                    showExercisePickerDialog = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(ex.name, color = GrowTextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${ex.muscleGroup} • พัก ${ex.defaultRestSec}s",
                                color = GrowTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExercisePickerDialog = false
                        showCreateExerciseDialog = true
                    }
                ) {
                    Text("+ สร้างท่าใหม่", color = TagWorkoutColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExercisePickerDialog = false }) {
                    Text("ปิด", color = GrowTextSecondary)
                }
            }
        )
    }

    // Create Custom Exercise Dialog
    if (showCreateExerciseDialog) {
        var name by remember { mutableStateOf("") }
        var muscle by remember { mutableStateOf("อก (Chest)") }
        var selectedType by remember { mutableStateOf(ExerciseType.WEIGHT_REPS) }
        var restText by remember { mutableStateOf("90") }

        AlertDialog(
            onDismissRequest = { showCreateExerciseDialog = false },
            containerColor = GrowSurface,
            title = { Text("เพิ่มท่าออกกำลังกายใหม่", color = GrowTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("ชื่อท่า (เช่น Incline DB Press)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = muscle,
                        onValueChange = { muscle = it },
                        label = { Text("กลุ่มกล้ามเนื้อ (เช่น อก / หลัง / ขา / คาร์ดิโอ)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedType == ExerciseType.WEIGHT_REPS,
                            onClick = { selectedType = ExerciseType.WEIGHT_REPS },
                            label = { Text("kg × reps", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = selectedType == ExerciseType.TIME_DISTANCE,
                            onClick = { selectedType = ExerciseType.TIME_DISTANCE },
                            label = { Text("เวลา / ระยะทาง", fontSize = 12.sp) }
                        )
                    }
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it },
                        label = { Text("เวลาพักเซ็ตอัตโนมัติ (วินาที)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddExerciseToLibrary(
                                name,
                                muscle,
                                selectedType,
                                restText.toIntOrNull() ?: 90
                            )
                            showCreateExerciseDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TagWorkoutColor)
                ) {
                    Text("บันทึกท่า", color = Color(0xFF04130E), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateExerciseDialog = false }) {
                    Text("ยกเลิก", color = GrowTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ExerciseSetLoggerCard(
    group: ActiveExerciseGroup,
    onAddSet: () -> Unit,
    onUpdateSet: (
        set: WorkoutSetEntity,
        weightKg: Double,
        reps: Int,
        durationSec: Int,
        distanceKm: Double,
        completed: Boolean,
        restSec: Int
    ) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit
) {
    GrowCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.exerciseName,
                    color = GrowTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                val prevLabel = group.previousHint?.summaryText ?: "ยังไม่มีสถิติก่อนหน้า"
                Text(
                    text = "ครั้งก่อน (Previous): $prevLabel • พัก ${group.defaultRestSec}s",
                    color = TagEnglishColor,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            group.sets.forEach { setItem ->
                SetInputRow(
                    workoutSet = setItem,
                    defaultRestSec = group.defaultRestSec,
                    onUpdateSet = onUpdateSet,
                    onDeleteSet = { onDeleteSet(setItem) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onAddSet) {
            Text("+ เพิ่มเซ็ต (Add Set)", color = TagWorkoutColor, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SetInputRow(
    workoutSet: WorkoutSetEntity,
    defaultRestSec: Int,
    onUpdateSet: (
        set: WorkoutSetEntity,
        weightKg: Double,
        reps: Int,
        durationSec: Int,
        distanceKm: Double,
        completed: Boolean,
        restSec: Int
    ) -> Unit,
    onDeleteSet: () -> Unit
) {
    var firstInput by remember(workoutSet.id, workoutSet.weightKg, workoutSet.durationSec) {
        mutableStateOf(
            if (workoutSet.exerciseType == ExerciseType.WEIGHT_REPS) {
                if (workoutSet.weightKg > 0.0) GrowRepository.formatCleanNumber(workoutSet.weightKg) else ""
            } else {
                val mins = workoutSet.durationSec / 60
                if (mins > 0) mins.toString() else ""
            }
        )
    }

    var secondInput by remember(workoutSet.id, workoutSet.reps, workoutSet.distanceKm) {
        mutableStateOf(
            if (workoutSet.exerciseType == ExerciseType.WEIGHT_REPS) {
                if (workoutSet.reps > 0) workoutSet.reps.toString() else ""
            } else {
                if (workoutSet.distanceKm > 0.0) GrowRepository.formatCleanNumber(workoutSet.distanceKm) else ""
            }
        )
    }

    val rowBg = if (workoutSet.isCompleted) TagWorkoutColor.copy(alpha = 0.14f) else GrowSurfaceElevated

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(rowBg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "#${workoutSet.setNumber}",
            color = GrowTextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(26.dp)
        )

        OutlinedTextField(
            value = firstInput,
            onValueChange = { firstInput = it },
            placeholder = {
                Text(
                    if (workoutSet.exerciseType == ExerciseType.WEIGHT_REPS) "kg" else "นาที",
                    fontSize = 11.sp
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )

        OutlinedTextField(
            value = secondInput,
            onValueChange = { secondInput = it },
            placeholder = {
                Text(
                    if (workoutSet.exerciseType == ExerciseType.WEIGHT_REPS) "reps" else "km",
                    fontSize = 11.sp
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )

        if (workoutSet.isPr) {
            TagPill(text = "🏆 PR", color = TagCommunicationColor)
        }

        IconButton(
            onClick = {
                val toggleComplete = !workoutSet.isCompleted
                if (workoutSet.exerciseType == ExerciseType.WEIGHT_REPS) {
                    onUpdateSet(
                        workoutSet,
                        firstInput.toDoubleOrNull() ?: 0.0,
                        secondInput.toIntOrNull() ?: 0,
                        0,
                        0.0,
                        toggleComplete,
                        defaultRestSec
                    )
                } else {
                    val mins = firstInput.toDoubleOrNull() ?: 0.0
                    onUpdateSet(
                        workoutSet,
                        0.0,
                        0,
                        (mins * 60).toInt(),
                        secondInput.toDoubleOrNull() ?: 0.0,
                        toggleComplete,
                        defaultRestSec
                    )
                }
            },
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (workoutSet.isCompleted) TagWorkoutColor else GrowBorder)
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "จบเซ็ต",
                tint = if (workoutSet.isCompleted) Color(0xFF04130E) else GrowTextPrimary
            )
        }

        IconButton(
            onClick = onDeleteSet,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "ลบเซ็ต",
                tint = GrowTextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun RestTimerFloatingBar(
    state: RestTimerState,
    onMinus15: () -> Unit,
    onPlus15: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mins = state.remainingSec / 60
    val secs = state.remainingSec % 60
    val progress = (state.remainingSec.toFloat() / state.totalSec.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    GrowCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = Color(0xFF132421),
        borderColor = TagWorkoutColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = TagWorkoutColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = String.format(java.util.Locale.US, "พักเซ็ต %02d:%02d", mins, secs),
                        color = GrowTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (state.label.isNotBlank()) {
                        Text(text = state.label, color = GrowTextSecondary, fontSize = 11.sp)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onMinus15) { Text("-15s", color = GrowTextSecondary) }
                TextButton(onClick = onPlus15) { Text("+15s", color = TagWorkoutColor) }
                IconButton(onClick = onSkip) {
                    Icon(Icons.Default.Close, contentDescription = "ข้ามเวลาพัก", tint = GrowTextPrimary)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = TagWorkoutColor,
            trackColor = GrowBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

