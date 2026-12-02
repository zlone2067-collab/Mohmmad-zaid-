package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.UserRole
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.NotificationsSheetDialog
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.FeesScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RoleDashboardScreen
import com.example.ui.screens.SchoolsRegistryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SportsScreen
import com.example.ui.screens.TimetableHomeworkScreen
import com.example.ui.state.AppDestination
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.EduSphereTheme
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold700
import com.example.ui.theme.LocalAppLabels
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.labelsForLanguage
import com.example.ui.viewmodel.EduSphereViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduSphereApp(viewModel: EduSphereViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val selectedLanguage = remember(uiState.preferredLanguageCode) {
        AppLanguage.entries.find { it.code == uiState.preferredLanguageCode } ?: AppLanguage.ENGLISH
    }
    val labels = remember(selectedLanguage) { labelsForLanguage(selectedLanguage) }

    CompositionLocalProvider(LocalAppLabels provides labels) {
        EduSphereTheme(darkTheme = uiState.darkModeEnabled) {
            if (!uiState.isReady) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Navy900),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = PureWhite, modifier = Modifier.size(56.dp))
                        Spacer(modifier = Modifier.size(16.dp))
                        CircularProgressIndicator(color = Violet600)
                    }
                }
                return@EduSphereTheme
            }

            val user = uiState.currentUser
            if (user == null) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding()) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        AuthScreen(
                            schools = uiState.allSchools,
                            isBusy = isBusy,
                            onLogin = viewModel::login,
                            onQuickDemoLogin = viewModel::quickDemoLogin,
                            onActivateAccount = viewModel::activateAccount,
                            onRequestPasswordReset = viewModel::requestPasswordReset,
                            onConfirmPasswordReset = viewModel::confirmPasswordReset,
                            onRegisterSchool = { sName, city, addr, board, phone, sEmail, principal, aName, aEmail, plan, pwd ->
                                viewModel.registerSchool(sName, city, addr, board, phone, sEmail, principal, aName, aEmail, plan, pwd, autoSignIn = pwd != null)
                            }
                        )
                    }
                }
            } else {
                var currentDest by rememberSaveable(user.id) { mutableStateOf(AppDestination.DASHBOARD) }
                var showGlobalSearch by remember { mutableStateOf(false) }
                var showNotifications by remember { mutableStateOf(false) }
                val primaryTabs = remember(user.role) { AppDestination.primaryTabsForRole(user.role) }
                val unreadNotifs = remember(uiState.notifications) { uiState.notifications.count { !it.isRead } }

                BackHandler(enabled = currentDest != AppDestination.DASHBOARD) {
                    currentDest = AppDestination.DASHBOARD
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                navigationIcon = {
                                    if (currentDest != AppDestination.DASHBOARD) {
                                        IconButton(onClick = { currentDest = AppDestination.DASHBOARD }) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Dashboard")
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.School,
                                            contentDescription = labels.appName,
                                            tint = Violet600,
                                            modifier = Modifier.padding(start = 14.dp, end = 6.dp).size(26.dp)
                                        )
                                    }
                                },
                                title = {
                                    Column {
                                        Text(
                                            text = if (currentDest == AppDestination.DASHBOARD) labels.appName else currentDest.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${uiState.activeSchool?.name ?: "Platform"} • ${uiState.activeSchool?.schoolCode ?: "PLATFORM"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Violet600,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                actions = {
                                    Surface(shape = RoundedCornerShape(50), color = Gold100, modifier = Modifier.padding(end = 2.dp)) {
                                        Text(
                                            text = user.role.badgeCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Gold700,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(onClick = { showGlobalSearch = true }, modifier = Modifier.testTag("topbar_search_btn")) {
                                        Icon(Icons.Rounded.Search, contentDescription = "Global Search")
                                    }
                                    IconButton(onClick = { showNotifications = true }, modifier = Modifier.testTag("topbar_notices_btn")) {
                                        BadgedBox(badge = {
                                            if (unreadNotifs > 0) Badge { Text("$unreadNotifs") }
                                        }) {
                                            Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                                        }
                                    }
                                    IconButton(onClick = { currentDest = AppDestination.SETTINGS }, modifier = Modifier.testTag("topbar_settings_btn")) {
                                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            if (!useNavigationRail) {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                                    primaryTabs.forEach { dest ->
                                        val selected = currentDest == dest
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentDest = dest },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = Violet600,
                                                selectedTextColor = Violet600,
                                                indicatorColor = Violet100
                                            ),
                                            modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            if (useNavigationRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight()) {
                                    AppDestination.allModulesForRole(user.role).forEach { dest ->
                                        val selected = currentDest == dest
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentDest = dest },
                                            icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label) },
                                            label = { Text(dest.label) }
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(modifier = Modifier.widthIn(max = 960.dp).fillMaxSize()) {
                                    val schoolId = uiState.activeSchool?.id ?: user.schoolId
                                    val schoolCode = uiState.activeSchool?.schoolCode ?: user.schoolCode

                                    when (currentDest) {
                                        AppDestination.DASHBOARD -> RoleDashboardScreen(
                                            data = uiState,
                                            onNavigate = { currentDest = it },
                                            onSwitchSchool = viewModel::switchActiveSchool,
                                            onPayInvoice = { inv, amt, method -> viewModel.payInvoice(inv, amt, method, user.fullName) },
                                            onShareReceiptPdf = { inv -> viewModel.shareReceiptPdf(inv, uiState.activeSchool) },
                                            onToggleHomework = { id, done -> viewModel.toggleHomeworkCompleted(id, schoolId, done) },
                                            onAddClass = { cls, sec, teacher, cap -> viewModel.addClass(schoolId, cls, sec, teacher, cap) },
                                            onAddSubject = { code, name, cls, teacher -> viewModel.addSubject(schoolId, code, name, cls, teacher) },
                                            onAddSession = { name, start, end, cur -> viewModel.addAcademicSession(schoolId, name, start, end, cur) },
                                            onAddEvent = { title, date, cat, desc -> viewModel.addSchoolEvent(schoolId, title, date, cat, desc) },
                                            onEditSchool = viewModel::editSchool
                                        )

                                        AppDestination.SCHOOLS -> SchoolsRegistryScreen(
                                            schools = uiState.allSchools,
                                            emailLogs = uiState.emailLogs,
                                            activeSchoolId = uiState.activeSchool?.id,
                                            isSuperAdmin = user.role == UserRole.SUPER_ADMIN,
                                            onSwitchSchool = viewModel::switchActiveSchool,
                                            onUpdateStatus = viewModel::updateSchoolStatus,
                                            onUpdateSubscription = viewModel::updateSubscription,
                                            onEditSchool = viewModel::editSchool,
                                            onResendInvitation = viewModel::resendSchoolInvitation,
                                            onRegisterSchool = { sName, city, addr, board, phone, sEmail, principal, aName, aEmail, plan, pwd ->
                                                viewModel.registerSchool(sName, city, addr, board, phone, sEmail, principal, aName, aEmail, plan, pwd, autoSignIn = false)
                                            }
                                        )

                                        AppDestination.DIRECTORY -> DirectoryScreen(
                                            currentUser = user,
                                            schoolCode = schoolCode,
                                            students = uiState.students,
                                            staff = uiState.staff,
                                            schoolUsers = uiState.schoolUsers,
                                            onAddStudent = { name, cls, sec, roll, guard, phone, sEmail, pEmail, prevSch, prevPct ->
                                                viewModel.addStudent(schoolId, schoolCode, name, cls, sec, roll, guard, phone, sEmail, pEmail, prevSch, prevPct)
                                            },
                                            onUpdateStudentPhoto = { st, uri -> viewModel.updateStudentPhoto(st.id, schoolId, uri) },
                                            onPromoteStudent = { st, nextCls, nextSes -> viewModel.promoteStudent(st.id, schoolId, nextCls, nextSes) },
                                            onShareIdCardPdf = { st -> viewModel.shareStudentIdCardPdf(st, uiState.activeSchool) },
                                            onIssueTcPdf = { st -> viewModel.issueTcAndSharePdf(st, uiState.activeSchool) },
                                            onDeleteStudent = { stId -> viewModel.deleteStudent(stId, schoolId) },
                                            onAddStaff = { name, role, dept, subj, email, phone, sal, cls ->
                                                viewModel.addStaff(schoolId, schoolCode, name, role, dept, subj, email, phone, sal, cls)
                                            },
                                            onDeleteStaff = { stfId -> viewModel.deleteStaff(stfId, schoolId) }
                                        )

                                        AppDestination.ATTENDANCE -> AttendanceScreen(
                                            currentUser = user,
                                            students = uiState.students,
                                            staff = uiState.staff,
                                            attendance = uiState.attendance,
                                            staffAttendance = uiState.staffAttendance,
                                            submissions = uiState.attendanceSubmissions,
                                            audits = uiState.attendanceAudits,
                                            onMarkDraft = { student, date, status -> viewModel.markAttendanceDraft(schoolId, student, date, status, user.fullName) },
                                            onSubmitAndFinalize = { cls, date -> viewModel.submitAndFinalizeAttendance(schoolId, cls, date, user.fullName) },
                                            onCorrectWithAudit = { stu, date, oldSt, newSt, reason ->
                                                viewModel.correctAttendanceWithAudit(schoolId, stu, date, oldSt, newSt, user.fullName, reason)
                                            },
                                            onMarkStaffAttendance = { stf, date, status, checkIn ->
                                                viewModel.markStaffAttendance(schoolId, stf, date, status, checkIn, user.fullName)
                                            }
                                        )

                                        AppDestination.FEES -> FeesScreen(
                                            currentUser = user,
                                            school = uiState.activeSchool,
                                            students = uiState.students,
                                            feeStructures = uiState.feeStructures,
                                            invoices = uiState.invoices,
                                            onCreateInvoice = { st, title, cat, amt, due, cycle ->
                                                viewModel.createFeeInvoice(schoolId, st, title, cat, amt, due, cycle)
                                            },
                                            onAddFeeStructure = { cls, title, cat, amt, cycle ->
                                                viewModel.addFeeStructure(schoolId, cls, title, cat, amt, cycle)
                                            },
                                            onGenerateClassInvoices = { fs, due -> viewModel.generateClassInvoices(schoolId, fs, due) },
                                            onPayInvoice = { inv, amt, method, onPaid -> viewModel.payInvoice(inv, amt, method, user.fullName, onPaid) },
                                            onShareReceiptPdf = { inv -> viewModel.shareReceiptPdf(inv, uiState.activeSchool) },
                                            onSendFeeReminders = { viewModel.sendFeeReminders(schoolId) }
                                        )

                                        AppDestination.EXAMS -> ExamsScreen(
                                            currentUser = user,
                                            students = uiState.students,
                                            results = uiState.examResults,
                                            onPublishResult = { exam, student, subj, marks, max, rem ->
                                                viewModel.publishExamResult(schoolId, exam, student, subj, marks, max, rem, user.fullName)
                                            },
                                            onShareMarksheetPdf = { st, stRes ->
                                                viewModel.shareMarksheetPdf(st, stRes, uiState.activeSchool)
                                            }
                                        )

                                        AppDestination.SPORTS -> SportsScreen(
                                            currentUser = user,
                                            allSchools = uiState.allSchools,
                                            students = uiState.students,
                                            athletes = uiState.athletes,
                                            competitions = uiState.competitions,
                                            matches = uiState.sportMatches,
                                            medals = uiState.medals,
                                            allPlatformMedals = uiState.allPlatformMedals,
                                            onRegisterAthlete = { st, name, sport, age, weight, gender, ageCat, weightCat, team, coach ->
                                                viewModel.registerAthlete(schoolId, st, name, sport, age, weight, gender, ageCat, weightCat, team, coach)
                                            },
                                            onCreateCompetition = { title, sport, ageCat, weightCat, venue, date, ref ->
                                                viewModel.createCompetitionWithBrackets(schoolId, title, sport, ageCat, weightCat, venue, date, ref)
                                            },
                                            onUpdateMatchScore = viewModel::updateMatchScore,
                                            onAwardMedal = { comp, ath, medal -> viewModel.awardMedal(schoolId, comp, ath, medal) },
                                            onShareCertificatePdf = { ath, medal -> viewModel.shareSportsCertificatePdf(ath, medal, uiState.activeSchool) }
                                        )

                                        AppDestination.TIMETABLE -> TimetableHomeworkScreen(
                                            currentUser = user,
                                            timetable = uiState.timetable,
                                            homework = uiState.homework,
                                            onAddTimetableSlot = { cls, day, period, start, end, subj, teacher, room ->
                                                viewModel.addTimetableSlot(schoolId, cls, day, period, start, end, subj, teacher, room)
                                            },
                                            onDeleteTimetableSlot = { slotId -> viewModel.deleteTimetableSlot(slotId, schoolId) },
                                            onAssignHomework = { cls, subj, title, desc, due ->
                                                viewModel.assignHomework(schoolId, cls, subj, title, desc, due, user.fullName)
                                            },
                                            onSubmitHomeworkOnline = { hwId, text -> viewModel.submitHomeworkOnline(hwId, schoolId, text) },
                                            onToggleHomework = { hwId, done -> viewModel.toggleHomeworkCompleted(hwId, schoolId, done) }
                                        )

                                        AppDestination.NOTICES -> NoticesScreen(
                                            currentUser = user,
                                            notices = uiState.notices,
                                            emailLogs = uiState.emailLogs,
                                            smsLogs = uiState.smsLogs,
                                            onPostNotice = { title, body, aud, prio ->
                                                viewModel.postNotice(schoolId, title, body, aud, prio, user.fullName, user.role.displayName)
                                            },
                                            onDeleteNotice = viewModel::deleteNotice
                                        )

                                        AppDestination.REPORTS -> ReportsScreen(
                                            data = uiState,
                                            onExportCsvReport = { viewModel.exportSchoolCsvReport(uiState) }
                                        )

                                        AppDestination.SETTINGS -> SettingsScreen(
                                            data = uiState,
                                            isBusy = isBusy,
                                            onToggleDarkMode = viewModel::setDarkMode,
                                            onSetLanguage = viewModel::setLanguage,
                                            onSaveEmailConfig = viewModel::saveEmailConfig,
                                            onSaveSmsConfig = viewModel::saveSmsConfig,
                                            onSaveCloudConfig = viewModel::saveCloudConfig,
                                            onToggleFeatureFlag = { id, enabled -> viewModel.toggleFeatureFlag(id, enabled, user.fullName) },
                                            onCreateBackupCheck = viewModel::createBackupAndCompatibilityCheck,
                                            onSyncBackend = viewModel::syncWithBackend,
                                            onLogout = viewModel::logout
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showGlobalSearch) {
                        GlobalSearchDialog(
                            data = uiState,
                            hint = labels.globalSearchHint,
                            onNavigate = { currentDest = it },
                            onDismiss = { showGlobalSearch = false }
                        )
                    }

                    if (showNotifications) {
                        NotificationsSheetDialog(
                            notifications = uiState.notifications,
                            onMarkRead = viewModel::markNotificationRead,
                            onDismiss = { showNotifications = false }
                        )
                    }
                }
            }
        }
    }
}
