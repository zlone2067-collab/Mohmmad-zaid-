package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SchoolEntity
import com.example.domain.model.SubscriptionPlan
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold700
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.Violet700

private data class QuickDemoRole(
    val label: String,
    val schoolCode: String,
    val email: String,
    val subtitle: String
)

private val demoRoles = listOf(
    QuickDemoRole("Super Admin", "PLATFORM", "zaid.super@edusphere.pro", "Platform Owner"),
    QuickDemoRole("School Admin", "EDU-1001", "admin@horizon.edu", "Horizon Academy"),
    QuickDemoRole("Principal", "EDU-1001", "principal@horizon.edu", "Horizon Academy"),
    QuickDemoRole("Teacher", "EDU-1001", "teacher@horizon.edu", "Class 10-A"),
    QuickDemoRole("Accountant", "EDU-1001", "accounts@horizon.edu", "Finance Desk"),
    QuickDemoRole("Student", "EDU-1001", "aarav@horizon.edu", "Aarav Sharma"),
    QuickDemoRole("Parent", "EDU-1001", "parent.sharma@horizon.edu", "Rajesh Sharma"),
    QuickDemoRole("School 2 Admin", "EDU-2002", "admin@crestwood.edu", "Crestwood STEM")
)

@Composable
fun AuthScreen(
    schools: List<SchoolEntity>,
    isBusy: Boolean,
    onLogin: (schoolCode: String, identifier: String, password: String) -> Unit,
    onQuickDemoLogin: (email: String, schoolCode: String) -> Unit,
    onActivateAccount: (schoolCode: String, token: String, newPassword: String) -> Unit,
    onRequestPasswordReset: (schoolCode: String, identifier: String) -> Unit,
    onConfirmPasswordReset: (schoolCode: String, token: String, newPassword: String) -> Unit,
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
    var selectedTab by remember { mutableIntStateOf(0) }
    var schoolCode by remember { mutableStateOf("EDU-1001") }
    var identifier by remember { mutableStateOf("admin@horizon.edu") }
    var password by remember { mutableStateOf("Horizon@Adm1") }
    var showPassword by remember { mutableStateOf(false) }

    // Activation state
    var actSchoolCode by remember { mutableStateOf("") }
    var actToken by remember { mutableStateOf("") }
    var actPassword by remember { mutableStateOf("") }

    // Password recovery dialog
    var showResetDialog by remember { mutableStateOf(false) }

    // School registration state
    var regSchoolName by remember { mutableStateOf("") }
    var regCity by remember { mutableStateOf("") }
    var regAddress by remember { mutableStateOf("") }
    var regBoard by remember { mutableStateOf("CBSE") }
    var regPhone by remember { mutableStateOf("") }
    var regSchoolEmail by remember { mutableStateOf("") }
    var regPrincipal by remember { mutableStateOf("") }
    var regAdminName by remember { mutableStateOf("") }
    var regAdminEmail by remember { mutableStateOf("") }
    var regPlan by remember { mutableStateOf(SubscriptionPlan.PRO) }
    var regPassword by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_campus_1796238217537),
                    contentDescription = "EduSphere Pro Campus Skyline",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Navy900.copy(alpha = 0.78f),
                                    Navy800.copy(alpha = 0.85f),
                                    Violet600.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Gold100.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = Gold700, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "MULTI-SCHOOL SAAS ERP • 100+ FEATURES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold700,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = PureWhite
                        )
                        Text(
                            text = stringResource(id = R.string.app_tagline),
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp))
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = { Text("Sign In", fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag("tab_sign_in")
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("Activate", fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag("tab_activate")
                            )
                            Tab(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                text = { Text("New School", fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag("tab_register_school")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        when (selectedTab) {
                            0 -> {
                                Text(
                                    text = "Select a registered school or enter PLATFORM for Super Admin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (schools.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = schoolCode.equals("PLATFORM", ignoreCase = true),
                                            onClick = { schoolCode = "PLATFORM" },
                                            label = { Text("PLATFORM") }
                                        )
                                        schools.forEach { school ->
                                            FilterChip(
                                                selected = schoolCode.equals(school.schoolCode, ignoreCase = true),
                                                onClick = { schoolCode = school.schoolCode },
                                                label = { Text("${school.schoolCode} • ${school.name.take(12)}") }
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = schoolCode,
                                    onValueChange = { schoolCode = it.uppercase() },
                                    label = { Text("Unique School ID") },
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("login_school_code")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = identifier,
                                    onValueChange = { identifier = it },
                                    label = { Text("Email or Unique Login ID") },
                                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("login_email")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text("Password") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Toggle password visibility"
                                            )
                                        }
                                    },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("login_password")
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { showResetDialog = true }) {
                                        Text("Forgot / Reset Password?")
                                    }
                                }
                                Button(
                                    onClick = { onLogin(schoolCode, identifier, password) },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("login_submit_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Navy900)
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = PureWhite, strokeWidth = 2.dp)
                                    } else {
                                        Text("Sign In Securely", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    }
                                }
                            }

                            1 -> {
                                Text(
                                    text = "Activate your School Admin, Teacher, Student, or Parent account using the activation token from your registration email and create your own password.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = actSchoolCode,
                                    onValueChange = { actSchoolCode = it.uppercase() },
                                    label = { Text("School ID (e.g. EDU-3003) *") },
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("activate_school_code")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = actToken,
                                    onValueChange = { actToken = it },
                                    label = { Text("Activation Token *") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("activate_token")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = actPassword,
                                    onValueChange = { actPassword = it },
                                    label = { Text("Create Your Password (min 6 chars) *") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("activate_new_password")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onActivateAccount(actSchoolCode, actToken, actPassword) },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("activate_submit_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Violet600)
                                ) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = PureWhite)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Activate & Create Password", color = PureWhite)
                                }
                            }

                            2 -> {
                                Text(
                                    text = "Register a new school tenant with auto-generated School ID, automated activation email, and subscription plan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = regSchoolName,
                                    onValueChange = { regSchoolName = it },
                                    label = { Text("School Name *") },
                                    leadingIcon = { Icon(Icons.Rounded.Apartment, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_school_name")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = regCity,
                                        onValueChange = { regCity = it },
                                        label = { Text("City *") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = regBoard,
                                        onValueChange = { regBoard = it },
                                        label = { Text("Board (CBSE/ICSE)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = regAddress,
                                    onValueChange = { regAddress = it },
                                    label = { Text("Campus Address") },
                                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = regPhone,
                                        onValueChange = { regPhone = it },
                                        label = { Text("Contact Phone") },
                                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = regPrincipal,
                                        onValueChange = { regPrincipal = it },
                                        label = { Text("Principal Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = regSchoolEmail,
                                    onValueChange = { regSchoolEmail = it },
                                    label = { Text("Official School Email") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = regAdminName,
                                    onValueChange = { regAdminName = it },
                                    label = { Text("School Admin Full Name *") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = regAdminEmail,
                                    onValueChange = { regAdminEmail = it },
                                    label = { Text("School Admin Login Email *") },
                                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_admin_email")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Subscription Tier", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SubscriptionPlan.entries.forEach { p ->
                                        FilterChip(
                                            selected = regPlan == p,
                                            onClick = { regPlan = p },
                                            label = { Text("${p.label} (₹${p.monthlyPrice.toInt()})") }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = regPassword,
                                    onValueChange = { regPassword = it },
                                    label = { Text("Set Password Now (or leave blank for Activation Link)") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_admin_password")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        onRegisterSchool(
                                            regSchoolName, regCity, regAddress, regBoard, regPhone,
                                            regSchoolEmail, regPrincipal, regAdminName, regAdminEmail,
                                            regPlan, regPassword.takeIf { it.isNotBlank() }
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("register_school_submit"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Violet600)
                                ) {
                                    Text("Register School & Generate ID", color = PureWhite)
                                }
                            }
                        }
                    }
                }

                // One-Tap Demo Role Access
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = Violet600)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("One-Tap Role Portal Access", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Explore all 7 roles across Horizon (EDU-1001) & Crestwood (EDU-2002):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            demoRoles.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { role ->
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    schoolCode = role.schoolCode
                                                    identifier = role.email
                                                    onQuickDemoLogin(role.email, role.schoolCode)
                                                }
                                                .testTag("quick_role_${role.label.lowercase().replace(" ", "_")}"),
                                            color = Violet100.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                                Text(role.label, style = MaterialTheme.typography.labelLarge, color = Violet700, fontWeight = FontWeight.Bold)
                                                Text("${role.schoolCode} • ${role.subtitle}", style = MaterialTheme.typography.bodySmall, color = Navy800)
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${stringResource(id = R.string.app_name)} • ${stringResource(id = R.string.app_tagline)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(id = R.string.developed_by),
                        style = MaterialTheme.typography.labelSmall,
                        color = Violet600,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        var rCode by remember { mutableStateOf(schoolCode) }
        var rIdent by remember { mutableStateOf(identifier) }
        var rToken by remember { mutableStateOf("") }
        var rNewPwd by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Password Recovery") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rCode, onValueChange = { rCode = it.uppercase() }, label = { Text("School ID") }, singleLine = true)
                    OutlinedTextField(value = rIdent, onValueChange = { rIdent = it }, label = { Text("Email or Login ID") }, singleLine = true)
                    OutlinedButton(
                        onClick = { onRequestPasswordReset(rCode, rIdent) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Send Reset Token") }
                    OutlinedTextField(value = rToken, onValueChange = { rToken = it }, label = { Text("Reset Token (from Email/Log)") }, singleLine = true)
                    OutlinedTextField(value = rNewPwd, onValueChange = { rNewPwd = it }, label = { Text("New Password (min 6 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onConfirmPasswordReset(rCode, rToken, rNewPwd)
                    showResetDialog = false
                }) { Text("Update Password") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } }
        )
    }
}
