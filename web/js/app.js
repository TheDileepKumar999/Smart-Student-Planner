// Studenfy Web & PC Companion Application Logic
// 100% interoperable with Android StudenfyBackupPayload

const STORAGE_KEY = "studenfy_web_data_v1";

const DEFAULT_DATA = {
  version: 1,
  app: "Studenfy",
  exportDate: Date.now(),
  studentProfile: {
    studentId: "student_default",
    name: "Student",
    email: "student@studenfy.app",
    course: "Computer Science",
    semester: "Semester 4",
    rollNumber: "CS-2026",
    collegeName: "University Institute of Technology",
    targetAttendance: 75.0,
    isGuest: false
  },
  subjects: [
    { subjectId: "sub_1", studentId: "student_default", name: "Data Structures & Algorithms", code: "CS201", color: "#4F46E5", teacherName: "Dr. Sharma", roomNumber: "Lab 2" },
    { subjectId: "sub_2", studentId: "student_default", name: "Database Management Systems", code: "CS202", color: "#10B981", teacherName: "Prof. Verma", roomNumber: "Hall A" },
    { subjectId: "sub_3", studentId: "student_default", name: "Computer Networks", code: "CS203", color: "#F59E0B", teacherName: "Dr. Patel", roomNumber: "Room 105" }
  ],
  timetableSlots: [
    { slotId: "slot_1", studentId: "student_default", subjectId: "sub_1", dayOfWeek: "MONDAY", startTime: "09:00", endTime: "10:30", roomNumber: "Lab 2", teacherName: "Dr. Sharma" },
    { slotId: "slot_2", studentId: "student_default", subjectId: "sub_2", dayOfWeek: "MONDAY", startTime: "11:00", endTime: "12:30", roomNumber: "Hall A", teacherName: "Prof. Verma" },
    { slotId: "slot_3", studentId: "student_default", subjectId: "sub_3", dayOfWeek: "TUESDAY", startTime: "10:00", endTime: "11:30", roomNumber: "Room 105", teacherName: "Dr. Patel" }
  ],
  attendanceRecords: [
    { recordId: "att_1", studentId: "student_default", subjectId: "sub_1", date: new Date().toISOString().split("T")[0], status: "PRESENT", remarks: "" }
  ],
  assignments: [
    { assignmentId: "asg_1", studentId: "student_default", subjectId: "sub_1", title: "Binary Tree Implementation", description: "Implement AVL and Red-Black Trees in C++", dueDate: Date.now() + 86400000 * 3, status: "PENDING", priority: "HIGH" }
  ],
  exams: [
    { examId: "ex_1", studentId: "student_default", subjectId: "sub_1", examName: "DSA Mid-Term Exam", examDate: Date.now() + 86400000 * 10, examTime: "10:00 AM", roomNumber: "Exam Hall 1" }
  ],
  studySessions: []
};

// App State
let appData = loadData();
let activeDay = "MONDAY";
let timerInterval = null;
let timerSecondsRemaining = 25 * 60;
let timerTotalSeconds = 25 * 60;
let isTimerRunning = false;

function loadData() {
  const saved = localStorage.getItem(STORAGE_KEY);
  if (saved) {
    try {
      return JSON.parse(saved);
    } catch (e) {
      console.error("Failed to parse saved data, loading defaults", e);
    }
  }
  return DEFAULT_DATA;
}

function saveData() {
  appData.exportDate = Date.now();
  localStorage.setItem(STORAGE_KEY, JSON.stringify(appData));
}

// Navigation handling
function initNavigation() {
  const navItems = document.querySelectorAll(".nav-item");
  navItems.forEach(item => {
    item.addEventListener("click", () => {
      const targetView = item.getAttribute("data-view");
      switchView(targetView);
    });
  });
}

