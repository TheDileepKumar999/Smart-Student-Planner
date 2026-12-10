# Privacy Policy for Studenfy — Smart Student Planner

**Last Updated:** November 19, 2026

## 1. Overview
Studenfy ("we", "our", or "us") is dedicated to protecting your privacy. Studenfy is designed as an **offline-first** smart student planner application that respects your autonomy, data ownership, and device privacy.

## 2. Information We Collect
- **Student Profile**: Name, email address, course, and semester. This data is stored locally on your device within an encrypted/sandboxed SQLite database (Room).
- **Academic Records**: Subjects, timetables, class timings, attendance logs, homework/assignments, exam schedules, and study sessions.
- **Device & Permissions**:
  - `POST_NOTIFICATIONS`: Used exclusively to deliver your scheduled class reminders, attendance alerts, and upcoming exam briefings.
  - `SCHEDULE_EXACT_ALARM`: Used to trigger timely notifications according to the student's timetable preferences.
  - `RECEIVE_BOOT_COMPLETED`: Used to restore your active alarms and reminders when your device is restarted.
  - `INTERNET` & `ACCESS_NETWORK_STATE`: Used only if you optionally connect cloud synchronization or verify network status.

## 3. How We Store and Protect Your Data
- **Offline Storage**: All student records are stored locally in the application's private SQLite database on your device.
- **No Third-Party Ad Trackers**: Studenfy does not embed third-party advertising SDKs or data brokers.
- **Data Export & Portability**: You retain full ownership of your data and can export it as an unencrypted, portable JSON file at any time via Android's Storage Access Framework.

## 4. Account Deletion
You can delete your student profile and all associated data at any time directly within the application under **Settings > Profile > Delete Account / Clear Data**. This permanently deletes all subjects, classes, attendance records, tasks, and exams from the local device database.

## 5. Contact Us
For any questions regarding this Privacy Policy or data inquiries, contact the developer at:
- **Email:** support@studenfy.app
