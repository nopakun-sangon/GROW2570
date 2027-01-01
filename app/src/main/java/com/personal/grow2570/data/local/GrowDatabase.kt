package com.personal.grow2570.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GoalTaskTemplateEntity::class,
        DailyTaskLogEntity::class,
        QuarterlyMilestoneEntity::class,
        WeeklyReviewEntity::class,
        ExerciseEntity::class,
        WorkoutRoutineEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        HealthSnapshotEntity::class,
        TransactionEntity::class,
        RecurringBillEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GrowDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun healthDao(): HealthDao
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: GrowDatabase? = null

        fun getInstance(context: Context): GrowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GrowDatabase::class.java,
                    "grow_2570.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