function switchView(viewName) {
  document.querySelectorAll(".nav-item").forEach(item => {
    item.classList.toggle("active", item.getAttribute("data-view") === viewName);
  });
  document.querySelectorAll(".view-section").forEach(sec => {
    sec.classList.toggle("active", sec.id === `view-${viewName}`);
  });
  const titles = {
    dashboard: "Home Dashboard",
    timetable: "My Timetable",
    subjects: "My Subjects",
    attendance: "Attendance Tracker",
    tasks: "Assignments & Tasks",
    exams: "Exam Planner",
    timer: "Study Timer",
    settings: "Settings & Backup"
  };
  document.getElementById("pageTitle").textContent = titles[viewName] || "Studenfy";
  renderCurrentView(viewName);
}

function renderCurrentView(viewName) {
  switch (viewName) {
    case "dashboard": renderDashboard(); break;
    case "timetable": renderTimetable(); break;
    case "subjects": renderSubjects(); break;
    case "attendance": renderAttendance(); break;
    case "tasks": renderTasks(); break;
    case "exams": renderExams(); break;
    case "settings": renderSettings(); break;
  }
}

// Render Dashboard
function renderDashboard() {
  const student = appData.studentProfile || { name: "Student" };
  document.getElementById("greetingText").textContent = `Hello, ${student.name} 👋`;
  document.getElementById("dateText").textContent = new Date().toLocaleDateString("en-US", {
    weekday: "long", year: "numeric", month: "short", day: "numeric"
  });

  // Calculate today classes
  const days = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
  const todayDayName = days[new Date().getDay()];
  const todayClasses = appData.timetableSlots.filter(s => s.dayOfWeek === todayDayName);
  
  document.getElementById("statClassesToday").textContent = todayClasses.length;

  // Attendance stats
  let totalAtt = appData.attendanceRecords.length;
  let presentAtt = appData.attendanceRecords.filter(a => a.status === "PRESENT").length;
  let pct = totalAtt > 0 ? Math.round((presentAtt / totalAtt) * 100) : 100;
  document.getElementById("statAttendance").textContent = `${pct}%`;

  // Pending Tasks
  let pendingTasks = appData.assignments.filter(a => a.status !== "COMPLETED").length;
  document.getElementById("statPendingTasks").textContent = pendingTasks;

  // Next Class
  const nextCard = document.getElementById("nextClassCard");
  if (todayClasses.length > 0) {
    nextCard.style.display = "block";
    const nextSlot = todayClasses[0];
    const sub = appData.subjects.find(s => s.subjectId === nextSlot.subjectId) || { name: "Subject" };
    document.getElementById("nextClassName").textContent = sub.name;
    document.getElementById("nextClassTime").textContent = `${format12Hour(nextSlot.startTime)} - ${format12Hour(nextSlot.endTime)}`;
    document.getElementById("nextClassRoom").textContent = nextSlot.roomNumber || "Room N/A";
  } else {
    nextCard.style.display = "none";
  }

  // Today Schedule List
  const todayList = document.getElementById("todayScheduleList");
  todayList.innerHTML = "";
  if (todayClasses.length === 0) {
    todayList.innerHTML = `<p style="color: var(--text-secondary); padding: 16px; text-align: center;">No classes scheduled for today.</p>`;
  } else {
    todayClasses.forEach(slot => {
      const sub = appData.subjects.find(s => s.subjectId === slot.subjectId) || { name: "Subject", color: "#4F46E5" };
      const el = document.createElement("div");
      el.className = "class-item-row";
      el.style.borderLeftColor = sub.color;
      el.innerHTML = `
        <div>
          <strong style="font-size: 1.05rem;">${escapeHtml(sub.name)}</strong>
          <div style="font-size: 0.85rem; color: var(--text-secondary); margin-top: 4px;">
            ${format12Hour(slot.startTime)} - ${format12Hour(slot.endTime)} | ${escapeHtml(slot.roomNumber || "No Room")} | ${escapeHtml(slot.teacherName || "")}
          </div>
        </div>
        <button class="btn btn-tonal" onclick="quickMarkPresent('${slot.subjectId}')">Present</button>
      `;
      todayList.appendChild(el);
    });
  }
}

