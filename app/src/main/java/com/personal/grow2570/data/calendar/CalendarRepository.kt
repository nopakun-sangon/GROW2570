package com.personal.grow2570.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.personal.grow2570.domain.model.CalendarDotCategory
import com.personal.grow2570.domain.model.DeviceCalendarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

class CalendarRepository(private val context: Context) {

    fun hasReadPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasWritePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun getEventsForDateRange(
        startDate: LocalDate,
        endDateInclusive: LocalDate
    ): List<DeviceCalendarEvent> = withContext(Dispatchers.IO) {
        if (!hasReadPermission()) return@withContext emptyList()

        val zone = ZoneId.systemDefault()
        val startMs = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = endDateInclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, startMs)
        ContentUris.appendId(uriBuilder, endMs)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )

        val results = mutableListOf<DeviceCalendarEvent>()
        runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                "${CalendarContract.Instances.VISIBLE} = 1",
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)

                while (cursor.moveToNext()) {
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: "(ไม่มีชื่อนัดหมาย)"
                    val location = cursor.getString(locIdx)?.trim().orEmpty()
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)
                    val allDay = cursor.getInt(allDayIdx) == 1

                    results += DeviceCalendarEvent(
                        id = cursor.getLong(idIdx),
                        title = title,
                        location = location,
                        startTimeMs = begin,
                        endTimeMs = end,
                        allDay = allDay,
                        categoryHint = classifyCategory(title, location)
                    )
                }
            }
        }
        results
    }

    suspend fun insertCalendarEvent(
        title: String,
        location: String,
        description: String,
        startTimeMs: Long,
        endTimeMs: Long
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasReadPermission() || !hasWritePermission()) return@withContext false

        val calendarId = findPrimaryWritableCalendarId() ?: return@withContext false
        runCatching {
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, title.trim())
                put(CalendarContract.Events.EVENT_LOCATION, location.trim())
                put(CalendarContract.Events.DESCRIPTION, description.trim())
                put(CalendarContract.Events.DTSTART, startTimeMs)
                put(CalendarContract.Events.DTEND, endTimeMs.coerceAtLeast(startTimeMs + 15 * 60_000L))
                put(CalendarContract.Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
            }
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            uri != null
        }.getOrDefault(false)
    }

    private fun findPrimaryWritableCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())

        var fallbackId: Long? = null
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val primaryIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.IS_PRIMARY)
                while (cursor.moveToNext()) {
                    val calId = cursor.getLong(idIdx)
                    if (fallbackId == null) fallbackId = calId
                    if (cursor.getInt(primaryIdx) == 1) {
                        return calId
                    }
                }
            }
        }
        return fallbackId
    }

    private fun classifyCategory(title: String, location: String): CalendarDotCategory {
        val combined = "$title $location".lowercase()
        return when {
            listOf("เวท", "วิ่ง", "ฟิตเนส", "ออกกำลัง", "workout", "gym", "upper", "lower", "cardio")
                .any { combined.contains(it) } -> CalendarDotCategory.WORKOUT
            listOf("บิล", "ค่าไฟ", "ค่าน้ำ", "ค่าเน็ต", "ผ่อน", "จ่าย", "bill", "payment")
                .any { combined.contains(it) } -> CalendarDotCategory.BILL
            else -> CalendarDotCategory.TASK_WORK
        }
    }
}

