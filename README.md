# Studenfy — Smart Student Planner (Native Android App)

**Studenfy** is a complete, modern, professional student planner built exclusively with **Kotlin**, **XML layouts**, **Android Jetpack**, and **Material Design 3**.

It operates **100% offline-first and privately** using a robust Room SQLite database. All accounts, timetable slots, attendance, assignments, and study sessions are managed locally with zero reliance on external API keys or third-party cloud services.

---

## 📱 Features Overview

1. **Student Account & Authentication**:
   - Instant **Guest Mode**: Start managing your academics right away without creating an account.
   - **Local Student Profiles**: Email & password registration, sign-in, and password reset managed securely on-device via Room SQLite.
   - Complete profile management (Full Name, College/School, Semester, Target Attendance %).

2. **My Subjects**:
   - Add, edit, search, and delete subjects.
   - Fields: Subject Name, Subject Code, Teacher Name, Room Number, Color Hex (with 10-preset palette), and Notes.
   - Deletion safety: Clean confirmation dialogs with cascading cleanup.

3. **Fully Customizable Timetable**:
   - Monday through Sunday day selector tabs.
   - Add multiple classes per day with start and end timings.
   - Material time picker dialogs.
   - **Overlap Validation**: Intelligent warning if a newly created or edited class conflicts with an existing slot.
   - **Copy Day Schedule**: One-click copy of an entire day's schedule to another day.
   - **Holidays & Days Off**: Mark any day as a holiday with visual indicators.

4. **Home Dashboard (Real Data)**:
   - Dynamic greeting with student name and formatted date.
   - **Next Up**: Highlights the next upcoming class of the day.
   - **Key Metrics**: Today's classes count, overall attendance percentage, pending assignments count.
   - **Quick Actions**: Shortcuts to add a subject, schedule a class, create a task, or start the timer.
   - **Today's Classes**: Chronologically sorted list of today's schedule with live status chips (Completed, Now, Upcoming).
   - **Tomorrow's Preview**: Snapshot of tomorrow's schedule and due tasks.

5. **Attendance Tracker**:
   - Mark **Present**, **Absent**, or **Leave** per subject and date.
   - **Unrecorded** state preserved: Unmarked classes are never counted as absent.
   - Subject-wise percentage and progress bars.
   - Target attendance threshold indicator and warning banner when attendance falls below goal.
   - Full chronological attendance log history with ability to delete/unrecord entries.

6. **Tasks & Exams Planner**:
   - **Assignments**: Due dates, priorities (Low, Medium, High), status toggle (Pending, Completed with strikethrough), and Overdue alert chips.
   - **Exams**: Subject, date & time, duration, room number, syllabus notes, and automatic days-remaining countdown chips ("X days left", "Today!").

7. **Study Focus Timer**:
   - **Pomodoro Mode** (25 min focus / 5 min break), Short focus (15m), Deep work (50m), or Custom durations.
   - Circular progress countdown with digital timer.
   - Toggles: Start, Pause, Resume, Reset.
   - Optional subject tagging for study sessions.
   - Automatic recording of completed focus sessions and daily focused time stats.

8. **Smart Notifications & Reminders**:
   - **Daily Briefing (8:00 PM)**: WorkManager notification summarizing tomorrow's classes and deadlines.
   - Configurable briefing time and quiet hours in Settings.
   - Android 13+ runtime notification permission handling.
   - Boot receiver (`BOOT_COMPLETED`) to reschedule background workers.

9. **Backup & Restore (Storage Access Framework)**:
   - Export all student data to a portable JSON backup file.
   - Restore from backup with **Merge** or **Replace All** options.
   - Schema validation and duplicate record isolation.

10. **Appearance & Settings**:
    - Light Mode, Dark Mode, and System Theme defaults.
    - Cloud Sync manual trigger with live status feedback.
    - Built-in Privacy Policy and About App dialogs.

---

## 🛠️ Tech Stack & SDK Configuration

- **Language**: Kotlin 2.0.21
- **UI Framework**: XML Layouts (ConstraintLayout, CoordinatorLayout, NestedScrollView, Material Design 3)
- **Architecture**: MVVM (Model-View-ViewModel) + ViewBinding + Flow/LiveData
- **Compile SDK**: 35
- **Target SDK**: 35
- **Min SDK**: 26 (Android 8.0+)
- **Room Database**: 2.6.1 with KSP (Kotlin Symbol Processing)
- **Navigation Component**: 2.8.4
- **WorkManager**: 2.10.0
- **DataStore Preferences**: 1.1.1
- **Firebase BOM**: 33.7.0 (Firebase Auth, Cloud Firestore)
- **JSON Serialization**: Gson 2.11.0

---

## 📁 Project Architecture & Structure