// Render Subjects
function renderSubjects() {
  const container = document.getElementById("subjectsGrid");
  container.innerHTML = "";
  appData.subjects.forEach(sub => {
    const card = document.createElement("div");
    card.className = "card";
    card.style.borderTop = `5px solid ${sub.color}`;
    card.innerHTML = `
      <div style="display: flex; justify-content: space-between; align-items: start;">
        <div>
          <h3>${escapeHtml(sub.name)}</h3>
          <span style="font-size: 0.82rem; color: var(--text-secondary);">${escapeHtml(sub.code || "No Code")}</span>
        </div>
        <button class="icon-btn" onclick="deleteSubject('${sub.subjectId}')">🗑️</button>
      </div>
      <div style="margin-top: 14px; font-size: 0.88rem; color: var(--text-secondary);">
        <div>Teacher: <strong>${escapeHtml(sub.teacherName || "Not assigned")}</strong></div>
        <div>Room: <strong>${escapeHtml(sub.roomNumber || "Not assigned")}</strong></div>
      </div>
    `;
    container.appendChild(card);
  });
}

function openAddSubjectModal() {
  document.getElementById("modalSubject").classList.add("show");
}

function saveSubject() {
  const name = document.getElementById("inputSubName").value.trim();
  const code = document.getElementById("inputSubCode").value.trim();
  const color = document.getElementById("inputSubColor").value;
  const teacher = document.getElementById("inputSubTeacher").value.trim();
  const room = document.getElementById("inputSubRoom").value.trim();

  if (!name) {
    alert("Subject Name is required!");
    return;
  }

  const newSub = {
    subjectId: "sub_" + Date.now(),
    studentId: appData.studentProfile?.studentId || "student_default",
    name,
    code,
    color,
    teacherName: teacher,
    roomNumber: room
  };

  appData.subjects.push(newSub);
  saveData();
  closeModals();
  renderSubjects();
}

function deleteSubject(subId) {
  if (confirm("Are you sure you want to delete this subject?")) {
    appData.subjects = appData.subjects.filter(s => s.subjectId !== subId);
    appData.timetableSlots = appData.timetableSlots.filter(s => s.subjectId !== subId);
    saveData();
    renderSubjects();
  }
}

// Render Timetable
function renderTimetable() {
  const daysNav = document.getElementById("timetableDaysNav");
  daysNav.innerHTML = "";
  const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
  days.forEach(d => {
    const btn = document.createElement("button");
    btn.className = `day-tab-btn ${d === activeDay ? "active" : ""}`;
    btn.textContent = d.charAt(0) + d.slice(1).toLowerCase();
    btn.onclick = () => {
      activeDay = d;
      renderTimetable();
    };
    daysNav.appendChild(btn);
  });

  const slotsList = document.getElementById("timetableSlotsList");
  slotsList.innerHTML = "";
  const filtered = appData.timetableSlots
    .filter(s => s.dayOfWeek === activeDay)
    .sort((a, b) => a.startTime.localeCompare(b.startTime));

  if (filtered.length === 0) {
    slotsList.innerHTML = `<p style="padding: 24px; text-align: center; color: var(--text-secondary);">No classes scheduled for ${activeDay}. Click 'Add Class' to add one!</p>`;
    return;
  }

  filtered.forEach(slot => {
    const sub = appData.subjects.find(s => s.subjectId === slot.subjectId) || { name: "Subject", color: "#4F46E5" };
    const div = document.createElement("div");
    div.className = "class-item-row";
    div.style.borderLeftColor = sub.color;
    div.innerHTML = `
      <div>
        <strong style="font-size: 1.05rem;">${escapeHtml(sub.name)}</strong>
        <div style="font-size: 0.85rem; color: var(--text-secondary); margin-top: 4px;">
          ${format12Hour(slot.startTime)} - ${format12Hour(slot.endTime)} | Room: ${escapeHtml(slot.roomNumber || "N/A")} | Teacher: ${escapeHtml(slot.teacherName || "N/A")}
        </div>
      </div>
      <button class="icon-btn" onclick="deleteClassSlot('${slot.slotId}')">🗑️</button>
    `;
    slotsList.appendChild(div);
  });
}

