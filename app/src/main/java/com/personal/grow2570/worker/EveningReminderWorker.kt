package com.personal.grow2570.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.personal.grow2570.data.local.CheckInStatus
import com.personal.grow2570.data.local.GrowDatabase
import com.personal.grow2570.data.preferences.AppPreferences
import com.personal.grow2570.ui.MainActivity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class EveningReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        if (!prefs.settings.value.eveningReminderEnabled) {
            return Result.success()
        }

        val db = GrowDatabase.getInstance(applicationContext)
        val todayIso = LocalDate.now().toString()

        val templates = db.taskDao().getAllTemplatesOnce()
            .filter { it.isActive && (it.isRecurringDaily || it.specificDateIso == todayIso) }
        val logs = db.taskDao().getLogsForDateOnce(todayIso)
        val completedTemplateIds = logs
            .filter { it.status != CheckInStatus.PENDING }
            .map { it.templateId }
            .toSet()

        val unloggedTasks = templates.count { it.id !in completedTemplateIds }
        val todayTxCount = db.financeDao().countTransactionsForDate(todayIso)

        if (unloggedTasks > 0 || todayTxCount == 0) {
            GrowNotificationHelper.showEveningCheckInNotification(
                context = applicationContext,
                pendingTasks = unloggedTasks,
                hasNoExpensesYet = todayTxCount == 0
            )
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "grow2570_evening_checkin_reminder"

        fun scheduleDaily2100(context: Context) {
            val now = LocalDateTime.now()
            var next2100 = now.toLocalDate().atTime(21, 0)
            if (!next2100.isAfter(now)) {
                next2100 = next2100.plusDays(1)
            }
            val initialDelayMinutes = Duration.between(now, next2100).toMinutes().coerceAtLeast(5)

            val workRequest = PeriodicWorkRequestBuilder<EveningReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }
    }
}

object GrowNotificationHelper {
    private const val CHANNEL_REMINDER = "grow2570_evening_reminder"
    private const val CHANNEL_REST_TIMER = "grow2570_rest_timer"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER,
            "สรุปเป้าหมายประจำวัน (21:00)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "แจ้งเตือนเบาๆ ตอนค่ำหากยังไม่ได้เช็กอินเป้าหมายหรือบันทึกรายจ่าย"
        }

        val restChannel = NotificationChannel(
            CHANNEL_REST_TIMER,
            "ตัวจับเวลาพักเซ็ต (Rest Timer)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "แจ้งเตือนเมื่อครบเวลาพักเซ็ตออกกำลังกาย"
        }

        nm.createNotificationChannel(reminderChannel)
        nm.createNotificationChannel(restChannel)
    }

    fun vibrateRestComplete(context: Context) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 220, 120, 280), -1)
            )
        }
    }

    fun showRestTimerFinishedNotification(context: Context) {
        vibrateRestComplete(context)
        if (!canPostNotification(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            201,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REST_TIMER)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("💪 ครบเวลาพักเซ็ตแล้ว!")
            .setContentText("พร้อมลุยเซ็ตถัดไปได้เลย")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(2570_02, notification)
    }

    fun showEveningCheckInNotification(
        context: Context,
        pendingTasks: Int,
        hasNoExpensesYet: Boolean
    ) {
        if (!canPostNotification(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val detail = buildString {
            if (pendingTasks > 0) append("เหลือเป้าหมาย $pendingTasks ข้อ (โหมดขั้นต่ำก็นับ Streak!) ")
            if (hasNoExpensesYet) append("• อย่าลืมจดรายจ่ายวันนี้")
        }.trim()

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(android.R.drawable.ic_menu_today)
            .setContentTitle("🌱 GROW 2570 — เช็กอินก่อนนอน 30 วินาที")
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(2570_01, notification)
    }

    private fun canPostNotification(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}

