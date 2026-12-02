package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceAuditEntity
import com.example.data.local.AttendanceEntity
import com.example.data.local.AttendanceSubmissionEntity
import com.example.data.local.StaffAttendanceEntity
import com.example.data.local.StaffEntity
import com.example.data.local.StudentEntity
import com.example.data.local.UserEntity
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Crimson100
import com.example.ui.theme.Crimson600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Sky100
import com.example.ui.theme.Sky600
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.Violet700

@Composable
fun DirectoryScreen(
    currentUser: UserEntity,
    schoolCode: String,
    students: List<StudentEntity>,
    staff: List<StaffEntity>,
    schoolUsers: List<UserEntity>,
    onAddStudent: (String, String, String, Int, String, String, String, String, String, Double) -> Unit,
    onUpdateStudentPhoto: (StudentEntity, String) -> Unit,
    onPromoteStudent: (StudentEntity, String, String) -> Unit,
    onShareIdCardPdf: (StudentEntity) -> Unit,
    onIssueTcPdf: (StudentEntity) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onAddStaff: (String, UserRole, String, String, String, String, Double, String) -> Unit,
    onDeleteStaff: (String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var studentToPromote by remember { mutableStateOf<StudentEntity?>(null) }
    var photoTargetStudent by remember { mutableStateOf<StudentEntity?>(null) }

    val canEdit = currentUser.role.canManageUsers || currentUser.role == UserRole.PRINCIPAL
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = photoTargetStudent
        if (uri != null && target != null) {
            onUpdateStudentPhoto(target, uri.toString())
        }
        photoTargetStudent = null
    }

    val filteredStudents = remember(students, search) {
        students.filter {
            search.isBlank() ||
                it.fullName.contains(search, true) ||
                it.className.contains(search, true) ||
                it.admissionNo.contains(search, true)
        }
    }
    val filteredStaff = remember(staff, search) {
        staff.filter {
            search.isBlank() ||
                it.fullName.contains(search, true) ||
                it.department.contains(search, true) ||
                it.employeeCode.contains(search, true)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canEdit && tabIndex < 2) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 0) showAddStudentDialog = true else showAddStaffDialog = true },
                    containerColor = Violet600,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("fab_directory_add")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Member")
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
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Students (${students.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Staff (${staff.size})") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Accounts (${schoolUsers.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search name, class, admission no, code...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            when (tabIndex) {
                0 -> if (filteredStudents.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.People, "No Students Yet", "Enroll students to manage profiles, ID cards, attendance, and TCs.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(filteredStudents, key = { it.id }) { st ->
                            val photoBitmap = remember(st.photoUri) {
                                if (st.photoUri.isBlank()) null else runCatching {
                                    context.contentResolver.openInputStream(Uri.parse(st.photoUri))?.use {
                                        BitmapFactory.decodeStream(it)?.asImageBitmap()
                                    }
                                }.getOrNull()
                            }
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Navy900)
                                                .clickable(enabled = canEdit) {
                                                    photoTargetStudent = st
                                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (photoBitmap != null) {
                                                Image(
                                                    bitmap = photoBitmap,
                                                    contentDescription = "${st.fullName} photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text(st.fullName.take(1).uppercase(), color = PureWhite, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(st.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                if (st.tcIssued) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    StatusPill("TC Issued", Crimson100, Crimson600)
                                                }
                                            }
                                            Text(
                                                "Class ${st.className} • Roll #${st.rollNo} • Adm: ${st.admissionNo}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                "Guardian: ${st.guardianName} (${st.guardianPhone}) • Prev: ${st.previousSchool.ifBlank { "—" }} (${st.previousPercentage}%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Violet700
                                            )
                                        }
                                        if (canEdit) {
                                            IconButton(onClick = { onDeleteStudent(st.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete student", tint = Crimson600)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (canEdit) {
                                            OutlinedButton(onClick = {
                                                photoTargetStudent = st
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }) {
                                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Photo")
                                            }
                                        }
                                        OutlinedButton(onClick = { onShareIdCardPdf(st) }) {
                                            Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ID Card PDF")
                                        }
                                        if (canEdit) {
                                            OutlinedButton(onClick = { studentToPromote = st }) {
                                                Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Promote")
                                            }
                                            OutlinedButton(onClick = { onIssueTcPdf(st) }) {
                                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (st.tcIssued) "TC PDF (${st.tcNumber})" else "Issue TC")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> if (filteredStaff.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Badge, "No Staff Members", "Add teachers, accountants, and principals.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(filteredStaff, key = { it.id }) { member ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(CircleShape).background(Violet600),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(member.fullName.take(1).uppercase(), color = PureWhite, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${member.roleTitle} • ${member.department} • ${member.employeeCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${member.email} • Salary ${formatCurrency(member.monthlySalary)}/mo", style = MaterialTheme.typography.bodySmall, color = Navy900)
                                    }
                                    if (canEdit) {
                                        IconButton(onClick = { onDeleteStaff(member.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete staff", tint = Crimson600)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(schoolUsers, key = { it.id }) { u ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${u.fullName} (${u.role.displayName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Login ID: ${u.loginId.ifBlank { u.email }} • Email: ${u.email}", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                    if (u.activationToken.isNotBlank()) {
                                        Text("Activation Token: ${u.activationToken}", style = MaterialTheme.typography.labelSmall, color = Amber600)
                                    }
                                }
                                StatusPill(
                                    text = u.activationStatus.label,
                                    containerColor = if (u.activationStatus.name == "ACTIVE") Emerald100 else Amber100,
                                    contentColor = if (u.activationStatus.name == "ACTIVE") Emerald600 else Amber600
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStudentDialog) {
        var name by remember { mutableStateOf("") }
        var cls by remember { mutableStateOf("10-A") }
        var roll by remember { mutableStateOf("5") }
        var guardian by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var studentEmail by remember { mutableStateOf("") }
        var parentEmail by remember { mutableStateOf("") }
        var prevSchool by remember { mutableStateOf("") }
        var prevPct by remember { mutableStateOf("88.5") }

        AlertDialog(
            onDismissRequest = { showAddStudentDialog = false },
            title = { Text("Enroll Student ($schoolCode)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Full Name *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class *") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll No") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Parent / Guardian Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Guardian Phone") }, singleLine = true)
                    OutlinedTextField(value = studentEmail, onValueChange = { studentEmail = it }, label = { Text("Student Email (for Activation)") }, singleLine = true)
                    OutlinedTextField(value = parentEmail, onValueChange = { parentEmail = it }, label = { Text("Parent Email (for Alerts & Activation)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = prevSchool, onValueChange = { prevSchool = it }, label = { Text("Previous School") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prevPct, onValueChange = { prevPct = it }, label = { Text("Prev %") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val section = cls.substringAfter("-", "A")
                    onAddStudent(name, cls, section, roll.toIntOrNull() ?: 1, guardian, phone, studentEmail, parentEmail, prevSchool, prevPct.toDoubleOrNull() ?: 0.0)
                    showAddStudentDialog = false
                }) { Text("Enroll & Create ID") }
            },
            dismissButton = { TextButton(onClick = { showAddStudentDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddStaffDialog) {
        var name by remember { mutableStateOf("") }
        var selectedRole by remember { mutableStateOf(UserRole.TEACHER) }
        var dept by remember { mutableStateOf("Science") }
        var subject by remember { mutableStateOf("Chemistry") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var salary by remember { mutableStateOf("60000") }
        var assignedCls by remember { mutableStateOf("10-A") }

        AlertDialog(
            onDismissRequest = { showAddStaffDialog = false },
            title = { Text("Add Staff & Send Invite") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(UserRole.TEACHER, UserRole.PRINCIPAL, UserRole.ACCOUNTANT, UserRole.SCHOOL_ADMIN).forEach { r ->
                            FilterChip(selected = selectedRole == r, onClick = { selectedRole = r }, label = { Text(r.displayName) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Official Email *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text("Salary") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = assignedCls, onValueChange = { assignedCls = it }, label = { Text("Assigned Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddStaff(name, selectedRole, dept, subject, email, phone, salary.toDoubleOrNull() ?: 50000.0, assignedCls)
                    showAddStaffDialog = false
                }) { Text("Save Staff") }
            },
            dismissButton = { TextButton(onClick = { showAddStaffDialog = false }) { Text("Cancel") } }
        )
    }

    studentToPromote?.let { st ->
        var nextCls by remember { mutableStateOf("11-A") }
        var nextSes by remember { mutableStateOf("2027-2028") }
        AlertDialog(
            onDismissRequest = { studentToPromote = null },
            title = { Text("Promote ${st.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current Class: ${st.className} • Session: ${st.academicSession}")
                    OutlinedTextField(value = nextCls, onValueChange = { nextCls = it }, label = { Text("Next Class") }, singleLine = true)
                    OutlinedTextField(value = nextSes, onValueChange = { nextSes = it }, label = { Text("Next Session") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPromoteStudent(st, nextCls, nextSes)
                    studentToPromote = null
                }) { Text("Promote") }
            },
            dismissButton = { TextButton(onClick = { studentToPromote = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AttendanceScreen(
    currentUser: UserEntity,
    students: List<StudentEntity>,
    staff: List<StaffEntity>,
    attendance: List<AttendanceEntity>,
    staffAttendance: List<StaffAttendanceEntity>,
    submissions: List<AttendanceSubmissionEntity>,
    audits: List<AttendanceAuditEntity>,
    onMarkDraft: (StudentEntity, String, AttendanceStatus) -> Unit,
    onSubmitAndFinalize: (String, String) -> Unit,
    onCorrectWithAudit: (StudentEntity, String, AttendanceStatus?, AttendanceStatus, String) -> Unit,
    onMarkStaffAttendance: (StaffEntity, String, AttendanceStatus, String) -> Unit
) {
    if (currentUser.role == UserRole.STUDENT || currentUser.role == UserRole.PARENT) {
        val targetId = currentUser.linkedStudentId.ifBlank { students.firstOrNull()?.id.orEmpty() }
        val myLogs = attendance.filter { it.studentId == targetId }
        val present = myLogs.count { it.status == AttendanceStatus.PRESENT }
        val rate = if (myLogs.isEmpty()) 100 else (present * 100) / myLogs.size

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("My Attendance Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("$rate% Present ($present of ${myLogs.size} days)", style = MaterialTheme.typography.headlineSmall, color = Emerald600)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { rate / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = Emerald600)
                    }
                }
            }
            if (myLogs.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.People, "No Attendance Logs", "Daily attendance records will appear here.") }
            } else {
                items(myLogs, key = { it.id }) { log -> AttendanceRecordCard(log) }
            }
        }
        return
    }

    var subTab by remember { mutableIntStateOf(0) }
    var selectedDate by remember { mutableStateOf("2026-12-02") }

    // Teachers see only their assigned classes when linkedClassName is set
    val availableClasses = remember(students, currentUser) {
        if (currentUser.role == UserRole.TEACHER && currentUser.linkedClassName.isNotBlank()) {
            listOf(currentUser.linkedClassName)
        } else {
            students.map { it.className }.distinct().sorted().ifEmpty { listOf("10-A") }
        }
    }
    var selectedClass by remember(availableClasses) { mutableStateOf(availableClasses.first()) }
    var studentToCorrect by remember { mutableStateOf<StudentEntity?>(null) }
    var correctionOldStatus by remember { mutableStateOf<AttendanceStatus?>(null) }

    val canMark = currentUser.role.canMarkAttendance
    val classStudents = remember(students, selectedClass) { students.filter { it.className.equals(selectedClass, true) } }
    val todayMap = remember(attendance, selectedDate) { attendance.filter { it.dateIso == selectedDate }.associateBy { it.studentId } }
    val submission = remember(submissions, selectedClass, selectedDate) {
        submissions.find { it.className.equals(selectedClass, true) && it.dateIso == selectedDate }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(modifier = Modifier.height(10.dp))
        TabRow(
            selectedTabIndex = subTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.clip(RoundedCornerShape(14.dp))
        ) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Student Roll") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Staff (${staff.size})") })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Audit (${audits.size})") })
        }
        Spacer(modifier = Modifier.height(10.dp))

        when (subTab) {
            0 -> {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("2026-12-02", "2026-12-01", "2026-11-30").forEach { dt ->
                        FilterChip(selected = selectedDate == dt, onClick = { selectedDate = dt }, label = { Text(dt.takeLast(5)) })
                    }
                    availableClasses.forEach { cls ->
                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text("Class $cls") })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                    if (submission != null && submission.isFinalized) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Emerald100.copy(alpha = 0.55f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald600)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Finalized Summary • Class $selectedClass", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Emerald600)
                                    }
                                    Text("Total Present: ${submission.presentCount}  |  Total Absent: ${submission.absentCount}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("Present Students (English): ${submission.presentNames}", style = MaterialTheme.typography.bodySmall)
                                    Text("Absent Students (English): ${submission.absentNames}", style = MaterialTheme.typography.bodySmall, color = Crimson600)
                                    Text("Submitted by ${submission.submittedBy} • ${formatTimestamp(submission.submittedAt)}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    if (classStudents.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.People, "No Students in Class $selectedClass", "Enroll students in Directory.") }
                    } else {
                        items(classStudents, key = { it.id }) { student ->
                            val currentStatus = todayMap[student.id]?.status
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("Class ${student.className} • Roll #${student.rollNo} • ${student.admissionNo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(
                                                text = currentStatus?.label ?: "Unmarked",
                                                containerColor = when (currentStatus) {
                                                    AttendanceStatus.PRESENT -> Emerald100
                                                    AttendanceStatus.LATE -> Amber100
                                                    AttendanceStatus.ABSENT -> Crimson100
                                                    AttendanceStatus.EXCUSED -> Sky100
                                                    null -> MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                contentColor = when (currentStatus) {
                                                    AttendanceStatus.PRESENT -> Emerald600
                                                    AttendanceStatus.LATE -> Amber600
                                                    AttendanceStatus.ABSENT -> Crimson600
                                                    AttendanceStatus.EXCUSED -> Sky600
                                                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                            if (submission != null && (currentUser.role.isManagement || currentUser.role == UserRole.TEACHER)) {
                                                IconButton(onClick = {
                                                    studentToCorrect = student
                                                    correctionOldStatus = currentStatus
                                                }) {
                                                    Icon(Icons.Rounded.EditNote, contentDescription = "Authorized Correction", tint = Violet600)
                                                }
                                            }
                                        }
                                    }
                                    if (canMark && submission == null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AttendanceStatus.entries.forEach { status ->
                                                val isSelected = currentStatus == status
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { onMarkDraft(student, selectedDate, status) }
                                                        .testTag("att_${student.id}_${status.name.lowercase()}"),
                                                    color = if (isSelected) Navy900 else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                                        Text(status.label, style = MaterialTheme.typography.labelMedium, color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (canMark) {
                            item {
                                Button(
                                    onClick = { onSubmitAndFinalize(selectedClass, selectedDate) },
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_finalize_attendance_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Violet600)
                                ) {
                                    Text(
                                        text = if (submission == null) "Submit & Finalize Attendance (Auto-Mark Absent)" else "Re-Finalize & Sync Absent Alerts",
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val staffMap = remember(staffAttendance, selectedDate) {
                    staffAttendance.filter { it.dateIso == selectedDate }.associateBy { it.staffId }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(staff, key = { it.id }) { member ->
                        val log = staffMap[member.id]
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${member.roleTitle} • ${member.department}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        text = log?.status?.label ?: "Unmarked",
                                        containerColor = if (log?.status == AttendanceStatus.PRESENT) Emerald100 else Amber100,
                                        contentColor = if (log?.status == AttendanceStatus.PRESENT) Emerald600 else Amber600
                                    )
                                }
                                if (currentUser.role.isManagement) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onMarkStaffAttendance(member, selectedDate, AttendanceStatus.PRESENT, "08:05 AM") }, modifier = Modifier.weight(1f)) { Text("Present") }
                                        OutlinedButton(onClick = { onMarkStaffAttendance(member, selectedDate, AttendanceStatus.ABSENT, "—") }, modifier = Modifier.weight(1f)) { Text("Absent") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> if (audits.isEmpty()) {
                EmptyStateCard(Icons.Rounded.EditNote, "No Corrections Logged", "All authorized post-submission attendance edits appear in this audit trail.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(audits, key = { it.id }) { aud ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(aud.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill("${aud.oldStatus} → ${aud.newStatus}", Gold100, Gold700)
                                }
                                Text("Date: ${aud.dateIso} • Authorized by ${aud.changedBy}", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                Text("Reason: ${aud.reason}", style = MaterialTheme.typography.bodySmall)
                                Text(formatTimestamp(aud.changedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    studentToCorrect?.let { stu ->
        var newStatus by remember { mutableStateOf(AttendanceStatus.PRESENT) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { studentToCorrect = null },
            title = { Text("Authorized Attendance Correction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${stu.fullName} ($selectedDate)", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AttendanceStatus.entries.forEach { st ->
                            FilterChip(selected = newStatus == st, onClick = { newStatus = st }, label = { Text(st.label) })
                        }
                    }
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Correction Reason (required for audit) *") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCorrectWithAudit(stu, selectedDate, correctionOldStatus, newStatus, reason)
                    studentToCorrect = null
                }) { Text("Apply & Log Audit") }
            },
            dismissButton = { TextButton(onClick = { studentToCorrect = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AttendanceRecordCard(log: AttendanceEntity) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(log.dateIso, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Marked by ${log.markedBy}${if (log.remarks.isNotBlank()) " • ${log.remarks}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(
                text = log.status.label,
                containerColor = when (log.status) {
                    AttendanceStatus.PRESENT -> Emerald100
                    AttendanceStatus.LATE -> Amber100
                    AttendanceStatus.ABSENT -> Crimson100
                    AttendanceStatus.EXCUSED -> Sky100
                },
                contentColor = when (log.status) {
                    AttendanceStatus.PRESENT -> Emerald600
                    AttendanceStatus.LATE -> Amber600
                    AttendanceStatus.ABSENT -> Crimson600
                    AttendanceStatus.EXCUSED -> Sky600
                }
            )
        }
    }
}