function openAddClassModal() {
  const select = document.getElementById("inputClassSubject");
  select.innerHTML = "";
  if (appData.subjects.length === 0) {
    alert("Please add at least one subject first!");
    switchView("subjects");
    return;
  }
  appData.subjects.forEach(sub => {
    const opt = document.createElement("option");
    opt.value = sub.subjectId;
    opt.textContent = sub.name;
    select.appendChild(opt);
  });
  document.getElementById("modalClass").classList.add("show");
}

function saveClassSlot() {
  const subjectId = document.getElementById("inputClassSubject").value;
  const startTime = document.getElementById("inputClassStartTime").value;
  const endTime = document.getElementById("inputClassEndTime").value;
  const room = document.getElementById("inputClassRoom").value.trim();
  const teacher = document.getElementById("inputClassTeacher").value.trim();

  if (!startTime || !endTime) {
    alert("Start time and End time are required!");
    return;
  }

  // Conflict overlap check
  const conflicts = appData.timetableSlots.filter(s =>
    s.dayOfWeek === activeDay &&
    ((startTime >= s.startTime && startTime < s.endTime) ||
     (endTime > s.startTime && endTime <= s.endTime) ||
     (startTime <= s.startTime && endTime >= s.endTime))
  );

  if (conflicts.length > 0) {
    if (!confirm("Warning: This class overlaps with an existing class! Do you want to schedule it anyway?")) {
      return;
    }
  }

  const newSlot = {
    slotId: "slot_" + Date.now(),
    studentId: appData.studentProfile?.studentId || "student_default",
    subjectId,
    dayOfWeek: activeDay,
    startTime,
    endTime,
    roomNumber: room,
    teacherName: teacher
  };

  appData.timetableSlots.push(newSlot);
  saveData();
  closeModals();
  renderTimetable();
}

function deleteClassSlot(slotId) {
  if (confirm("Delete this class from timetable?")) {
    appData.timetableSlots = appData.timetableSlots.filter(s => s.slotId !== slotId);
    saveData();
    renderTimetable();
  }
}

