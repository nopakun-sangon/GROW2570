package com.personal.grow2570.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.personal.grow2570.data.local.CheckInStatus
import com.personal.grow2570.data.local.ExpenseCategory
import com.personal.grow2570.data.local.GoalTag
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ============================================================================
// GROW 2570 Design System (Dark Mode Specification)
// ============================================================================

val GrowBg = Color(0xFF0F1117)
val GrowSurface = Color(0xFF1A1D26)
val GrowSurfaceElevated = Color(0xFF232734)
val GrowBorder = Color(0xFF282E3D)

val GrowTextPrimary = Color(0xFFF3F4F6)
val GrowTextSecondary = Color(0xFF9CA3AF)
val GrowTextMuted = Color(0xFF6B7280)

// Official Tag Palette
val TagEnglishColor = Color(0xFF38BDF8)       // #English
val TagDevOpsColor = Color(0xFFA855F7)        // #DevOps
val TagCommunicationColor = Color(0xFFF59E0B) // #Communication
val TagWorkoutColor = Color(0xFF10B981)       // #Workout (Primary Brand Emerald)
val TagMoneyColor = Color(0xFFF43F5E)         // #Money / Expense

private val GrowDarkColorScheme = darkColorScheme(
    primary = TagWorkoutColor,
    onPrimary = Color(0xFF04130E),
    secondary = TagEnglishColor,
    onSecondary = Color(0xFF041521),
    tertiary = TagDevOpsColor,
    background = GrowBg,
    onBackground = GrowTextPrimary,
    surface = GrowSurface,
    onSurface = GrowTextPrimary,
    surfaceVariant = GrowSurfaceElevated,
    onSurfaceVariant = GrowTextSecondary,
    error = TagMoneyColor,
    outline = GrowBorder
)

@Composable
fun Grow2570Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GrowDarkColorScheme,
        content = content
    )
}

fun GoalTag.accentColor(): Color = when (this) {
    GoalTag.ENGLISH -> TagEnglishColor
    GoalTag.DEVOPS -> TagDevOpsColor
    GoalTag.COMMUNICATION -> TagCommunicationColor
    GoalTag.WORKOUT -> TagWorkoutColor
}

fun CheckInStatus.badgeColor(): Color = when (this) {
    CheckInStatus.DONE -> TagWorkoutColor
    CheckInStatus.MINIMUM -> TagEnglishColor
    CheckInStatus.SKIP -> TagCommunicationColor
    CheckInStatus.PENDING -> GrowTextMuted
}

fun ExpenseCategory.accentColor(): Color = when (this) {
    ExpenseCategory.FOOD -> TagMoneyColor
    ExpenseCategory.TRANSPORT -> TagEnglishColor
    ExpenseCategory.CAR -> TagCommunicationColor
    ExpenseCategory.UTILITIES -> TagDevOpsColor
    ExpenseCategory.LEARNING -> Color(0xFF34D399)
    ExpenseCategory.INCOME -> TagWorkoutColor
}

private val THAI_SHORT_MONTHS = arrayOf(
    "ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.",
    "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค."
)

private val THAI_FULL_MONTHS = arrayOf(
    "มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน",
    "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม"
)

fun formatThaiBuddhistDate(date: LocalDate): String {
    val dayName = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "จันทร์"
        DayOfWeek.TUESDAY -> "อังคาร"
        DayOfWeek.WEDNESDAY -> "พุธ"
        DayOfWeek.THURSDAY -> "พฤหัสบดี"
        DayOfWeek.FRIDAY -> "ศุกร์"
        DayOfWeek.SATURDAY -> "เสาร์"
        DayOfWeek.SUNDAY -> "อาทิตย์"
    }
    val monthName = THAI_SHORT_MONTHS[date.monthValue - 1]
    val buddhistYear = date.year + 543
    return "$dayName ${date.dayOfMonth} $monthName $buddhistYear"
}

fun formatThaiShortDate(dateIso: String): String {
    return runCatching {
        val d = LocalDate.parse(dateIso)
        "${d.dayOfMonth} ${THAI_SHORT_MONTHS[d.monthValue - 1]} ${(d.year + 543) % 100}"
    }.getOrDefault(dateIso)
}

fun formatThaiMonthYear(year: Int, monthValue: Int): String {
    val buddhistYear = year + 543
    return "${THAI_FULL_MONTHS[(monthValue - 1).coerceIn(0, 11)]} $buddhistYear"
}

fun formatTimeHm(epochMs: Long): String {
    val fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(fmt)
}

fun formatMoneyBaht(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        String.format(Locale.US, "%,d", amount.toLong())
    } else {
        String.format(Locale.US, "%,.2f", amount)
    }
}

