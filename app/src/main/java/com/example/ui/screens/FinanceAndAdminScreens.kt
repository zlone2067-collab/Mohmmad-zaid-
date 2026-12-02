package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Sms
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.EmailDeliveryLogEntity
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.FeeStructureEntity
import com.example.data.local.NoticeEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.SmsDeliveryLogEntity
import com.example.data.local.StudentEntity
import com.example.data.local.UserEntity
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.BillingCycle
import com.example.domain.model.FeeStatus
import com.example.domain.model.NoticeAudience
import com.example.domain.model.NoticePriority
import com.example.domain.model.PaymentMethod
import com.example.domain.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.MetricCard
import com.example.ui.components.OfficialReceiptDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatTimestamp
import com.example.ui.state.EduSphereDashboardData
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber600
import com.example.ui.theme.Crimson100
import com.example.ui.theme.Crimson600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Gold700
import com.example.ui.theme.Navy800
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Sky100
import com.example.ui.theme.Sky600
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.Violet700

@Composable
fun FeesScreen(
    currentUser: UserEntity,
    school: SchoolEntity?,
    students: List<StudentEntity>,
    feeStructures: List<FeeStructureEntity>,
    invoices: List<FeeInvoiceEntity>,
    onCreateInvoice: (StudentEntity, String, String, Double, String, BillingCycle) -> Unit,
    onAddFeeStructure: (String, String, String, Double, BillingCycle) -> Unit,
    onGenerateClassInvoices: (FeeStructureEntity, String) -> Unit,
    onPayInvoice: (FeeInvoiceEntity, Double, PaymentMethod, (FeeInvoiceEntity) -> Unit) -> Unit,
    onShareReceiptPdf: (FeeInvoiceEntity) -> Unit,
    onSendFeeReminders: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var filterStatus by remember { mutableStateOf<FeeStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showStructureDialog by remember { mutableStateOf(false) }
    var invoiceToPay by remember { mutableStateOf<FeeInvoiceEntity?>(null) }
    var receiptToShow by remember { mutableStateOf<FeeInvoiceEntity?>(null) }

    val canCreate = currentUser.role.canManageFees
    val canPay = currentUser.role.canManageFees || currentUser.role == UserRole.PARENT

    val scopedInvoices = remember(invoices, currentUser, students, filterStatus) {
        val base = if (currentUser.role == UserRole.STUDENT || currentUser.role == UserRole.PARENT) {
            val targetId = currentUser.linkedStudentId.ifBlank { students.firstOrNull()?.id.orEmpty() }
            invoices.filter { it.studentId == targetId }
        } else {
            invoices
        }
        base.filter { filterStatus == null || it.status == filterStatus }
    }

    val totalCollected = scopedInvoices.sumOf { it.paidAmount }
    val totalPending = scopedInvoices.sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0.0) }

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 0 && students.isNotEmpty()) showCreateDialog = true else showStructureDialog = true },
                    containerColor = Violet600,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("fab_create_invoice")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Fee Item")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            if (canCreate) {
                TabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                ) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Invoices (${invoices.size})") })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Structures (${feeStructures.size})") })
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (tabIndex == 0 || !canCreate) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Collected", formatCurrency(totalCollected), "${scopedInvoices.count { it.status == FeeStatus.PAID }} receipts", Icons.Rounded.Payments, Emerald600, Modifier.weight(1f))
                    MetricCard("Outstanding", formatCurrency(totalPending), "${scopedInvoices.count { it.status != FeeStatus.PAID }} defaulters", Icons.Rounded.ReceiptLong, Crimson600, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (canCreate) {
                    OutlinedButton(
                        onClick = onSendFeeReminders,
                        modifier = Modifier.fillMaxWidth().testTag("send_fee_reminders_btn")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Automatic Fee Reminders to Defaulters")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text("All") })
                    FeeStatus.entries.forEach { st ->
                        FilterChip(selected = filterStatus == st, onClick = { filterStatus = st }, label = { Text(st.label) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (scopedInvoices.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Payments, "No Fee Invoices", "Fee demands and payment receipts will appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(scopedInvoices, key = { it.id }) { inv ->
                            val balance = (inv.totalAmount - inv.paidAmount).coerceAtLeast(0.0)
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inv.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${inv.studentName} • Class ${inv.className} • ${inv.billingCycle.label} • Due ${inv.dueDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(
                                            text = inv.status.label,
                                            containerColor = when (inv.status) {
                                                FeeStatus.PAID -> Emerald100
                                                FeeStatus.PARTIAL -> Sky100
                                                FeeStatus.PENDING -> Amber100
                                                FeeStatus.OVERDUE -> Crimson100
                                            },
                                            contentColor = when (inv.status) {
                                                FeeStatus.PAID -> Emerald600
                                                FeeStatus.PARTIAL -> Sky600
                                                FeeStatus.PENDING -> Amber600
                                                FeeStatus.OVERDUE -> Crimson600
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Total: ${formatCurrency(inv.totalAmount)} • Paid: ${formatCurrency(inv.paidAmount)}", style = MaterialTheme.typography.labelLarge)
                                            if (inv.receiptNumber.isNotBlank()) {
                                                Text("Receipt: ${inv.receiptNumber} (${inv.paymentMethod?.label ?: ""})", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                            }
                                            if (inv.reminderCount > 0) {
                                                Text("Reminders sent: ${inv.reminderCount}", style = MaterialTheme.typography.labelSmall, color = Amber600)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (inv.paidAmount > 0) {
                                                OutlinedButton(onClick = { receiptToShow = inv }) { Text("Receipt") }
                                            }
                                            if (balance > 0 && canPay) {
                                                Button(onClick = { invoiceToPay = inv }, colors = ButtonDefaults.buttonColors(containerColor = Violet600)) {
                                                    Text("Pay", color = PureWhite)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (feeStructures.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.ReceiptLong, "No Fee Structures", "Tap + to configure class-wise monthly or annual fee templates.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(feeStructures, key = { it.id }) { fs ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${fs.feeTitle} (Class ${fs.className})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${formatCurrency(fs.amount)} • ${fs.billingCycle.label} • ${fs.category}", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                    }
                                    Button(onClick = { onGenerateClassInvoices(fs, "2026-12-28") }, colors = ButtonDefaults.buttonColors(containerColor = Violet600)) {
                                        Text("Bill Class", color = PureWhite)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && students.isNotEmpty()) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var title by remember { mutableStateOf("Monthly Tuition Fee") }
        var category by remember { mutableStateOf("Tuition") }
        var amount by remember { mutableStateOf("9500") }
        var dueDate by remember { mutableStateOf("2026-12-28") }
        var cycle by remember { mutableStateOf(BillingCycle.MONTHLY) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Fee Invoice") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { st -> FilterChip(selected = selectedStudent.id == st.id, onClick = { selectedStudent = st }, label = { Text(st.fullName) }) }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Fee Title *") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BillingCycle.entries.forEach { c -> FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c.label) }) }
                    }
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (₹) *") }, singleLine = true)
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateInvoice(selectedStudent, title, category, amount.toDoubleOrNull() ?: 0.0, dueDate, cycle)
                    showCreateDialog = false
                }) { Text("Issue Invoice") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    if (showStructureDialog) {
        var cls by remember { mutableStateOf("10-A") }
        var title by remember { mutableStateOf("Tuition Fee") }
        var cat by remember { mutableStateOf("Tuition") }
        var amt by remember { mutableStateOf("9500") }
        var cycle by remember { mutableStateOf(BillingCycle.MONTHLY) }
        AlertDialog(
            onDismissRequest = { showStructureDialog = false },
            title = { Text("New Class Fee Structure") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Fee Title") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = amt, onValueChange = { amt = it }, label = { Text("Amount (₹)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BillingCycle.entries.forEach { c -> FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c.label) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddFeeStructure(cls, title, cat, amt.toDoubleOrNull() ?: 0.0, cycle)
                    showStructureDialog = false
                }) { Text("Save Structure") }
            },
            dismissButton = { TextButton(onClick = { showStructureDialog = false }) { Text("Cancel") } }
        )
    }

    invoiceToPay?.let { inv ->
        val balance = (inv.totalAmount - inv.paidAmount).coerceAtLeast(0.0)
        var payAmount by remember { mutableStateOf(balance.toInt().toString()) }
        var method by remember { mutableStateOf(PaymentMethod.UPI) }
        AlertDialog(
            onDismissRequest = { invoiceToPay = null },
            title = { Text("Record Fee Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${inv.studentName} — ${inv.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Outstanding Balance: ${formatCurrency(balance)}", style = MaterialTheme.typography.bodyMedium, color = Crimson600)
                    OutlinedTextField(value = payAmount, onValueChange = { payAmount = it }, label = { Text("Payment Amount (₹)") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = payAmount.toDoubleOrNull() ?: balance
                    onPayInvoice(inv, amt, method) { updated -> receiptToShow = updated }
                    invoiceToPay = null
                }) { Text("Confirm & Receipt") }
            },
            dismissButton = { TextButton(onClick = { invoiceToPay = null }) { Text("Cancel") } }
        )
    }

    receiptToShow?.let { inv ->
        OfficialReceiptDialog(
            invoice = inv,
            school = school,
            onSharePdf = { onShareReceiptPdf(inv) },
            onDismiss = { receiptToShow = null }
        )
    }
}

@Composable
fun NoticesScreen(
    currentUser: UserEntity,
    notices: List<NoticeEntity>,
    emailLogs: List<EmailDeliveryLogEntity>,
    smsLogs: List<SmsDeliveryLogEntity>,
    onPostNotice: (String, String, NoticeAudience, NoticePriority) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    val canPost = currentUser.role.canPostNotices

    Scaffold(
        floatingActionButton = {
            if (canPost && tabIndex == 0) {
                FloatingActionButton(onClick = { showCreate = true }, containerColor = Violet600, contentColor = PureWhite) {
                    Icon(Icons.Rounded.Add, contentDescription = "Post Notice")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            TabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.clip(RoundedCornerShape(14.dp))) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Notices (${notices.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Emails (${emailLogs.size})") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("SMS (${smsLogs.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (tabIndex) {
                0 -> if (notices.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Campaign, "No Notices Published", "School announcements appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                        items(notices, key = { it.id }) { notice ->
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            text = notice.priority.label.uppercase(),
                                            containerColor = when (notice.priority) {
                                                NoticePriority.URGENT -> Crimson100
                                                NoticePriority.IMPORTANT -> Violet100
                                                NoticePriority.NORMAL -> Sky100
                                            },
                                            contentColor = when (notice.priority) {
                                                NoticePriority.URGENT -> Crimson600
                                                NoticePriority.IMPORTANT -> Violet700
                                                NoticePriority.NORMAL -> Sky600
                                            }
                                        )
                                        StatusPill(notice.audience.label, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(notice.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(notice.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("By ${notice.authorName} • ${formatTimestamp(notice.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (currentUser.role.isManagement) {
                                            IconButton(onClick = { onDeleteNotice(notice.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete notice", tint = Crimson600)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> if (emailLogs.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Email, "No Email Logs", "Automated emails log their delivery status here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(emailLogs, key = { it.id }) { log ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(log.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusPill(log.status, if (log.status == "SENT") Emerald100 else Amber100, if (log.status == "SENT") Emerald600 else Amber600)
                                    }
                                    Text("To: ${log.recipientEmail} • ${log.provider}", style = MaterialTheme.typography.bodySmall, color = Violet700)
                                    Text(log.bodyPreview, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    if (log.errorMessage.isNotBlank()) Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = Crimson600)
                                }
                            }
                        }
                    }
                }

                2 -> if (smsLogs.isEmpty()) {
                    EmptyStateCard(Icons.Rounded.Sms, "No SMS Logs", "Parent absent and fee reminder SMS dispatches appear here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(smsLogs, key = { it.id }) { sms ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(sms.recipientPhone, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        StatusPill(sms.status, if (sms.status == "SENT") Emerald100 else Amber100, if (sms.status == "SENT") Emerald600 else Amber600)
                                    }
                                    Text(sms.message, style = MaterialTheme.typography.bodySmall)
                                    if (sms.errorMessage.isNotBlank()) Text(sms.errorMessage, style = MaterialTheme.typography.labelSmall, color = Crimson600)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var audience by remember { mutableStateOf(NoticeAudience.ALL) }
        var priority by remember { mutableStateOf(NoticePriority.IMPORTANT) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Publish Notice") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message *") })
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val options = if (currentUser.role == UserRole.SUPER_ADMIN) NoticeAudience.entries else NoticeAudience.entries.filter { it != NoticeAudience.GLOBAL_SCHOOLS }
                        options.forEach { aud -> FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud.label) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NoticePriority.entries.forEach { p -> FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onPostNotice(title, body, audience, priority); showCreate = false }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ReportsScreen(
    data: EduSphereDashboardData,
    onExportCsvReport: () -> Unit
) {
    val totalAtt = data.attendance.size.coerceAtLeast(1)
    val present = data.attendance.count { it.status == AttendanceStatus.PRESENT }
    val late = data.attendance.count { it.status == AttendanceStatus.LATE }
    val absent = data.attendance.count { it.status == AttendanceStatus.ABSENT }

    val totalBilled = data.invoices.sumOf { it.totalAmount }.coerceAtLeast(1.0)
    val totalCollected = data.invoices.sumOf { it.paidAmount }
    val collectionRatio = ((totalCollected / totalBilled) * 100).toInt().coerceIn(0, 100)

    val topGrades = data.examResults.count { it.grade == "A+" || it.grade == "A" }
    val midGrades = data.examResults.count { it.grade == "B+" || it.grade == "B" }
    val otherGrades = (data.examResults.size - topGrades - midGrades).coerceAtLeast(0)
    val examTotal = data.examResults.size.coerceAtLeast(1)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            GradientHeroCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, tint = PureWhite)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analytics & Executive Exports", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("${data.activeSchool?.name ?: "Platform"} (${data.activeSchool?.schoolCode ?: "PLATFORM"})", style = MaterialTheme.typography.bodyMedium, color = PureWhite.copy(alpha = 0.85f))
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onExportCsvReport,
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite),
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Violet700, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Excel CSV Report", color = Violet700, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Attendance Distribution (${data.attendance.size} logs)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AnalyticsBarRow("Present", present, totalAtt, Emerald600)
                    AnalyticsBarRow("Late", late, totalAtt, Amber600)
                    AnalyticsBarRow("Absent", absent, totalAtt, Crimson600)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Fee Collection Progress ($collectionRatio%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${formatCurrency(totalCollected)} collected of ${formatCurrency(data.invoices.sumOf { it.totalAmount })}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(modifier = Modifier.fillMaxWidth(collectionRatio / 100f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Violet600))
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Exam Grade Breakdown (${data.examResults.size} evaluations)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AnalyticsBarRow("Distinction (A+ / A)", topGrades, examTotal, Violet600)
                    AnalyticsBarRow("Proficient (B+ / B)", midGrades, examTotal, Navy800)
                    AnalyticsBarRow("Needs Support (C / D / F)", otherGrades, examTotal, Amber600)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Sports & Athletics Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${data.athletes.size} Registered Athletes • ${data.competitions.size} Tournaments • ${data.medals.size} Medals Awarded", style = MaterialTheme.typography.bodyMedium, color = Gold700, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AnalyticsBarRow(label: String, count: Int, total: Int, color: Color) {
    val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$count (${(fraction * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(modifier = Modifier.fillMaxWidth(fraction).height(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
        }
    }
}