```
app/src/main/
├── AndroidManifest.xml
├── java/com/dileepkumar/smartstudentplanner/
│   ├── StudenfyApplication.kt          # Application initialization, theme, DB & notification channels
│   ├── MainActivity.kt                 # Single Activity hosting BottomNav and NavHostFragment
│   ├── data/
│   │   ├── database/AppDatabase.kt     # Room database singleton
│   │   ├── entities/                   # Room entities (Student, Subject, Timetable, Attendance, etc.)
│   │   ├── dao/                        # Room DAOs with Flow & Coroutines
│   │   ├── models/RelationModels.kt    # Relations (@Embedded, @Relation POJOs)
│   │   └── repository/                 # Repositories (Student, Subject, Timetable, Attendance, etc.)
│   ├── viewmodel/                      # ViewModels & ViewModelFactory
│   ├── ui/
│   │   ├── auth/                       # Splash, Welcome, Login, SignUp
│   │   ├── dashboard/                  # DashboardFragment & TodayClassesAdapter
│   │   ├── subjects/                   # SubjectsFragment & SubjectAdapter
│   │   ├── timetable/                  # TimetableFragment & TimetableAdapter
│   │   ├── attendance/                 # AttendanceFragment & Adapters
│   │   ├── tasks/                      # TasksContainerFragment & Adapters
│   │   ├── studytimer/                 # StudyTimerFragment & StudySessionAdapter
│   │   ├── profile/                    # ProfileFragment
│   │   └── settings/                   # SettingsFragment
│   ├── notifications/                  # NotificationHelper, NotificationScheduler, AlarmReceiver
│   ├── workers/                        # DailyBriefingWorker (WorkManager)
│   └── utils/                          # DateTimeUtils, ColorUtils, Constants
└── res/
    ├── layout/                         # XML Layouts for all screens and dialogs
    ├── drawable/                       # Vector assets & icons
    ├── menu/                           # Bottom navigation menu
    ├── navigation/                     # Navigation Graph (nav_graph.xml)
    └── values/                         # Colors, Strings, Material3 Themes (Day & Night)
```

---

## 🚀 How to Run the App

### Prerequisites
1. Install **Android Studio** (Koala / Ladybug or newer).
2. Ensure **JDK 17** or **JDK 21** is selected as the Gradle JDK in Android Studio (`Settings -> Build, Execution, Deployment -> Build Tools -> Gradle`).

### Running in Android Studio
1. Open Android Studio and choose **Open Project**.
2. Select the directory: `SmartStudentPlanner`.
3. Wait for Gradle Sync to complete.
4. Select an **Android Emulator** (API 26 to 35) or connect a physical device via USB debugging.
5. Click **Run 'app'** (Green play button ▶).

### Running via Terminal
To build and install on a connected device or emulator:
```bash
# Debug APK build & install
./gradlew installDebug
```

---

## 🔥 Optional Firebase Cloud Sync Setup

Studenfy is designed to work **completely offline** by default without requiring Firebase. If you wish to connect your own Firebase project for cloud synchronization:

1. Go to the [Firebase Console](https://console.firebase.google.com/).
2. Create a new Firebase project (e.g. `Studenfy`).
3. Add an Android app with Package Name: `com.dileepkumar.smartstudentplanner`.
4. Download the `google-services.json` file.
5. Replace the placeholder file at `app/google-services.json` with your downloaded file.
6. In Firebase Console:
   - Enable **Authentication** -> **Email/Password**.
   - Enable **Cloud Firestore** -> Create Database.
7. Deploy the included Firestore Security Rules (`firestore.rules`):
   ```bash
   firebase deploy --only firestore:rules
   ```

---

## 📦 Building Release APK & App Bundle (AAB)

### 1. Build Debug APK
```bash
./gradlew assembleDebug
```
Output location:
`app/build/outputs/apk/debug/app-debug.apk`

### 2. Build Release APK
```bash
./gradlew assembleRelease
```
Output location:
`app/build/outputs/apk/release/app-release-unsigned.apk`

### 3. Build Google Play Release Bundle (AAB)
```bash
./gradlew bundleRelease
```
Output location:
`app/build/outputs/bundle/release/app-release.aab`

---

## 🛡️ Google Play Release & Security Checklist

1. **Sign the App Bundle**:
   - Generate a Keystore file using Android Studio (`Build -> Generate Signed Bundle / APK`).
   - Configure signing in `app/build.gradle.kts` via environment variables or a local `keystore.properties` file (never commit your keystore passwords to git).
2. **Permissions**:
   - Only standard, safe permissions are declared: `INTERNET`, `POST_NOTIFICATIONS`, `ACCESS_NETWORK_STATE`, and `RECEIVE_BOOT_COMPLETED`.
   - No sensitive runtime storage permissions needed (Android Storage Access Framework is used for backup export/import).
3. **Data Safety Section**:
   - Disclose that student data is stored locally on device.
   - Disclose that Firebase Auth collects email addresses for account authentication if cloud sync is enabled.
   - Mention that data is encrypted in transit (HTTPS/TLS) and can be deleted upon request or by clearing app data.

---

## 🧪 Testing

Run all unit tests:
```bash
./gradlew testDebugUnitTest
```
Tests verify time calculations, 12-hour formatting across locales, attendance percentage formulas, and timetable slot overlap detection algorithms.
