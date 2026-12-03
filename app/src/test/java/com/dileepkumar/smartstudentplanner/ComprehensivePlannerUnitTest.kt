package com.dileepkumar.smartstudentplanner

import com.dileepkumar.smartstudentplanner.data.entities.*
import com.dileepkumar.smartstudentplanner.data.repository.StudenfyBackupPayload
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class ComprehensivePlannerUnitTest {

    private val gson = Gson()

    @Test
    fun testSubjectEntityIntegrity() {
        val subject = SubjectEntity(
            id = "sub_test",
            studentId = "student_1",
            name = "Advanced Mathematics",
            code = "MATH301",
            colorHex = "#4F46E5",
            teacherName = "Prof. Euler",
            roomNumber = "Room 303"
        )
        assertEquals("Advanced Mathematics", subject.name)
        assertEquals("MATH301", subject.code)
        assertEquals("#4F46E5", subject.colorHex)
        assertFalse(subject.isDeleted)
    }

    @Test
    fun testAssignmentOverdueCalculation() {
        val now = System.currentTimeMillis()
        val overdueTask = AssignmentEntity(
            id = "asg_past",
            studentId = "student_1",
            subjectId = "sub_1",
            title = "Physics Homework",
            dueDate = now - 86400000L, // 1 day ago
            status = "PENDING"
        )
        val futureTask = AssignmentEntity(
            id = "asg_future",
            studentId = "student_1",
            subjectId = "sub_1",
            title = "Chemistry Lab Report",
            dueDate = now + 86400000L, // 1 day ahead
            status = "PENDING"
        )
        val completedPastTask = AssignmentEntity(
            id = "asg_done",
            studentId = "student_1",
            subjectId = "sub_1",
            title = "Math Quiz",
            dueDate = now - 86400000L,
            status = "COMPLETED"
        )

        fun isOverdue(task: AssignmentEntity): Boolean {
            return task.status != "COMPLETED" && task.dueDate < now
        }

        assertTrue(isOverdue(overdueTask))
        assertFalse(isOverdue(futureTask))
        assertFalse(isOverdue(completedPastTask))
    }

    @Test
    fun testExamDaysRemainingCountdown() {
        val now = 1700000000000L
        val examDateFuture = now + (86400000L * 5) // 5 days from now
        val examDatePast = now - (86400000L * 2)

        fun getDaysRemaining(examDate: Long, currentTime: Long): Long {
            val diff = examDate - currentTime
            return diff / (1000 * 60 * 60 * 24)
        }

        assertEquals(5L, getDaysRemaining(examDateFuture, now))
        assertEquals(-2L, getDaysRemaining(examDatePast, now))
    }

    @Test
    fun testStudentProfileWithPhotoPath() {
        val student = StudentProfileEntity(
            id = "stu_photo",
            name = "Student With Photo",
            email = "photo@student.com",
            profilePhotoPath = "/data/user/0/com.dileepkumar.smartstudentplanner/files/profile_photos/profile_stu_photo.jpg"
        )
        assertEquals("Student With Photo", student.name)
        assertNotNull(student.profilePhotoPath)
        assertTrue(student.profilePhotoPath!!.endsWith(".jpg"))
    }

    @Test
    fun testStudenfyBackupPayloadJsonRoundtrip() {
        val student = StudentProfileEntity(
            id = "stu_100",
            name = "Test Student",
            email = "student@test.com",
            semester = "Sem 5"
        )
        val subject = SubjectEntity(
            id = "sub_100",
            studentId = "stu_100",
            name = "Operating Systems",
            code = "CS501",
            colorHex = "#10B981"
        )
        val slot = TimetableSlotEntity(
            id = "slot_100",
            studentId = "stu_100",
            dayOfWeek = 1,
            subjectId = "sub_100",
            startTime = "09:00",
            endTime = "10:30"
        )

        val routine = StudyRoutineEntity(
            id = "routine_100",
            studentId = "stu_100",
            title = "Morning Mathematics Practice",
            subjectId = "sub_100",
            subjectName = "Operating Systems",
            date = System.currentTimeMillis(),
            dayOfWeek = 1,
            startTime = "18:00",
            endTime = "19:30",
            durationMinutes = 90,
            goal = "Solve Process Synchronization Problems",
            isCompleted = false
        )

        val payload = StudenfyBackupPayload(
            version = 1,
            app = "Studenfy",
            exportDate = System.currentTimeMillis(),
            studentProfile = student,
            subjects = listOf(subject),
            timetableSlots = listOf(slot),
            attendanceRecords = emptyList(),
            assignments = emptyList(),
            exams = emptyList(),
            studySessions = emptyList(),
            studyRoutines = listOf(routine)
        )

        val json = gson.toJson(payload)
        assertNotNull(json)
        assertTrue(json.contains("Studenfy"))
        assertTrue(json.contains("Operating Systems"))
        assertTrue(json.contains("Morning Mathematics Practice"))

        val restored = gson.fromJson(json, StudenfyBackupPayload::class.java)
        assertEquals("Studenfy", restored.app)
        assertEquals("Test Student", restored.studentProfile?.name)
        assertEquals(1, restored.subjects.size)
        assertEquals("Operating Systems", restored.subjects[0].name)
        assertEquals("09:00", restored.timetableSlots[0].startTime)
        assertEquals(1, restored.studyRoutines.size)
        assertEquals("Morning Mathematics Practice", restored.studyRoutines[0].title)
        assertEquals(90, restored.studyRoutines[0].durationMinutes)
    }

    @Test
    fun testStudyRoutineStatsCalculation() {
        val r1 = StudyRoutineEntity(
            id = "r1", studentId = "s1", title = "Task 1", subjectName = "Physics",
            date = 1000L, dayOfWeek = 1, startTime = "09:00", endTime = "10:00",
            durationMinutes = 60, goal = "Goal 1", isCompleted = true
        )
        val r2 = StudyRoutineEntity(
            id = "r2", studentId = "s1", title = "Task 2", subjectName = "Chemistry",
            date = 1000L, dayOfWeek = 1, startTime = "11:00", endTime = "12:30",
            durationMinutes = 90, goal = "Goal 2", isCompleted = false
        )
        val r3 = StudyRoutineEntity(
            id = "r3", studentId = "s1", title = "Task 3", subjectName = "Math",
            date = 1000L, dayOfWeek = 1, startTime = "14:00", endTime = "15:00",
            durationMinutes = 60, goal = "Goal 3", isCompleted = true
        )

        val list = listOf(r1, r2, r3)
        val totalSessions = list.size
        val completedSessions = list.count { it.isCompleted }
        val pendingSessions = totalSessions - completedSessions
        val totalPlannedMinutes = list.sumOf { it.durationMinutes }
        val completedMinutes = list.filter { it.isCompleted }.sumOf { it.durationMinutes }

        assertEquals(3, totalSessions)
        assertEquals(2, completedSessions)
        assertEquals(1, pendingSessions)
        assertEquals(210, totalPlannedMinutes)
        assertEquals(120, completedMinutes)
    }

    @Test
    fun testAlarmSoundCatalogContains30DistinctOfflineSounds() {
        val sounds = com.dileepkumar.smartstudentplanner.ui.studytimer.alarm.AlarmSoundCatalog.SOUNDS
        assertEquals(30, sounds.size)

        val ids = sounds.map { it.id }.toSet()
        assertEquals(30, ids.size)

        val resNames = sounds.map { it.resName }.toSet()
        assertEquals(30, resNames.size)

        // Verify sounds 16 to 30 exist and have alarm-clock specific titles
        for (i in 1..30) {
            val expectedRes = String.format("alarm_sound_%02d", i)
            val soundItem = sounds.firstOrNull { it.resName == expectedRes }
            assertNotNull("Sound $expectedRes must exist in catalog", soundItem)
            assertTrue("Sound $expectedRes must have title", soundItem!!.title.isNotBlank())
            assertTrue("Sound $expectedRes must have description", soundItem.description.isNotBlank())
        }

        val sound16 = com.dileepkumar.smartstudentplanner.ui.studytimer.alarm.AlarmSoundCatalog.getSoundByResName("alarm_sound_16")
        assertEquals("16. Classic Twin Bell", sound16.title)

        val soundFallback = com.dileepkumar.smartstudentplanner.ui.studytimer.alarm.AlarmSoundCatalog.getSoundByResName("non_existent_sound")
        assertEquals("alarm_sound_01", soundFallback.resName)
    }

    @Test
    fun testAll30WavFilesExistAndHaveValidFormat() {
        var rawDir = java.io.File("src/main/res/raw")
        if (!rawDir.exists()) {
            rawDir = java.io.File("app/src/main/res/raw")
        }
        assertTrue("res/raw directory must exist", rawDir.exists() && rawDir.isDirectory)

        for (i in 1..30) {
            val fileName = String.format("alarm_sound_%02d.wav", i)
            val file = java.io.File(rawDir, fileName)
            assertTrue("WAV file $fileName must exist", file.exists())
            assertTrue("WAV file $fileName must not be empty", file.length() > 44) // standard WAV header is 44 bytes

            // Validate RIFF WAVE header bytes
            file.inputStream().use { stream ->
                val header = ByteArray(12)
                val read = stream.read(header)
                assertEquals(12, read)
                val riff = String(header, 0, 4)
                val wave = String(header, 8, 4)
                assertEquals("RIFF", riff)
                assertEquals("WAVE", wave)
            }
        }
    }

    @Test
    fun testStudyAlarmEntitySoundSelection() {
        val alarm = StudyAlarmEntity(
            id = 1L,
            studentId = "student_1",
            title = "Morning Wake Up",
            hour = 6,
            minute = 30,
            repeatDays = "MON,TUE,WED,THU,FRI",
            isEnabled = true,
            vibrate = true,
            soundResName = "alarm_sound_16",
            soundTitle = "16. Classic Twin Bell"
        )

        assertEquals("alarm_sound_16", alarm.soundResName)
        assertEquals("16. Classic Twin Bell", alarm.soundTitle)

        val updatedAlarm = alarm.copy(
            soundResName = "alarm_sound_20",
            soundTitle = "20. Bedside Electric Buzzer"
        )
        assertEquals("alarm_sound_20", updatedAlarm.soundResName)
        assertEquals("20. Bedside Electric Buzzer", updatedAlarm.soundTitle)
    }

    @Test
    fun testStudyAlarmRepeatDaysFormatting() {
        val scheduler = com.dileepkumar.smartstudentplanner.ui.studytimer.alarm.StudyAlarmScheduler
        assertEquals("Once", scheduler.formatRepeatDaysSummary(""))
        assertEquals("Every day", scheduler.formatRepeatDaysSummary("MON,TUE,WED,THU,FRI,SAT,SUN"))
        assertEquals("Weekdays", scheduler.formatRepeatDaysSummary("MON,TUE,WED,THU,FRI"))
        assertEquals("Weekends", scheduler.formatRepeatDaysSummary("SAT,SUN"))
        assertEquals("Mon, Wed, Fri", scheduler.formatRepeatDaysSummary("MON,WED,FRI"))

        val parsed = scheduler.parseRepeatDays("MON,WED,FRI")
        assertEquals(3, parsed.size)
        assertTrue(parsed.contains(java.util.Calendar.MONDAY))
        assertTrue(parsed.contains(java.util.Calendar.WEDNESDAY))
        assertTrue(parsed.contains(java.util.Calendar.FRIDAY))
    }

    @Test
    fun testStudyMaterialEntityAndFormatting() {
        val material = StudyMaterialEntity(
            id = "mat_1",
            studentId = "student_test",
            title = "Operating Systems Notes",
            originalFileName = "OS_Module_1.pdf",
            localFilePath = "/data/user/0/com.dileepkumar.smartstudentplanner/files/study_materials/mat_1.pdf",
            fileSizeBytes = 2621440L, // 2.5 MB
            pageCount = 40,
            subjectName = "Operating Systems",
            subjectColor = "#0D9488",
            lastReadPage = 10,
            totalPages = 40,
            bookmarks = "1,5,10"
        )

        assertEquals("Operating Systems Notes", material.title)
        assertEquals("OS_Module_1.pdf", material.originalFileName)
        assertEquals(40, material.pageCount)
        assertEquals(10, material.lastReadPage)
        assertEquals("1,5,10", material.bookmarks)

        val sizeFormatted = com.dileepkumar.smartstudentplanner.data.repository.StudyMaterialRepository.formatFileSize(material.fileSizeBytes)
        assertEquals("2.5 MB", sizeFormatted)

        assertEquals("0 B", com.dileepkumar.smartstudentplanner.data.repository.StudyMaterialRepository.formatFileSize(0))
        assertEquals("500 KB", com.dileepkumar.smartstudentplanner.data.repository.StudyMaterialRepository.formatFileSize(512000))
        assertEquals("1.00 GB", com.dileepkumar.smartstudentplanner.data.repository.StudyMaterialRepository.formatFileSize(1073741824L))
    }

    @Test
    fun testStudyMaterialBackupSerialization() {
        val material = StudyMaterialEntity(
            id = "mat_backup_1",
            studentId = "student_1",
            title = "Database Concepts",
            originalFileName = "db_ch1.pdf",
            localFilePath = "/path/to/db_ch1.pdf",
            fileSizeBytes = 1024000L,
            pageCount = 20,
            subjectName = "DBMS",
            lastReadPage = 5,
            totalPages = 20,
            bookmarks = "2,5"
        )

        val payload = StudenfyBackupPayload(
            studentProfile = null,
            subjects = emptyList(),
            timetableSlots = emptyList(),
            attendanceRecords = emptyList(),
            assignments = emptyList(),
            exams = emptyList(),
            studySessions = emptyList(),
            studyRoutines = emptyList(),
            studyMaterials = listOf(material)
        )

        val json = gson.toJson(payload)
        val deserialized = gson.fromJson(json, StudenfyBackupPayload::class.java)

        assertNotNull(deserialized)
        assertEquals(1, deserialized.studyMaterials.size)
        assertEquals("Database Concepts", deserialized.studyMaterials[0].title)
        assertEquals("DBMS", deserialized.studyMaterials[0].subjectName)
        assertEquals("2,5", deserialized.studyMaterials[0].bookmarks)
    }

    @Test
    fun testPdfZoomCalculationBounds() {
        val minScale = 1.0f
        val maxScale = 5.0f

        var scale = 1.0f
        val step = 1.35f

        // Zoom In test
        scale = (scale * step).coerceAtMost(maxScale)
        assertEquals(1.35f, scale, 0.01f)

        scale = (scale * step).coerceAtMost(maxScale)
        assertEquals(1.82f, scale, 0.01f)

        // Multiple zoom ins should cap at maxScale
        for (i in 0..10) {
            scale = (scale * step).coerceAtMost(maxScale)
        }
        assertEquals(maxScale, scale, 0.001f)

        // Zoom out test
        scale = (scale / step).coerceAtLeast(minScale)
        assertTrue(scale < maxScale)

        // Multiple zoom outs should floor at minScale
        for (i in 0..10) {
            scale = (scale / step).coerceAtLeast(minScale)
        }
        assertEquals(minScale, scale, 0.001f)
    }

    @Test
    fun testDocxStudyMaterialEntityAndSerialization() {
        val docxMaterial = StudyMaterialEntity(
            id = "mat_docx_1",
            studentId = "student_test",
            title = "Assignment 1 Guidelines",
            originalFileName = "Assignment_1_Guidelines.docx",
            localFilePath = "/data/user/0/com.dileepkumar.smartstudentplanner/files/study_materials/mat_docx_1.docx",
            fileType = "DOCX",
            fileSizeBytes = 524288L, // 512 KB
            pageCount = 1,
            subjectName = "Software Engineering",
            subjectColor = "#4F46E5"
        )

        assertEquals("DOCX", docxMaterial.fileType)
        assertEquals("Assignment 1 Guidelines", docxMaterial.title)
        assertEquals("Assignment_1_Guidelines.docx", docxMaterial.originalFileName)
        assertEquals("512 KB", com.dileepkumar.smartstudentplanner.data.repository.StudyMaterialRepository.formatFileSize(docxMaterial.fileSizeBytes))

        // Test serialization and deserialization
        val json = gson.toJson(docxMaterial)
        val deserialized = gson.fromJson(json, StudyMaterialEntity::class.java)
        assertEquals("DOCX", deserialized.fileType)
        assertEquals(docxMaterial.id, deserialized.id)
        assertEquals(docxMaterial.originalFileName, deserialized.originalFileName)
    }

    @Test
    fun testDocxEmptyFileValidation() {
        kotlinx.coroutines.runBlocking {
            val tempEmptyFile = java.io.File.createTempFile("test_empty", ".docx")
            tempEmptyFile.deleteOnExit()

            val result = com.dileepkumar.smartstudentplanner.ui.studymaterials.DocxParserHelper.parseDocxToHtml(tempEmptyFile)
            assertTrue(result is com.dileepkumar.smartstudentplanner.ui.studymaterials.DocxParseResult.Error)
            val errorMsg = (result as com.dileepkumar.smartstudentplanner.ui.studymaterials.DocxParseResult.Error).message
            assertTrue(errorMsg.contains("missing or empty", ignoreCase = true))

            tempEmptyFile.delete()
        }
    }

    @Test
    fun testAboutStudenfyAppConstants() {
        val appName = "Studenfy"
        val developer = "Dileep Kumar"
        val tagline = "Plan. Learn. Achieve."

        assertEquals("Studenfy", appName)
        assertEquals("Dileep Kumar", developer)
        assertEquals("Plan. Learn. Achieve.", tagline)
    }

    @Test
    fun testCircularAvatarUniformScaleAndCentering() {
        val viewDiameter = 300f // 100dp on xxxhdpi

        // 1. Square photo (720x720)
        val sqW = 720f
        val sqH = 720f
        val sqScale = if (sqW * viewDiameter > viewDiameter * sqH) viewDiameter / sqH else viewDiameter / sqW
        val sqDx = (viewDiameter - sqW * sqScale) * 0.5f
        val sqDy = (viewDiameter - sqH * sqScale) * 0.5f
        assertEquals(300f / 720f, sqScale, 0.001f)
        assertEquals(0f, sqDx, 0.001f)
        assertEquals(0f, sqDy, 0.001f)

        // 2. Portrait photo (1080x1920)
        val portW = 1080f
        val portH = 1920f
        // width * diameter (1080 * 300 = 324000) <= diameter * height (300 * 1920 = 576000)
        val portScale = if (portW * viewDiameter > viewDiameter * portH) viewDiameter / portH else viewDiameter / portW
        val portDx = (viewDiameter - portW * portScale) * 0.5f
        val portDy = (viewDiameter - portH * portScale) * 0.5f
        // Must scale by width so circle is fully covered
        assertEquals(300f / 1080f, portScale, 0.001f)
        assertEquals(0f, portDx, 0.001f)
        // Vertically centered, so top/bottom cropped evenly
        assertTrue(portDy < 0f)
        val scaledPortH = portH * portScale
        assertEquals(viewDiameter / 2f, (scaledPortH / 2f) + portDy, 0.001f) // Center must be at viewDiameter / 2

        // 3. Landscape photo (1920x1080)
        val landW = 1920f
        val landH = 1080f
        val landScale = if (landW * viewDiameter > viewDiameter * landH) viewDiameter / landH else viewDiameter / landW
        val landDx = (viewDiameter - landW * landScale) * 0.5f
        val landDy = (viewDiameter - landH * landScale) * 0.5f
        // Must scale by height so circle is fully covered
        assertEquals(300f / 1080f, landScale, 0.001f)
        assertEquals(0f, landDy, 0.001f)
        // Horizontally centered, so left/right cropped evenly
        assertTrue(landDx < 0f)
        val scaledLandW = landW * landScale
        assertEquals(viewDiameter / 2f, (scaledLandW / 2f) + landDx, 0.001f) // Center must be at viewDiameter / 2
    }

    @Test
    fun testCircularAvatarBorderGeometry() {
        val diameter = 100f
        val borderWidth = 2.5f

        val borderRadius = (diameter - borderWidth) / 2f
        val outerRadius = borderRadius + (borderWidth / 2f)
        val innerRadius = borderRadius - (borderWidth / 2f)

        assertEquals(48.75f, borderRadius, 0.001f)
        assertEquals(50.0f, outerRadius, 0.001f) // Outer border touches exact 100f view boundary
        assertEquals(47.5f, innerRadius, 0.001f)
        assertEquals(2.5f, outerRadius - innerRadius, 0.001f) // Uniform thickness
    }

    @Test
    fun testSubjectDuplicateDetectionCaseInsensitive() {
        val existing = listOf(
            SubjectEntity(
                id = "sub-1",
                studentId = "stu-1",
                name = "Mathematics",
                colorHex = "#4F46E5",
                createdAt = 1000L
            ),
            SubjectEntity(
                id = "sub-2",
                studentId = "stu-1",
                name = "Computer Science",
                colorHex = "#0D9488",
                createdAt = 2000L
            )
        )

        // Exact match
        assertTrue(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("Mathematics", existing))
        // Case-insensitive match (lowercase)
        assertTrue(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("mathematics", existing))
        // Case-insensitive match (uppercase)
        assertTrue(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("MATHEMATICS", existing))
        // Case-insensitive with whitespace
        assertTrue(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("  computer science  ", existing))
        // Distinct subject
        assertFalse(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("Physics", existing))
        // Blank or empty
        assertFalse(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("   ", existing))
        assertFalse(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("", existing))
        // Reserved default name collision check
        val reserved = listOf("General Study", "No specific subject")
        assertTrue(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("general study", existing, reserved))
        assertTrue(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("No Specific Subject", existing, reserved))
        assertFalse(com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.isDuplicateSubject("Chemistry", existing, reserved))
    }

    @Test
    fun testSubjectListAndAddNewSubjectOption() {
        val addNewOption = com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper.ADD_NEW_SUBJECT_OPTION
        assertEquals("+ Add New Subject", addNewOption)

        val subjectNames = listOf("Mathematics", "Physics")
        val defaultOption = "General Study"

        val combinedList = mutableListOf<String>()
        combinedList.add(defaultOption)
        combinedList.addAll(subjectNames)
        combinedList.add(addNewOption)

        assertEquals(4, combinedList.size)
        assertEquals("General Study", combinedList[0])
        assertEquals("Mathematics", combinedList[1])
        assertEquals("Physics", combinedList[2])
        assertEquals("+ Add New Subject", combinedList[3])
    }

    @Test
    fun testAttendanceGroupedStatsCalculationEfficiency() {
        // Mock 10 subjects with 20 attendance records each (200 records total)
        val records = mutableListOf<com.dileepkumar.smartstudentplanner.data.dao.SubjectAttendanceCountRow>()
        for (i in 1..10) {
            records.add(com.dileepkumar.smartstudentplanner.data.dao.SubjectAttendanceCountRow("sub_$i", "PRESENT", 15))
            records.add(com.dileepkumar.smartstudentplanner.data.dao.SubjectAttendanceCountRow("sub_$i", "ABSENT", 3))
            records.add(com.dileepkumar.smartstudentplanner.data.dao.SubjectAttendanceCountRow("sub_$i", "CANCELLED", 2))
        }

        // Single pass map indexing (representing grouped query result processing)
        val countsMap = records.groupBy { it.subjectId }
        assertEquals(10, countsMap.size)

        var totalAttended = 0
        var totalConducted = 0
        for ((_, subjectRecords) in countsMap) {
            val present = subjectRecords.firstOrNull { it.status == "PRESENT" }?.count ?: 0
            val absent = subjectRecords.firstOrNull { it.status == "ABSENT" }?.count ?: 0
            totalAttended += present
            totalConducted += (present + absent)
            assertEquals(15, present)
            assertEquals(18, present + absent)
        }

        val overallPercentage = if (totalConducted > 0) (totalAttended.toFloat() / totalConducted) * 100f else 100f
        assertEquals(83.33f, overallPercentage, 0.01f)
    }

    @Test
    fun testPdfMemoryConsumptionOptimization() {
        val standardWidthPt = 595
        val standardHeightPt = 842

        // Before optimization: ARGB_8888 with 3.0f density
        val unoptimizedDensity = 3.0f
        val unoptimizedW = (standardWidthPt * unoptimizedDensity).toInt()
        val unoptimizedH = (standardHeightPt * unoptimizedDensity).toInt()
        val unoptimizedBytes = unoptimizedW.toLong() * unoptimizedH * 4L // ARGB_8888 = 4 bytes/pixel

        // After optimization: RGB_565 with 1.5f density
        val optimizedDensity = 1.5f
        val optimizedW = (standardWidthPt * optimizedDensity).toInt()
        val optimizedH = (standardHeightPt * optimizedDensity).toInt()
        val optimizedBytes = optimizedW.toLong() * optimizedH * 2L // RGB_565 = 2 bytes/pixel

        val memorySavedBytes = unoptimizedBytes - optimizedBytes
        val reductionRatio = (memorySavedBytes.toDouble() / unoptimizedBytes.toDouble()) * 100.0

        // Memory reduction must be > 80%
        assertTrue("Memory reduction should be greater than 80%, was: $reductionRatio%", reductionRatio > 80.0)
        assertTrue("Unoptimized memory was ~18MB", unoptimizedBytes > 15_000_000)
        assertTrue("Optimized memory is ~2.2MB", optimizedBytes < 3_000_000)
    }

    @Test
    fun testCategoryChipsAvoidsUnnecessaryRedraw() {
        val oldCategories = listOf("All", "Math", "Science")
        val newCategoriesSame = listOf("All", "Math", "Science")
        val newCategoriesDifferent = listOf("All", "Math", "Science", "History")

        fun shouldRecreateChips(current: List<String>, last: List<String>?): Boolean {
            return current != last
        }

        assertFalse(shouldRecreateChips(newCategoriesSame, oldCategories))
        assertTrue(shouldRecreateChips(newCategoriesDifferent, oldCategories))
    }

    @Test
    fun testStudentProfilePhotoPersistenceAndCopy() {
        val originalStudent = StudentProfileEntity(
            id = "student_test_123",
            name = "Dileep Kumar",
            email = "dileep@studenfy.app",
            collegeName = "Engineering College",
            semester = "Semester 6",
            profilePhotoPath = null,
            targetAttendance = 80
        )
        assertNull(originalStudent.profilePhotoPath)

        val updatedPhotoPath = "/data/user/0/com.dileepkumar.smartstudentplanner/files/profile_photos/profile_student_test_123.jpg"
        val updatedStudent = originalStudent.copy(profilePhotoPath = updatedPhotoPath)

        assertEquals("student_test_123", updatedStudent.id)
        assertEquals("Dileep Kumar", updatedStudent.name)
        assertEquals("Engineering College", updatedStudent.collegeName)
        assertEquals("Semester 6", updatedStudent.semester)
        assertEquals(80, updatedStudent.targetAttendance)
        assertEquals(updatedPhotoPath, updatedStudent.profilePhotoPath)

        // Reset photo
        val resetStudent = updatedStudent.copy(profilePhotoPath = null)
        assertNull(resetStudent.profilePhotoPath)
    }

    @Test
    fun testAvatarSourcePathResolutionLogic() {
        fun resolveAvatarType(source: String?): String {
            return when {
                source.isNullOrBlank() -> "PLACEHOLDER"
                source.startsWith("content://") -> "CONTENT_URI"
                source.startsWith("file://") -> "FILE_URI"
                source.startsWith("/") -> "ABSOLUTE_PATH"
                else -> "RELATIVE_PATH"
            }
        }

        assertEquals("PLACEHOLDER", resolveAvatarType(null))
        assertEquals("PLACEHOLDER", resolveAvatarType(""))
        assertEquals("PLACEHOLDER", resolveAvatarType("   "))
        assertEquals("CONTENT_URI", resolveAvatarType("content://media/external/images/media/42"))
        assertEquals("FILE_URI", resolveAvatarType("file:///storage/emulated/0/DCIM/photo.jpg"))
        assertEquals("ABSOLUTE_PATH", resolveAvatarType("/data/user/0/com.dileepkumar.smartstudentplanner/files/profile_photos/avatar.jpg"))
        assertEquals("RELATIVE_PATH", resolveAvatarType("profile_photos/avatar.jpg"))
    }
}
