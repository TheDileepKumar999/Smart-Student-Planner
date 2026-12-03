package com.dileepkumar.smartstudentplanner.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dileepkumar.smartstudentplanner.data.dao.*
import com.dileepkumar.smartstudentplanner.data.entities.*

@Database(
    entities = [
        StudentProfileEntity::class,
        SubjectEntity::class,
        TimetableSlotEntity::class,
        AttendanceRecordEntity::class,
        AssignmentEntity::class,
        ExamEntity::class,
        StudySessionEntity::class,
        StudyRoutineEntity::class,
        StudyAlarmEntity::class,
        StudyMaterialEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentProfileDao(): StudentProfileDao
    abstract fun subjectDao(): SubjectDao
    abstract fun timetableDao(): TimetableDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun assignmentDao(): AssignmentDao
    abstract fun examDao(): ExamDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun studyRoutineDao(): StudyRoutineDao
    abstract fun studyAlarmDao(): StudyAlarmDao
    abstract fun studyMaterialDao(): StudyMaterialDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN password TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN profilePhotoPath TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS study_routines (
                        id TEXT NOT NULL PRIMARY KEY,
                        studentId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        subjectId TEXT,
                        subjectName TEXT NOT NULL,
                        subjectColor TEXT NOT NULL DEFAULT '#4F46E5',
                        date INTEGER NOT NULL,
                        dayOfWeek INTEGER NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        goal TEXT NOT NULL,
                        notes TEXT,
                        isCompleted INTEGER NOT NULL DEFAULT 0,
                        hasReminder INTEGER NOT NULL DEFAULT 1,
                        reminderMinutesBefore INTEGER NOT NULL DEFAULT 15,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_routines_studentId ON study_routines(studentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_routines_studentId_date ON study_routines(studentId, date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_routines_studentId_dayOfWeek ON study_routines(studentId, dayOfWeek)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_routines_studentId_isCompleted ON study_routines(studentId, isCompleted)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS study_alarms (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        hour INTEGER NOT NULL,
                        minute INTEGER NOT NULL,
                        repeatDays TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL DEFAULT 1,
                        soundResName TEXT NOT NULL,
                        soundTitle TEXT NOT NULL,
                        vibrate INTEGER NOT NULL DEFAULT 1,
                        snoozeDurationMinutes INTEGER NOT NULL DEFAULT 10,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_alarms_studentId ON study_alarms(studentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_alarms_isEnabled ON study_alarms(isEnabled)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS study_materials (
                        id TEXT NOT NULL PRIMARY KEY,
                        studentId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        originalFileName TEXT NOT NULL,
                        localFilePath TEXT NOT NULL,
                        fileType TEXT NOT NULL DEFAULT 'PDF',
                        fileSizeBytes INTEGER NOT NULL DEFAULT 0,
                        pageCount INTEGER NOT NULL DEFAULT 1,
                        subjectId TEXT,
                        subjectName TEXT NOT NULL DEFAULT 'General',
                        subjectColor TEXT NOT NULL DEFAULT '#4F46E5',
                        lastReadPage INTEGER NOT NULL DEFAULT 1,
                        totalPages INTEGER NOT NULL DEFAULT 1,
                        bookmarks TEXT NOT NULL DEFAULT '',
                        lastOpenedTimestamp INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_materials_studentId ON study_materials(studentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_materials_studentId_subjectName ON study_materials(studentId, subjectName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_materials_studentId_lastOpenedTimestamp ON study_materials(studentId, lastOpenedTimestamp)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_materials ADD COLUMN fileType TEXT NOT NULL DEFAULT 'PDF'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "studenfy_database.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
