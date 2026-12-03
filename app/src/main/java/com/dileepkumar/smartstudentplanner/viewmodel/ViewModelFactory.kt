package com.dileepkumar.smartstudentplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.data.repository.*

class ViewModelFactory(private val application: StudenfyApplication) : ViewModelProvider.Factory {

    private val studentRepo: StudentRepository
        get() = application.studentRepository
    private val subjectRepo by lazy {
        SubjectRepository(application.database.subjectDao())
    }
    private val timetableRepo by lazy {
        TimetableRepository(application.database.timetableDao())
    }
    private val attendanceRepo by lazy {
        AttendanceRepository(application.database.attendanceDao(), application.database.subjectDao())
    }
    private val assignmentRepo by lazy {
        AssignmentRepository(application.database.assignmentDao())
    }
    private val examRepo by lazy {
        ExamRepository(application.database.examDao())
    }
    private val studyTimerRepo by lazy {
        StudyTimerRepository(application.database.studySessionDao())
    }
    private val studyAlarmRepo by lazy {
        StudyAlarmRepository(application, application.database.studyAlarmDao())
    }
    private val backupRestoreRepo by lazy {
        BackupRestoreRepository(application, application.database)
    }
    private val studyRoutineRepo by lazy {
        StudyRoutineRepository(application.database.studyRoutineDao())
    }
    private val studyMaterialRepo by lazy {
        StudyMaterialRepository(application.database.studyMaterialDao())
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(studentRepo) as T
            }
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(
                    studentRepo,
                    timetableRepo,
                    attendanceRepo,
                    assignmentRepo,
                    examRepo,
                    studyMaterialRepo,
                    subjectRepo,
                    application.preferencesRepository
                ) as T
            }
            modelClass.isAssignableFrom(SubjectViewModel::class.java) -> {
                SubjectViewModel(studentRepo, subjectRepo) as T
            }
            modelClass.isAssignableFrom(TimetableViewModel::class.java) -> {
                TimetableViewModel(studentRepo, timetableRepo, subjectRepo) as T
            }
            modelClass.isAssignableFrom(AttendanceViewModel::class.java) -> {
                AttendanceViewModel(studentRepo, attendanceRepo, subjectRepo, application.preferencesRepository) as T
            }
            modelClass.isAssignableFrom(TaskViewModel::class.java) -> {
                TaskViewModel(studentRepo, assignmentRepo, examRepo, subjectRepo) as T
            }
            modelClass.isAssignableFrom(StudyTimerViewModel::class.java) -> {
                StudyTimerViewModel(studentRepo, studyTimerRepo, subjectRepo, studyAlarmRepo) as T
            }
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> {
                ProfileViewModel(studentRepo) as T
            }
            modelClass.isAssignableFrom(StudyRoutineViewModel::class.java) -> {
                StudyRoutineViewModel(studentRepo, studyRoutineRepo, subjectRepo, application) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(studentRepo, application.preferencesRepository, backupRestoreRepo) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