// Render Attendance
function renderAttendance() {
  const tableBody = document.getElementById("attendanceTableBody");
  tableBody.innerHTML = "";

  appData.subjects.forEach(sub => {
    const records = appData.attendanceRecords.filter(r => r.subjectId === sub.subjectId);
    const total = records.length;
    const present = records.filter(r => r.status === "PRESENT").length;
    const absent = records.filter(r => r.status === "ABSENT").length;
    const pct = total > 0 ? Math.round((present / total) * 100) : 100;

    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><strong>${escapeHtml(sub.name)}</strong></td>
      <td>${total}</td>
      <td style="color: #10B981; font-weight: bold;">${present}</td>
      <td style="color: #EF4444; font-weight: bold;">${absent}</td>
      <td>
        <span class="badge ${pct >= 75 ? 'badge-present' : 'badge-absent'}">${pct}%</span>
      </td>
      <td>
        <button class="btn btn-tonal" style="padding: 4px 10px; font-size: 0.8rem;" onclick="markAttendance('${sub.subjectId}', 'PRESENT')">Present</button>
        <button class="btn btn-outline" style="padding: 4px 10px; font-size: 0.8rem; color: #EF4444;" onclick="markAttendance('${sub.subjectId}', 'ABSENT')">Absent</button>
      </td>
    `;
    tableBody.appendChild(tr);
  });
}

function markAttendance(subjectId, status) {
  const record = {
    recordId: "att_" + Date.now(),
    studentId: appData.studentProfile?.studentId || "student_default",
    subjectId,
    date: new Date().toISOString().split("T")[0],
    status,
    remarks: ""
  };
  appData.attendanceRecords.push(record);
  saveData();
  renderAttendance();
}

function quickMarkPresent(subjectId) {
  markAttendance(subjectId, "PRESENT");
  renderDashboard();
}

// Tasks / Assignments
function renderTasks() {
  const list = document.getElementById("tasksList");
  list.innerHTML = "";
  if (appData.assignments.length === 0) {
    list.innerHTML = `<p style="padding: 20px; text-align: center; color: var(--text-secondary);">No assignments added. Click '+ Add Task' above!</p>`;
    return;
  }

  appData.assignments.forEach(task => {
    const sub = appData.subjects.find(s => s.subjectId === task.subjectId) || { name: "General" };
    const div = document.createElement("div");
    div.className = "card";
    div.style.marginBottom = "12px";
    div.innerHTML = `
      <div style="display: flex; justify-content: space-between; align-items: start;">
        <div>
          <h4>${escapeHtml(task.title)}</h4>
          <div style="font-size: 0.85rem; color: var(--text-secondary); margin-top: 4px;">
            Subject: ${escapeHtml(sub.name)} | Due: ${new Date(task.dueDate).toLocaleDateString()}
          </div>
          <p style="font-size: 0.9rem; margin-top: 8px;">${escapeHtml(task.description || "")}</p>
        </div>
        <div style="display: flex; gap: 8px; align-items: center;">
          <span class="badge ${task.status === 'COMPLETED' ? 'badge-completed' : 'badge-pending'}">${task.status}</span>
          <button class="btn btn-outline" style="padding: 4px 8px; font-size: 0.8rem;" onclick="toggleTaskStatus('${task.assignmentId}')">
            ${task.status === 'COMPLETED' ? 'Mark Pending' : 'Mark Done'}
          </button>
          <button class="icon-btn" onclick="deleteTask('${task.assignmentId}')">🗑️</button>
        </div>
      </div>
    `;
    list.appendChild(div);
  });
}

function openAddTaskModal() {
  const select = document.getElementById("inputTaskSubject");
  select.innerHTML = "";
  appData.subjects.forEach(sub => {
    const opt = document.createElement("option");
    opt.value = sub.subjectId;
    opt.textContent = sub.name;
    select.appendChild(opt);
  });
  document.getElementById("modalTask").classList.add("show");
}

function saveTask() {
  const title = document.getElementById("inputTaskTitle").value.trim();
  const subjectId = document.getElementById("inputTaskSubject").value;
  const dueDateStr = document.getElementById("inputTaskDueDate").value;
  const desc = document.getElementById("inputTaskDesc").value.trim();

  if (!title) {
    alert("Task title is required!");
    return;
  }

  const newTask = {
    assignmentId: "asg_" + Date.now(),
    studentId: appData.studentProfile?.studentId || "student_default",
    subjectId,
    title,
    description: desc,
    dueDate: dueDateStr ? new Date(dueDateStr).getTime() : Date.now() + 86400000 * 2,
    status: "PENDING",
    priority: "MEDIUM"
  };

  appData.assignments.push(newTask);
  saveData();
  closeModals();
  renderTasks();
}

function toggleTaskStatus(taskId) {
  const task = appData.assignments.find(a => a.assignmentId === taskId);
  if (task) {
    task.status = task.status === "COMPLETED" ? "PENDING" : "COMPLETED";
    saveData();
    renderTasks();
  }
}

function deleteTask(taskId) {
  if (confirm("Delete this assignment?")) {
    appData.assignments = appData.assignments.filter(a => a.assignmentId !== taskId);
    saveData();
    renderTasks();
  }
}

// Exams Planner
function renderExams() {
  const list = document.getElementById("examsList");
  list.innerHTML = "";
  if (appData.exams.length === 0) {
    list.innerHTML = `<p style="padding: 20px; text-align: center; color: var(--text-secondary);">No upcoming exams scheduled. Click '+ Add Exam' to plan one!</p>`;
    return;
  }

  appData.exams.forEach(ex => {
    const sub = appData.subjects.find(s => s.subjectId === ex.subjectId) || { name: "General" };
    const daysLeft = Math.ceil((ex.examDate - Date.now()) / (1000 * 60 * 60 * 24));
    const div = document.createElement("div");
    div.className = "card";
    div.style.marginBottom = "14px";
    div.innerHTML = `
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <div>
          <h4>${escapeHtml(ex.examName)} (${escapeHtml(sub.name)})</h4>
          <div style="font-size: 0.85rem; color: var(--text-secondary); margin-top: 4px;">
            Date: ${new Date(ex.examDate).toLocaleDateString()} | Time: ${ex.examTime || "N/A"} | Room: ${ex.roomNumber || "N/A"}
          </div>
        </div>
        <div style="display: flex; align-items: center; gap: 14px;">
          <div style="text-align: right;">
            <div style="font-size: 1.3rem; font-weight: bold; color: ${daysLeft < 3 ? 'var(--danger)' : 'var(--primary)'};">
              ${daysLeft >= 0 ? `${daysLeft} days` : 'Passed'}
            </div>
            <div style="font-size: 0.75rem; color: var(--text-secondary);">Remaining</div>
          </div>
          <button class="icon-btn" onclick="deleteExam('${ex.examId}')">🗑️</button>
        </div>
      </div>
    `;
    list.appendChild(div);
  });
}

function openAddExamModal() {
  const select = document.getElementById("inputExamSubject");
  select.innerHTML = "";
  appData.subjects.forEach(sub => {
    const opt = document.createElement("option");
    opt.value = sub.subjectId;
    opt.textContent = sub.name;
    select.appendChild(opt);
  });
  document.getElementById("modalExam").classList.add("show");
}

function saveExam() {
  const examName = document.getElementById("inputExamName").value.trim();
  const subjectId = document.getElementById("inputExamSubject").value;
  const examDateStr = document.getElementById("inputExamDate").value;
  const examTime = document.getElementById("inputExamTime").value.trim();
  const room = document.getElementById("inputExamRoom").value.trim();

  if (!examName || !examDateStr) {
    alert("Exam name and Date are required!");
    return;
  }

  const newExam = {
    examId: "ex_" + Date.now(),
    studentId: appData.studentProfile?.studentId || "student_default",
    subjectId,
    examName,
    examDate: new Date(examDateStr).getTime(),
    examTime: examTime || "10:00 AM",
    roomNumber: room
  };

  appData.exams.push(newExam);
  saveData();
  closeModals();
  renderExams();
}

function deleteExam(examId) {
  if (confirm("Delete this exam?")) {
    appData.exams = appData.exams.filter(e => e.examId !== examId);
    saveData();
    renderExams();
  }
}

// Study Timer
function updateTimerDisplay() {
  const minutes = Math.floor(timerSecondsRemaining / 60);
  const seconds = timerSecondsRemaining % 60;
  document.getElementById("timerDisplay").textContent =
    `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
}

function startTimer() {
  if (isTimerRunning) return;
  isTimerRunning = true;
  document.getElementById("btnTimerStart").style.display = "none";
  document.getElementById("btnTimerPause").style.display = "inline-flex";

  timerInterval = setInterval(() => {
    if (timerSecondsRemaining > 0) {
      timerSecondsRemaining--;
      updateTimerDisplay();
    } else {
      clearInterval(timerInterval);
      isTimerRunning = false;
      document.getElementById("btnTimerStart").style.display = "inline-flex";
      document.getElementById("btnTimerPause").style.display = "none";
      alert("🎉 Study Session Complete! Great job. Take a short 5-minute break.");
      // Log session
      appData.studySessions.push({
        sessionId: "sess_" + Date.now(),
        studentId: appData.studentProfile?.studentId || "student_default",
        durationMinutes: Math.round(timerTotalSeconds / 60),
        timestamp: Date.now()
      });
      saveData();
    }
  }, 1000);
}

function pauseTimer() {
  clearInterval(timerInterval);
  isTimerRunning = false;
  document.getElementById("btnTimerStart").style.display = "inline-flex";
  document.getElementById("btnTimerPause").style.display = "none";
}

function resetTimer(minutes = 25) {
  pauseTimer();
  timerTotalSeconds = minutes * 60;
  timerSecondsRemaining = timerTotalSeconds;
  updateTimerDisplay();
}

// Backup & Restore
function exportBackupJson() {
  const jsonStr = JSON.stringify(appData, null, 2);
  const blob = new Blob([jsonStr], { type: "application/json" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = `studenfy_backup_${new Date().toISOString().split("T")[0]}.json`;
  a.click();
  URL.revokeObjectURL(url);
}

function importBackupJson(event) {
  const file = event.target.files[0];
  if (!file) return;

  const reader = new FileReader();
  reader.onload = (e) => {
    try {
      const parsed = JSON.parse(e.target.result);
      if (parsed.app === "Studenfy" && Array.isArray(parsed.subjects)) {
        if (confirm("Valid Studenfy backup detected! Do you want to restore this data? Existing data will be updated.")) {
          appData = parsed;
          saveData();
          alert("Backup successfully restored!");
          switchView("dashboard");
        }
      } else {
        alert("Invalid backup file format. Must be a valid Studenfy JSON backup.");
      }
    } catch (err) {
      alert("Failed to parse backup JSON file: " + err.message);
    }
  };
  reader.readAsText(file);
}

function renderSettings() {
  const profile = appData.studentProfile || {};
  document.getElementById("profName").value = profile.name || "";
  document.getElementById("profEmail").value = profile.email || "";
  document.getElementById("profCourse").value = profile.course || "";
  document.getElementById("profTargetAtt").value = profile.targetAttendance || 75;
}

function saveProfileSettings() {
  if (!appData.studentProfile) appData.studentProfile = {};
  appData.studentProfile.name = document.getElementById("profName").value.trim() || "Student";
  appData.studentProfile.email = document.getElementById("profEmail").value.trim();
  appData.studentProfile.course = document.getElementById("profCourse").value.trim();
  appData.studentProfile.targetAttendance = parseFloat(document.getElementById("profTargetAtt").value) || 75;
  saveData();
  alert("Profile settings saved successfully!");
  renderDashboard();
}

// Helpers
function format12Hour(time24) {
  if (!time24) return "";
  const parts = time24.split(":");
  let h = parseInt(parts[0], 10);
  let m = parts[1] || "00";
  const ampm = h >= 12 ? "PM" : "AM";
  h = h % 12;
  h = h ? h : 12;
  return `${h}:${m} ${ampm}`;
}

function escapeHtml(str) {
  if (!str) return "";
  return str.replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[m]);
}

function closeModals() {
  document.querySelectorAll(".modal-backdrop").forEach(m => m.classList.remove("show"));
}

// Init on DOM ready
document.addEventListener("DOMContentLoaded", () => {
  initNavigation();
  updateTimerDisplay();
  renderDashboard();

  // Dark mode toggle
  const themeToggle = document.getElementById("themeToggle");
  if (themeToggle) {
    themeToggle.addEventListener("click", () => {
      const current = document.documentElement.getAttribute("data-theme");
      const next = current === "dark" ? "light" : "dark";
      document.documentElement.setAttribute("data-theme", next);
    });
  }
});
