package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExamResultEntity
import com.example.data.local.HomeworkEntity
import com.example.data.local.StudentEntity
import com.example.data.local.TimetableEntity
import com.example.data.local.UserEntity
import com.example.domain.model.HomeworkSubmissionStatus
import com.example.domain.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldCrestBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Crimson100
import com.example.ui.theme.Crimson600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.Violet700

private data class StudentRankEntry(
    val student: StudentEntity,
    val totalObtained: Int,
    val totalMax: Int,
    val percentage: Int
)

@Composable
fun ExamsScreen(
    currentUser: UserEntity,
    students: List<StudentEntity>,
    results: List<ExamResultEntity>,
    onPublishResult: (String, StudentEntity, String, Int, Int, String) -> Unit,
    onShareMarksheetPdf: (StudentEntity, List<ExamResultEntity>) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val canManage = currentUser.role.canManageExams

    val displayResults = remember(results, currentUser, students) {
        if (currentUser.role == UserRole.STUDENT || currentUser.role == UserRole.PARENT) {
            val targetId = currentUser.linkedStudentId.ifBlank { students.firstOrNull()?.id.orEmpty() }
            results.filter { it.studentId == targetId }
        } else {
            results
        }
    }

    val rankings = remember(results, students) {
        students.mapNotNull { st ->
            val stResults = results.filter { it.studentId == st.id }
            if (stResults.isEmpty()) null else {
                val obt = stResults.sumOf { it.marksObtained }
                val mx = stResults.sumOf { it.maxMarks }.coerceAtLeast(1)
                StudentRankEntry(st, obt, mx, (obt * 100) / mx)
            }
        }.sortedByDescending { it.percentage }
    }

    val averagePct = remember(displayResults) {
        if (displayResults.isEmpty()) 0 else displayResults.sumOf { (it.marksObtained * 100) / it.maxMarks.coerceAtLeast(1) } / displayResults.size
    }

    Scaffold(
        floatingActionButton = {
            if (canManage && students.isNotEmpty()) {
                FloatingActionButton(onClick = { showAddDialog = true }, containerColor = Violet600, contentColor = PureWhite) {
                    Icon(Icons.Rounded.Add, contentDescription = "Publish Marks")
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Academic Performance & Report Cards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("$averagePct% Aggregate Average • ${displayResults.size} Subject Scores", style = MaterialTheme.typography.bodyMedium, color = Violet700, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { (averagePct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = Violet600)
                    }
                }
            }

            if (rankings.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Class-Wise Rankings & PDF Marksheets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            rankings.forEachIndexed { idx, rank ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            GoldCrestBadge("#${idx + 1}")
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("${rank.student.fullName} (${rank.student.className})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text("${rank.totalObtained}/${rank.totalMax} • ${rank.percentage}%", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                    }
                                    OutlinedButton(onClick = {
                                        onShareMarksheetPdf(rank.student, results.filter { it.studentId == rank.student.id })
                                    }) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Marksheet")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (displayResults.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.MenuBook, "No Exam Results Yet", "Published report cards and subject scores will appear here.") }
            } else {
                items(displayResults, key = { it.id }) { res ->
                    val pct = (res.marksObtained * 100) / res.maxMarks.coerceAtLeast(1)
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${res.subject} • ${res.studentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${res.examName} • Class ${res.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    text = "Grade ${res.grade} ($pct%)",
                                    containerColor = if (pct >= 75) Emerald100 else if (pct >= 50) Violet100 else Crimson100,
                                    contentColor = if (pct >= 75) Emerald600 else if (pct >= 50) Violet700 else Crimson600
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Score: ${res.marksObtained} / ${res.maxMarks}", style = MaterialTheme.typography.labelLarge, color = Navy900)
                            if (res.remarks.isNotBlank()) {
                                Text("Remarks: ${res.remarks}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && students.isNotEmpty()) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var examName by remember { mutableStateOf("Final Term Assessment 2026") }
        var subject by remember { mutableStateOf("Mathematics") }
        var marks by remember { mutableStateOf("92") }
        var maxMarks by remember { mutableStateOf("100") }
        var remarks by remember { mutableStateOf("Strong analytical work") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Publish Exam Result") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { s ->
                            FilterChip(selected = selectedStudent.id == s.id, onClick = { selectedStudent = s }, label = { Text(s.fullName) })
                        }
                    }
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Exam Name") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = marks, onValueChange = { marks = it }, label = { Text("Obtained") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it }, label = { Text("Max") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPublishResult(examName, selectedStudent, subject, marks.toIntOrNull() ?: 0, maxMarks.toIntOrNull() ?: 100, remarks)
                    showAddDialog = false
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun TimetableHomeworkScreen(
    currentUser: UserEntity,
    timetable: List<TimetableEntity>,
    homework: List<HomeworkEntity>,
    onAddTimetableSlot: (String, String, Int, String, String, String, String, String) -> Unit,
    onDeleteTimetableSlot: (String) -> Unit,
    onAssignHomework: (String, String, String, String, String) -> Unit,
    onSubmitHomeworkOnline: (String, String) -> Unit,
    onToggleHomework: (String, Boolean) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var showAddTimetable by remember { mutableStateOf(false) }
    var showAddHomework by remember { mutableStateOf(false) }
    var hwToSubmit by remember { mutableStateOf<HomeworkEntity?>(null) }

    val canManage = currentUser.role == UserRole.SCHOOL_ADMIN || currentUser.role == UserRole.PRINCIPAL || currentUser.role == UserRole.TEACHER || currentUser.role == UserRole.SUPER_ADMIN

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 0) showAddTimetable = true else showAddHomework = true },
                    containerColor = Violet600,
                    contentColor = PureWhite
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Timetable (${timetable.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Homework (${homework.size})") })
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (tabIndex == 0) {
                if (timetable.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Schedule, "No Timetable Slots", "Add class periods and rooms.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(timetable, key = { it.id }) { slot ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = Navy900) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(slot.dayOfWeek.take(3).uppercase(), style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                            Text("P${slot.periodNumber}", style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${slot.subject} • Class ${slot.className}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${slot.startTime}–${slot.endTime} • ${slot.teacherName} • ${slot.roomNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (canManage) {
                                        IconButton(onClick = { onDeleteTimetableSlot(slot.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete period", tint = Crimson600)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (homework.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Assignment, "No Homework Assigned", "Assignments posted by teachers appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(homework, key = { it.id }) { hw ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { onToggleHomework(hw.id, !hw.isCompleted) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { onToggleHomework(hw.id, !hw.isCompleted) }) {
                                            Icon(
                                                imageVector = if (hw.isCompleted) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                contentDescription = "Toggle homework completion",
                                                tint = if (hw.isCompleted) Emerald600 else Violet600
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${hw.subject} • ${hw.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(hw.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Class ${hw.className} • Due ${hw.dueDateIso} • By ${hw.assignedBy}", style = MaterialTheme.typography.labelSmall, color = Violet700)
                                        }
                                        StatusPill(
                                            text = hw.submissionStatus.label,
                                            containerColor = if (hw.submissionStatus == HomeworkSubmissionStatus.SUBMITTED || hw.isCompleted) Emerald100 else Amber100,
                                            contentColor = if (hw.submissionStatus == HomeworkSubmissionStatus.SUBMITTED || hw.isCompleted) Emerald600 else Amber600
                                        )
                                    }
                                    if (hw.submissionText.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("Submission: ${hw.submissionText}", style = MaterialTheme.typography.bodySmall, color = Emerald600)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(onClick = { hwToSubmit = hw }) {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (hw.submissionText.isBlank()) "Submit Assignment Online" else "Update Submission")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    hwToSubmit?.let { hw ->
        var text by remember { mutableStateOf(hw.submissionText) }
        AlertDialog(
            onDismissRequest = { hwToSubmit = null },
            title = { Text("Online Homework Submission") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${hw.subject}: ${hw.title}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Write answer / drive link / summary *") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitHomeworkOnline(hw.id, text)
                    hwToSubmit = null
                }, colors = ButtonDefaults.buttonColors(containerColor = Violet600)) { Text("Submit", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { hwToSubmit = null }) { Text("Cancel") } }
        )
    }

    if (showAddTimetable) {
        var cls by remember { mutableStateOf("10-A") }
        var day by remember { mutableStateOf("Thursday") }
        var period by remember { mutableStateOf("1") }
        var start by remember { mutableStateOf("08:30") }
        var end by remember { mutableStateOf("09:20") }
        var subject by remember { mutableStateOf("Mathematics") }
        var teacher by remember { mutableStateOf(currentUser.fullName) }
        var room by remember { mutableStateOf("Room 204") }
        AlertDialog(
            onDismissRequest = { showAddTimetable = false },
            title = { Text("Add Timetable Period") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = day, onValueChange = { day = it }, label = { Text("Day") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Period #") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddTimetableSlot(cls, day, period.toIntOrNull() ?: 1, start, end, subject, teacher, room)
                    showAddTimetable = false
                }) { Text("Add Period") }
            },
            dismissButton = { TextButton(onClick = { showAddTimetable = false }) { Text("Cancel") } }
        )
    }

    if (showAddHomework) {
        var cls by remember { mutableStateOf("10-A") }
        var subject by remember { mutableStateOf("Mathematics") }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("2026-12-10") }
        AlertDialog(
            onDismissRequest = { showAddHomework = false },
            title = { Text("Assign Homework") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Instructions *") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAssignHomework(cls, subject, title, desc, due)
                    showAddHomework = false
                }) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showAddHomework = false }) { Text("Cancel") } }
        )
    }
}
