package com.personal.grow2570.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.personal.grow2570.data.local.HealthSnapshotEntity
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HealthSdkState(val badgeText: String, val isAvailable: Boolean) {
    CONNECTED("Connected", true),
    PERMISSIONS_NEEDED("Tap to Connect", true),
    UPDATE_REQUIRED("Update HC", false),
    NOT_AVAILABLE("Manual Mode", false)
}

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    )

    private val coreReadPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    )

    fun checkSdkAvailability(): Int {
        return try {
            HealthConnectClient.getSdkStatus(context)
        } catch (_: Throwable) {
            HealthConnectClient.SDK_UNAVAILABLE
        }
    }

    suspend fun getConnectionState(): HealthSdkState {
        return when (checkSdkAvailability()) {
            HealthConnectClient.SDK_AVAILABLE -> {
                val client = runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
                    ?: return HealthSdkState.NOT_AVAILABLE
                val granted = runCatching {
                    client.permissionController.getGrantedPermissions()
                }.getOrDefault(emptySet())

                if (granted.containsAll(coreReadPermissions)) {
                    HealthSdkState.CONNECTED
                } else {
                    HealthSdkState.PERMISSIONS_NEEDED
                }
            }
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                HealthSdkState.UPDATE_REQUIRED
            }
            else -> HealthSdkState.NOT_AVAILABLE
        }
    }

    suspend fun readTodaySnapshot(
        date: LocalDate = LocalDate.now(),
        stepGoal: Int,
        fallbackExisting: HealthSnapshotEntity?
    ): HealthSnapshotEntity? {
        if (checkSdkAvailability() != HealthConnectClient.SDK_AVAILABLE) return null
        val client = runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
            ?: return null
        val granted = runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrDefault(emptySet())

        if (granted.isEmpty()) return null

        val zone = ZoneId.systemDefault()
        val startOfDay = date.atStartOfDay(zone).toInstant()
        val endOfDay = date.plusDays(1).atStartOfDay(zone).toInstant().let { end ->
            val now = Instant.now()
            if (end.isAfter(now)) now else end
        }

        if (!endOfDay.isAfter(startOfDay)) return null

        // 1. Steps today
        val stepsPerm = HealthPermission.getReadPermission(StepsRecord::class)
        val totalSteps = if (granted.contains(stepsPerm)) {
            runCatching {
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = StepsRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
                    )
                )
                response.records.sumOf { it.count }.toInt()
            }.getOrDefault(fallbackExisting?.steps ?: 0)
        } else {
            fallbackExisting?.steps ?: 0
        }

        // 2. Sleep hours (sessions ending today, looking back from 18:00 previous evening)
        val sleepPerm = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val sleepHours = if (granted.contains(sleepPerm)) {
            runCatching {
                val sleepWindowStart = date.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, endOfDay)
                    )
                )
                val totalMinutes = response.records.sumOf { record ->
                    Duration.between(record.startTime, record.endTime).toMinutes().coerceAtLeast(0)
                }
                ((totalMinutes / 60.0) * 10.0).roundToInt() / 10.0
            }.getOrDefault(fallbackExisting?.sleepHours ?: 0.0)
        } else {
            fallbackExisting?.sleepHours ?: 0.0
        }

        // 3. Latest Heart Rate (last 48 hours)
        val hrPerm = HealthPermission.getReadPermission(HeartRateRecord::class)
        val latestHr = if (granted.contains(hrPerm)) {
            runCatching {
                val hrStart = endOfDay.minus(Duration.ofHours(48))
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(hrStart, endOfDay)
                    )
                )
                response.records
                    .flatMap { it.samples }
                    .maxByOrNull { it.time }
                    ?.beatsPerMinute
                    ?.toInt()
                    ?: (fallbackExisting?.heartRateBpm ?: 0)
            }.getOrDefault(fallbackExisting?.heartRateBpm ?: 0)
        } else {
            fallbackExisting?.heartRateBpm ?: 0
        }

        // 4. Latest Weight (last 90 days)
        val weightPerm = HealthPermission.getReadPermission(WeightRecord::class)
        val latestWeight = if (granted.contains(weightPerm)) {
            runCatching {
                val weightStart = endOfDay.minus(Duration.ofDays(90))
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(weightStart, endOfDay)
                    )
                )
                val kg = response.records
                    .maxByOrNull { it.time }
                    ?.weight
                    ?.inKilograms
                if (kg != null && kg > 0.0) {
                    (kg * 10.0).roundToInt() / 10.0
                } else {
                    fallbackExisting?.weightKg ?: 0.0
                }
            }.getOrDefault(fallbackExisting?.weightKg ?: 0.0)
        } else {
            fallbackExisting?.weightKg ?: 0.0
        }

        return HealthSnapshotEntity(
            dateIso = date.toString(),
            steps = totalSteps,
            stepGoal = stepGoal,
            sleepHours = sleepHours,
            heartRateBpm = latestHr,
            weightKg = latestWeight,
            source = "Health Connect",
            syncedAtMs = System.currentTimeMillis()
        )
    }

    suspend fun writeWorkoutSession(
        title: String,
        startTimeMs: Long,
        endTimeMs: Long,
        notes: String
    ): Boolean {
        if (checkSdkAvailability() != HealthConnectClient.SDK_AVAILABLE) return false
        val client = runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
            ?: return false
        val writePerm = HealthPermission.getWritePermission(ExerciseSessionRecord::class)
        val granted = runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrDefault(emptySet())

        if (!granted.contains(writePerm)) return false
        if (endTimeMs <= startTimeMs) return false

        return runCatching {
            val startInstant = Instant.ofEpochMilli(startTimeMs)
            val endInstant = Instant.ofEpochMilli(endTimeMs)
            val zone = ZoneId.systemDefault()
            val startOffset = zone.rules.getOffset(startInstant)
            val endOffset = zone.rules.getOffset(endInstant)

            val record = ExerciseSessionRecord(
                startTime = startInstant,
                startZoneOffset = startOffset,
                endTime = endInstant,
                endZoneOffset = endOffset,
                metadata = Metadata.manualEntry(),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT,
                title = title,
                notes = notes
            )
            client.insertRecords(listOf(record))
            true
        }.getOrDefault(false)
    }
}

