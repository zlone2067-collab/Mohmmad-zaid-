package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.EmailDeliveryLogEntity
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.SchoolEntity
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.FeeStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SchoolStatus
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldCrestBadge
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.MetricCard
import com.example.ui.components.OfficialReceiptDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatTimestamp
import com.example.ui.state.AppDestination
import com.example.ui.state.EduSphereDashboardData
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Crimson100
import com.example.ui.theme.Crimson600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold700
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Sky100
import com.example.ui.theme.Sky600
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate700
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.Violet700

@Composable
fun RoleDashboardScreen(
    data: EduSphereDashboardData,
    onNavigate: (AppDestination) -> Unit,
    onSwitchSchool: (String) -> Unit,
    onPayInvoice: (FeeInvoiceEntity, Double, PaymentMethod) -> Unit,
    onShareReceiptPdf: (FeeInvoiceEntity) -> Unit,
    onToggleHomework: (String, Boolean) -> Unit,
    onAddClass: (String, String, String, Int) -> Unit,
    onAddSubject: (String, String, String, String) -> Unit,
    onAddSession: (String, String, String, Boolean) -> Unit,
    onAddEvent: (String, String, String, String) -> Unit,
    onEditSchool: (SchoolEntity) -> Unit
) {
    val user = data.currentUser ?: return
    val school = data.activeSchool
    var receiptToView by remember { mutableStateOf<FeeInvoiceEntity?>(null) }

    // Academic Setup Dialog states (School Admin / Principal)
    var showClassDialog by remember { mutableStateOf(false) }
    var showSubjectDialog by remember { mutableStateOf(false) }
    var showSessionDialog by remember { mutableStateOf(false) }
    var showEventDialog by remember { mutableStateOf(false) }
    var showSchoolProfileDialog by remember { mutableStateOf(false) }

    val presentCount = data.attendance.count { it.status == AttendanceStatus.PRESENT }
    val attendanceRate = if (data.attendance.isEmpty()) 100 else (presentCount * 100) / data.attendance.size
    val collected = data.invoices.sumOf { it.paidAmount }
    val totalBilled = data.invoices.sumOf { it.totalAmount }
    val pendingDues = (totalBilled - collected).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GradientHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(50), color = PureWhite.copy(alpha = 0.18f)) {
                        Text(
                            text = "${user.role.displayName.uppercase()} PORTAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    GoldCrestBadge(
                        text = if (user.role == UserRole.SUPER_ADMIN) {
                            "PLATFORM • ${school?.schoolCode ?: ""}"
                        } else {
                            "${school?.schoolCode ?: user.schoolCode} • ${school?.subscriptionPlan?.label ?: "Pro"}"
                        }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text("Hello, ${user.fullName}", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (user.role == UserRole.SUPER_ADMIN) {
                        "Managing ${data.allSchools.size} schools • Inspecting ${school?.name ?: "Platform"}"
                    } else {
                        "${school?.name ?: "School"} • ${school?.board ?: ""} • ${school?.city ?: ""} • ID: ${user.loginId.ifBlank { user.email }}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite.copy(alpha = 0.88f)
                )
            }
        }

        when (user.role) {
            UserRole.SUPER_ADMIN -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard(
                            title = "Registered Schools",
                            value = "${data.allSchools.size}",
                            subtitle = "${data.allSchools.count { it.status == SchoolStatus.ACTIVE }} active tenants",
                            icon = Icons.Rounded.Domain,
                            accentColor = Violet600,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.SCHOOLS) }
                        )
                        MetricCard(
                            title = "Total Students",
                            value = "${data.platformStudentsCount}",
                            subtitle = "${data.platformStaffCount} staff platform-wide",
                            icon = Icons.Rounded.People,
                            accentColor = Navy800,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.DIRECTORY) }
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard(
                            title = "Platform Revenue",
                            value = formatCurrency(data.platformCollectedRevenue),
                            subtitle = "Collected across schools",
                            icon = Icons.Rounded.Payments,
                            accentColor = Emerald600,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.FEES) }
                        )
                        MetricCard(
                            title = "Pending Dues",
                            value = formatCurrency(data.platformPendingRevenue),
                            subtitle = "Outstanding school bills",
                            icon = Icons.Rounded.Assessment,
                            accentColor = Amber600,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.REPORTS) }
                        )
                    }
                }
                item {
                    val sentEmails = data.emailLogs.count { it.status == "SENT" }
                    val pendingConfigEmails = data.emailLogs.count { it.status == "CONFIG_REQUIRED" }
                    val failedEmails = data.emailLogs.count { it.status == "FAILED" }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = Violet600)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Email & SMS Gateway Health", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                StatusPill(
                                    text = if (data.integrationConfig.hasEmailApiKey) "Provider Ready" else "Setup Needed",
                                    containerColor = if (data.integrationConfig.hasEmailApiKey) Emerald100 else Amber100,
                                    contentColor = if (data.integrationConfig.hasEmailApiKey) Emerald600 else Amber600
                                )
                            }
                            Text(
                                "Emails: $sentEmails Sent • $pendingConfigEmails Awaiting Provider Config • $failedEmails Failed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onNavigate(AppDestination.SCHOOLS) }, modifier = Modifier.weight(1f)) {
                                    Text("Schools & Invites")
                                }
                                Button(
                                    onClick = { onNavigate(AppDestination.SETTINGS) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Navy900)
                                ) {
                                    Text("Configure Keys", color = PureWhite)
                                }
                            }
                        }
                    }
                }
                item {
                    SectionHeader("Multi-School Workspaces", "Manage All") { onNavigate(AppDestination.SCHOOLS) }
                }
                items(data.allSchools, key = { it.id }) { itemSchool ->
                    val isSelected = itemSchool.id == school?.id
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Violet100.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(itemSchool.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(itemSchool.schoolCode, Navy900, PureWhite)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${itemSchool.city} • ${itemSchool.subscriptionPlan.label} • ${itemSchool.status.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onSwitchSchool(itemSchool.id) }) {
                                Text(if (isSelected) "Active" else "Inspect")
                            }
                        }
                    }
                }
            }

            UserRole.SCHOOL_ADMIN, UserRole.PRINCIPAL, UserRole.TEACHER, UserRole.ACCOUNTANT -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard(
                            title = "Students",
                            value = "${data.students.size}",
                            subtitle = "${data.staff.size} staff • ${data.classes.size} classes",
                            icon = Icons.Rounded.People,
                            accentColor = Navy800,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.DIRECTORY) }
                        )
                        MetricCard(
                            title = "Attendance",
                            value = "$attendanceRate%",
                            subtitle = "$presentCount/${data.attendance.size.coerceAtLeast(1)} logs",
                            icon = Icons.Rounded.Checklist,
                            accentColor = Emerald600,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.ATTENDANCE) }
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard(
                            title = "Fees Collected",
                            value = formatCurrency(collected),
                            subtitle = "${data.invoices.count { it.status == FeeStatus.PAID }} receipts",
                            icon = Icons.Rounded.Payments,
                            accentColor = Violet600,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.FEES) }
                        )
                        MetricCard(
                            title = "Sports & Medals",
                            value = "${data.athletes.size}",
                            subtitle = "${data.medals.size} medals won",
                            icon = Icons.Rounded.EmojiEvents,
                            accentColor = Gold700,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppDestination.SPORTS) }
                        )
                    }
                }

                if (user.role == UserRole.TEACHER && user.linkedClassName.isNotBlank()) {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Assigned Class: ${user.linkedClassName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    val classStudents = data.students.count { it.className.equals(user.linkedClassName, true) }
                                    Text("$classStudents students enrolled • Ready for Morning Attendance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = { onNavigate(AppDestination.ATTENDANCE) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Violet600)
                                ) {
                                    Text("Take Roll", color = PureWhite)
                                }
                            }
                        }
                    }
                }

                if (user.role == UserRole.SCHOOL_ADMIN || user.role == UserRole.PRINCIPAL) {
                    item {
                        SectionHeader("School Configuration & Academic Setup")
                        Spacer(modifier = Modifier.height(6.dp))
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Active Session: ${data.sessions.firstOrNull { it.isCurrent }?.sessionName ?: "2026-2027"} • ${data.classes.size} Classes • ${data.subjects.size} Subjects • ${data.events.size} Events",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Violet700,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = { showClassDialog = true }) {
                                        Icon(Icons.Rounded.Class, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+ Class")
                                    }
                                    OutlinedButton(onClick = { showSubjectDialog = true }) {
                                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+ Subject")
                                    }
                                    OutlinedButton(onClick = { showSessionDialog = true }) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+ Session")
                                    }
                                    OutlinedButton(onClick = { showEventDialog = true }) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+ Event")
                                    }
                                    OutlinedButton(onClick = { showSchoolProfileDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Profile & Logo")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            UserRole.STUDENT, UserRole.PARENT -> {
                val studentId = user.linkedStudentId.ifBlank { data.students.firstOrNull()?.id.orEmpty() }
                val student = data.students.find { it.id == studentId } ?: data.students.firstOrNull()
                val myAttendance = data.attendance.filter { it.studentId == studentId }
                val myAttRate = if (myAttendance.isEmpty()) 100 else (myAttendance.count { it.status == AttendanceStatus.PRESENT } * 100) / myAttendance.size
                val myResults = data.examResults.filter { it.studentId == studentId }
                val avgPct = if (myResults.isEmpty()) 0 else myResults.sumOf { (it.marksObtained * 100) / it.maxMarks.coerceAtLeast(1) } / myResults.size
                val myInvoices = data.invoices.filter { it.studentId == studentId }
                val myDue = myInvoices.sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0.0) }
                val myHomework = data.homework.filter {
                    student?.className.isNullOrBlank() || it.className.equals(student?.className, ignoreCase = true)
                }

                item {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student?.fullName ?: user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Class ${student?.className ?: user.linkedClassName} • Roll #${student?.rollNo ?: 1} • Adm: ${student?.admissionNo ?: "—"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = if (user.role == UserRole.PARENT) "WARD LINKED" else "STUDENT",
                                    containerColor = Violet100,
                                    contentColor = Violet700
                                )
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("My Attendance", "$myAttRate%", "${myAttendance.size} days logged", Icons.Rounded.Checklist, Emerald600, Modifier.weight(1f)) { onNavigate(AppDestination.ATTENDANCE) }
                        MetricCard("Exam Average", "$avgPct%", "${myResults.size} subjects graded", Icons.Rounded.MenuBook, Violet600, Modifier.weight(1f)) { onNavigate(AppDestination.EXAMS) }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("Fee Balance", formatCurrency(myDue), "${myInvoices.count { it.status != FeeStatus.PAID }} bills", Icons.Rounded.Payments, if (myDue > 0) Crimson600 else Emerald600, Modifier.weight(1f)) { onNavigate(AppDestination.FEES) }
                        MetricCard("Homework", "${myHomework.count { !it.isCompleted }}", "Open tasks", Icons.Rounded.Schedule, Sky600, Modifier.weight(1f)) { onNavigate(AppDestination.TIMETABLE) }
                    }
                }

                if (myInvoices.isNotEmpty()) {
                    item { SectionHeader("Fee Invoices & Instant Receipts", "View All") { onNavigate(AppDestination.FEES) } }
                    items(myInvoices, key = { it.id }) { inv ->
                        val due = (inv.totalAmount - inv.paidAmount).coerceAtLeast(0.0)
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Total ${formatCurrency(inv.totalAmount)} • Due ${inv.dueDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (due > 0 && user.role == UserRole.PARENT) {
                                    Button(onClick = { onPayInvoice(inv, due, PaymentMethod.UPI) }, colors = ButtonDefaults.buttonColors(containerColor = Violet600)) {
                                        Text("Pay ${formatCurrency(due)}", color = PureWhite)
                                    }
                                } else {
                                    OutlinedButton(onClick = { receiptToView = inv }) { Text("Receipt") }
                                }
                            }
                        }
                    }
                }

                if (myHomework.isNotEmpty()) {
                    item { SectionHeader("Recent Homework", "Submit Online") { onNavigate(AppDestination.TIMETABLE) } }
                    items(myHomework.take(3), key = { it.id }) { hw ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onToggleHomework(hw.id, !hw.isCompleted) }.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${hw.subject} • ${hw.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Due ${hw.dueDateIso} • ${hw.submissionStatus.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    text = if (hw.isCompleted) "Done" else "Pending",
                                    containerColor = if (hw.isCompleted) Emerald100 else Amber100,
                                    contentColor = if (hw.isCompleted) Emerald600 else Amber600
                                )
                            }
                        }
                    }
                }
            }
        }

        // School Calendar Events preview
        if (data.events.isNotEmpty()) {
            item { SectionHeader("School Calendar Events") }
            items(data.events.take(3), key = { it.id }) { ev ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp), color = Gold100) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Gold700, modifier = Modifier.padding(10.dp).size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${ev.eventDateIso} • ${ev.category} • ${ev.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Quick Module Launcher Grid
        item {
            SectionHeader("All Modules")
            Spacer(modifier = Modifier.height(8.dp))
            val modules = AppDestination.allModulesForRole(user.role).filter { it != AppDestination.DASHBOARD }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modules.chunked(2).forEach { rowModules ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowModules.forEach { dest ->
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onNavigate(dest) }
                                    .testTag("module_${dest.name.lowercase()}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Violet100),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(dest.selectedIcon, contentDescription = dest.label, tint = Violet700, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(dest.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (rowModules.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    receiptToView?.let { inv ->
        OfficialReceiptDialog(
            invoice = inv,
            school = school,
            onSharePdf = { onShareReceiptPdf(inv) },
            onDismiss = { receiptToView = null }
        )
    }

    if (showClassDialog && school != null) {
        var cls by remember { mutableStateOf("8-A") }
        var sec by remember { mutableStateOf("A") }
        var teacher by remember { mutableStateOf(data.staff.firstOrNull()?.fullName ?: "") }
        var cap by remember { mutableStateOf("40") }
        AlertDialog(
            onDismissRequest = { showClassDialog = false },
            title = { Text("Add Class & Section") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class Name (e.g. 8-A)") }, singleLine = true)
                    OutlinedTextField(value = sec, onValueChange = { sec = it }, label = { Text("Section") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Class Teacher") }, singleLine = true)
                    OutlinedTextField(value = cap, onValueChange = { cap = it }, label = { Text("Capacity") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddClass(cls, sec, teacher, cap.toIntOrNull() ?: 40); showClassDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showClassDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSubjectDialog) {
        var code by remember { mutableStateOf("ENG-10") }
        var name by remember { mutableStateOf("English Literature") }
        var cls by remember { mutableStateOf("10-A") }
        var teacher by remember { mutableStateOf(data.staff.firstOrNull()?.fullName ?: "") }
        AlertDialog(
            onDismissRequest = { showSubjectDialog = false },
            title = { Text("Add Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Subject Code") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name") }, singleLine = true)
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Assigned Teacher") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddSubject(code, name, cls, teacher); showSubjectDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSubjectDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSessionDialog) {
        var name by remember { mutableStateOf("2027-2028") }
        var start by remember { mutableStateOf("2027-04-01") }
        var end by remember { mutableStateOf("2028-03-31") }
        AlertDialog(
            onDismissRequest = { showSessionDialog = false },
            title = { Text("New Academic Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Session Name") }, singleLine = true)
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Date (YYYY-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddSession(name, start, end, true); showSessionDialog = false }) { Text("Activate Session") }
            },
            dismissButton = { TextButton(onClick = { showSessionDialog = false }) { Text("Cancel") } }
        )
    }

    if (showEventDialog) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("2026-12-22") }
        var cat by remember { mutableStateOf("Academic") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            title = { Text("Add School Calendar Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category (Sports/Academic/Holiday)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = { onAddEvent(title, date, cat, desc); showEventDialog = false }) { Text("Add Event") }
            },
            dismissButton = { TextButton(onClick = { showEventDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSchoolProfileDialog && school != null) {
        var sName by remember { mutableStateOf(school.name) }
        var sAddr by remember { mutableStateOf(school.address) }
        var sPhone by remember { mutableStateOf(school.phone) }
        var sEmail by remember { mutableStateOf(school.email) }
        var sLogo by remember { mutableStateOf(school.logoUri) }
        val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) sLogo = uri.toString()
        }
        AlertDialog(
            onDismissRequest = { showSchoolProfileDialog = false },
            title = { Text("School Profile & Logo") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("School Name") }, singleLine = true)
                    OutlinedTextField(value = sAddr, onValueChange = { sAddr = it }, label = { Text("Address") })
                    OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text("Contact Phone") }, singleLine = true)
                    OutlinedTextField(value = sEmail, onValueChange = { sEmail = it }, label = { Text("Official Email") }, singleLine = true)
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (sLogo.isBlank()) "Pick School Logo Photo" else "Logo Selected ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditSchool(school.copy(name = sName, address = sAddr, phone = sPhone, email = sEmail, logoUri = sLogo))
                    showSchoolProfileDialog = false
                }) { Text("Save Profile") }
            },
            dismissButton = { TextButton(onClick = { showSchoolProfileDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SchoolsRegistryScreen(
    schools: List<SchoolEntity>,
    emailLogs: List<EmailDeliveryLogEntity>,
    activeSchoolId: String?,
    isSuperAdmin: Boolean,
    onSwitchSchool: (String) -> Unit,
    onUpdateStatus: (String, SchoolStatus) -> Unit,
    onUpdateSubscription: (String, SubscriptionPlan, String) -> Unit,
    onEditSchool: (SchoolEntity) -> Unit,
    onResendInvitation: (String, Boolean) -> Unit,
    onRegisterSchool: (
        schoolName: String,
        city: String,
        address: String,
        board: String,
        phone: String,
        schoolEmail: String,
        principalName: String,
        adminName: String,
        adminEmail: String,
        plan: SubscriptionPlan,
        selfSelectedPassword: String?
    ) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var schoolToEdit by remember { mutableStateOf<SchoolEntity?>(null) }
    var schoolForSub by remember { mutableStateOf<SchoolEntity?>(null) }

    val filtered = remember(schools, search) {
        schools.filter {
            search.isBlank() ||
                it.name.contains(search, ignoreCase = true) ||
                it.schoolCode.contains(search, ignoreCase = true) ||
                it.city.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (isSuperAdmin && tabIndex == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = Violet600,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("fab_add_school")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Register School")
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
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Schools (${schools.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Email Logs (${emailLogs.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (tabIndex == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search by School Name, City, or ID...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (filtered.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Apartment, "No Schools Found", "Tap + to register a new school and generate its unique School ID.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(filtered, key = { it.id }) { school ->
                            val isActive = school.id == activeSchoolId
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(school.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${school.city} • ${school.board} • Principal: ${school.principalName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                "${school.subscriptionPlan.label} Plan (₹${school.subscriptionPlan.monthlyPrice.toInt()}/mo) • Exp: ${school.subscriptionExpiry}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Gold700,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        StatusPill(
                                            text = school.status.label,
                                            containerColor = when (school.status) {
                                                SchoolStatus.ACTIVE -> Emerald100
                                                SchoolStatus.TRIAL -> Sky100
                                                SchoolStatus.SUSPENDED -> Amber100
                                                SchoolStatus.DEACTIVATED -> Crimson100
                                            },
                                            contentColor = when (school.status) {
                                                SchoolStatus.ACTIVE -> Emerald600
                                                SchoolStatus.TRIAL -> Sky600
                                                SchoolStatus.SUSPENDED -> Amber600
                                                SchoolStatus.DEACTIVATED -> Crimson600
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = Navy900) {
                                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(school.schoolCode, style = MaterialTheme.typography.labelMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (isSuperAdmin) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                IconButton(onClick = { schoolToEdit = school }) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit school", tint = Navy900)
                                                }
                                                IconButton(onClick = { schoolForSub = school }) {
                                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Manage subscription", tint = Gold700)
                                                }
                                                Button(
                                                    onClick = { onSwitchSchool(school.id) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = if (isActive) Emerald600 else Violet600)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.SwapHoriz,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = PureWhite
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(if (isActive) "Active" else "Inspect", color = PureWhite)
                                                }
                                            }
                                        }
                                    }
                                    if (isSuperAdmin) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(onClick = {
                                                val next = when (school.status) {
                                                    SchoolStatus.ACTIVE -> SchoolStatus.SUSPENDED
                                                    SchoolStatus.SUSPENDED -> SchoolStatus.DEACTIVATED
                                                    else -> SchoolStatus.ACTIVE
                                                }
                                                onUpdateStatus(school.id, next)
                                            }) {
                                                Text(
                                                    when (school.status) {
                                                        SchoolStatus.ACTIVE -> "Suspend"
                                                        SchoolStatus.SUSPENDED -> "Deactivate"
                                                        else -> "Activate"
                                                    }
                                                )
                                            }
                                            OutlinedButton(onClick = { onResendInvitation(school.id, false) }) {
                                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Resend Invite")
                                            }
                                            OutlinedButton(onClick = { onResendInvitation(school.id, true) }) {
                                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Send Reminder")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (emailLogs.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Email, "No Email Delivery Logs Yet", "Registration confirmations, activation links, and reminders appear here with real HTTP status.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(emailLogs, key = { it.id }) { log ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(log.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusPill(
                                            text = log.status,
                                            containerColor = when (log.status) {
                                                "SENT" -> Emerald100
                                                "CONFIG_REQUIRED" -> Amber100
                                                else -> Crimson100
                                            },
                                            contentColor = when (log.status) {
                                                "SENT" -> Emerald600
                                                "CONFIG_REQUIRED" -> Amber600
                                                else -> Crimson600
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("To: ${log.recipientEmail} • Template: ${log.templateType} • Provider: ${log.provider}", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                    Text(log.bodyPreview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    if (log.errorMessage.isNotBlank()) {
                                        Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = Crimson600)
                                    }
                                    Text(formatTimestamp(log.sentAt), style = MaterialTheme.typography.labelSmall, color = Slate700)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var board by remember { mutableStateOf("CBSE") }
        var phone by remember { mutableStateOf("") }
        var principal by remember { mutableStateOf("") }
        var adminName by remember { mutableStateOf("") }
        var adminEmail by remember { mutableStateOf("") }
        var plan by remember { mutableStateOf(SubscriptionPlan.PRO) }
        var adminPass by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Register New School") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("School Name *") }, singleLine = true)
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City *") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true)
                    OutlinedTextField(value = board, onValueChange = { board = it }, label = { Text("Board (CBSE/ICSE/IB)") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Principal Name") }, singleLine = true)
                    OutlinedTextField(value = adminName, onValueChange = { adminName = it }, label = { Text("Admin Name *") }, singleLine = true)
                    OutlinedTextField(value = adminEmail, onValueChange = { adminEmail = it }, label = { Text("Admin Email *") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubscriptionPlan.entries.forEach { p ->
                            FilterChip(selected = plan == p, onClick = { plan = p }, label = { Text(p.label) })
                        }
                    }
                    OutlinedTextField(value = adminPass, onValueChange = { adminPass = it }, label = { Text("Optional Password (blank = Activation Link)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRegisterSchool(name, city, address, board, phone, adminEmail, principal, adminName, adminEmail, plan, adminPass.takeIf { it.isNotBlank() })
                    showAddDialog = false
                }) { Text("Create School") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    schoolToEdit?.let { s ->
        var name by remember { mutableStateOf(s.name) }
        var city by remember { mutableStateOf(s.city) }
        var address by remember { mutableStateOf(s.address) }
        var phone by remember { mutableStateOf(s.phone) }
        var email by remember { mutableStateOf(s.email) }
        var principal by remember { mutableStateOf(s.principalName) }

        AlertDialog(
            onDismissRequest = { schoolToEdit = null },
            title = { Text("Edit School (${s.schoolCode})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("School Name") }, singleLine = true)
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Official Email") }, singleLine = true)
                    OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Principal Name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditSchool(s.copy(name = name, city = city, address = address, phone = phone, email = email, principalName = principal))
                    schoolToEdit = null
                }) { Text("Save Changes") }
            },
            dismissButton = { TextButton(onClick = { schoolToEdit = null }) { Text("Cancel") } }
        )
    }

    schoolForSub?.let { s ->
        var plan by remember { mutableStateOf(s.subscriptionPlan) }
        var expiry by remember { mutableStateOf(s.subscriptionExpiry) }
        AlertDialog(
            onDismissRequest = { schoolForSub = null },
            title = { Text("Manage Subscription (${s.schoolCode})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.name, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubscriptionPlan.entries.forEach { p ->
                            FilterChip(selected = plan == p, onClick = { plan = p }, label = { Text("${p.label} (₹${p.monthlyPrice.toInt()})") })
                        }
                    }
                    OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date (YYYY-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSubscription(s.id, plan, expiry)
                    schoolForSub = null
                }) { Text("Update Plan") }
            },
            dismissButton = { TextButton(onClick = { schoolForSub = null }) { Text("Cancel") } }
        )
    }
}
