package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.export.PdfExportHelper
import com.example.data.local.*
import com.example.data.repository.EduSphereRepository
import com.example.domain.model.*
import com.example.ui.state.EduSphereDashboardData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class EduSphereViewModel(
    private val repository: EduSphereRepository,
    private val pdfHelper: PdfExportHelper
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch { repository.initializeDatabase() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<EduSphereDashboardData> = combine(
        repository.sessionFlow,
        repository.integrationConfigFlow
    ) { session, integration -> session to integration }
        .flatMapLatest { (session, integration) ->
            val userId = session.activeUserId
            if (userId.isNullOrBlank()) {
                repository.observeAllSchools().map { schools ->
                    EduSphereDashboardData(
                        isReady = true,
                        currentUser = null,
                        allSchools = schools,
                        darkModeEnabled = session.darkModeEnabled,
                        preferredLanguageCode = session.preferredLanguageCode,
                        apiBaseUrl = session.apiBaseUrl,
                        lastSyncedAt = session.lastSyncedAt,
                        integrationConfig = integration
                    )
                }
            } else {
                repository.observeUser(userId).flatMapLatest { user ->
                    if (user == null) {
                        flowOf(EduSphereDashboardData(isReady = true, darkModeEnabled = session.darkModeEnabled, preferredLanguageCode = session.preferredLanguageCode))
                    } else {
                        val effectiveSchoolId = if (user.role == UserRole.SUPER_ADMIN) {
                            session.activeSchoolId?.takeIf { it.isNotBlank() && it != "PLATFORM" } ?: "sch_horizon_01"
                        } else {
                            user.schoolId
                        }

                        val coreFlow = combine(
                            repository.observeAllSchools(),
                            repository.observeSchool(effectiveSchoolId),
                            repository.observeUsersForSchool(effectiveSchoolId),
                            repository.observeStudents(effectiveSchoolId),
                            repository.observeStaff(effectiveSchoolId)
                        ) { a, b, c, d, e -> CorePack(a, b, c, d, e) }

                        val setupFlow = combine(
                            repository.observeClasses(effectiveSchoolId),
                            repository.observeSubjects(effectiveSchoolId),
                            repository.observeSessions(effectiveSchoolId),
                            repository.observeEvents(effectiveSchoolId)
                        ) { a, b, c, d -> SetupPack(a, b, c, d) }

                        val attendanceFlow = combine(
                            repository.observeAttendance(effectiveSchoolId),
                            repository.observeStaffAttendance(effectiveSchoolId),
                            repository.observeAttendanceAudits(effectiveSchoolId),
                            repository.observeAttendanceSubmissions(effectiveSchoolId)
                        ) { a, b, c, d -> AttendancePack(a, b, c, d) }

                        val financeExamsFlow = combine(
                            repository.observeFeeStructures(effectiveSchoolId),
                            repository.observeInvoices(effectiveSchoolId),
                            repository.observeExamResults(effectiveSchoolId),
                            repository.observeTimetable(effectiveSchoolId),
                            repository.observeHomework(effectiveSchoolId)
                        ) { a, b, c, d, e -> FinanceExamsPack(a, b, c, d, e) }

                        val commsFlow = combine(
                            repository.observeNotices(effectiveSchoolId),
                            repository.observeEmailLogs(if (user.role == UserRole.SUPER_ADMIN) "PLATFORM" else effectiveSchoolId),
                            repository.observeSmsLogs(if (user.role == UserRole.SUPER_ADMIN) "PLATFORM" else effectiveSchoolId),
                            repository.observeNotifications(effectiveSchoolId, user.id),
                            repository.observeAuditLogs(if (user.role == UserRole.SUPER_ADMIN) "PLATFORM" else effectiveSchoolId)
                        ) { a, b, c, d, e -> CommsPack(a, b, c, d, e) }

                        val sportsOpsFlow = combine(
                            repository.observeAthletes(effectiveSchoolId),
                            repository.observeCompetitions(effectiveSchoolId),
                            repository.observeMatches(effectiveSchoolId),
                            repository.observeMedals(effectiveSchoolId),
                            repository.observeAllMedals()
                        ) { a, b, c, d, e -> SportsPack(a, b, c, d, e) }

                        val platformFlow = combine(
                            repository.observeAllStudents(),
                            repository.observeAllStaff(),
                            repository.observeAllInvoices(),
                            repository.observeFeatureFlags(effectiveSchoolId),
                            repository.observeUpdateHistory()
                        ) { a, b, c, d, e -> PlatformPack(a, b, c, d, e) }

                        val part1 = combine(coreFlow, setupFlow, attendanceFlow, financeExamsFlow) { c, s, a, f ->
                            listOf(c, s, a, f)
                        }
                        val part2 = combine(commsFlow, sportsOpsFlow, platformFlow) { cm, sp, pl ->
                            Triple(cm, sp, pl)
                        }

                        combine(part1, part2) { p1, p2 ->
                            val core = p1[0] as CorePack
                            val setup = p1[1] as SetupPack
                            val att = p1[2] as AttendancePack
                            val fin = p1[3] as FinanceExamsPack
                            val comm = p2.first
                            val sports = p2.second
                            val plat = p2.third
                            val collected = plat.allInvoices.sumOf { it.paidAmount }
                            val billed = plat.allInvoices.sumOf { it.totalAmount }

                            EduSphereDashboardData(
                                isReady = true,
                                currentUser = user,
                                activeSchool = core.activeSchool,
                                allSchools = core.allSchools,
                                schoolUsers = core.schoolUsers,
                                students = core.students,
                                staff = core.staff,
                                classes = setup.classes,
                                subjects = setup.subjects,
                                sessions = setup.sessions,
                                events = setup.events,
                                attendance = att.attendance,
                                staffAttendance = att.staffAttendance,
                                attendanceAudits = att.audits,
                                attendanceSubmissions = att.submissions,
                                feeStructures = fin.structures,
                                invoices = fin.invoices,
                                examResults = fin.exams,
                                timetable = fin.timetable,
                                homework = fin.homework,
                                notices = comm.notices,
                                emailLogs = comm.emailLogs,
                                smsLogs = comm.smsLogs,
                                notifications = comm.notifications,
                                auditLogs = comm.auditLogs,
                                athletes = sports.athletes,
                                competitions = sports.competitions,
                                sportMatches = sports.matches,
                                medals = sports.medals,
                                allPlatformMedals = sports.allMedals,
                                featureFlags = plat.flags,
                                updateHistory = plat.updates,
                                platformStudentsCount = plat.allStudents.size,
                                platformStaffCount = plat.allStaff.size,
                                platformCollectedRevenue = collected,
                                platformPendingRevenue = (billed - collected).coerceAtLeast(0.0),
                                darkModeEnabled = session.darkModeEnabled,
                                preferredLanguageCode = session.preferredLanguageCode,
                                apiBaseUrl = session.apiBaseUrl,
                                lastSyncedAt = session.lastSyncedAt,
                                sessionToken = session.sessionToken.orEmpty(),
                                integrationConfig = integration
                            )
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), EduSphereDashboardData(isReady = false))

    private fun emitMsg(msg: String) { _messages.tryEmit(msg) }

    fun login(schoolCode: String, identifier: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.login(schoolCode, identifier, password)
                .onSuccess { emitMsg("Welcome ${it.fullName} (${it.role.displayName})") }
                .onFailure { emitMsg(it.message ?: "Login failed") }
            _isBusy.value = false
        }
    }

    fun quickDemoLogin(email: String, schoolCode: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.quickDemoLogin(email, schoolCode)
                .onSuccess { emitMsg("Signed in as ${it.role.displayName}: ${it.fullName}") }
                .onFailure { emitMsg(it.message ?: "Quick login failed") }
            _isBusy.value = false
        }
    }

    fun activateAccount(schoolCode: String, token: String, newPassword: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.activateAccount(schoolCode, token, newPassword)
                .onSuccess { emitMsg("Account activated! Signed in as ${it.fullName}") }
                .onFailure { emitMsg(it.message ?: "Activation failed") }
            _isBusy.value = false
        }
    }

    fun requestPasswordReset(schoolCode: String, identifier: String) {
        viewModelScope.launch {
            repository.requestPasswordReset(schoolCode, identifier)
                .onSuccess { emitMsg(it) }
                .onFailure { emitMsg(it.message ?: "Reset request failed") }
        }
    }

    fun confirmPasswordReset(schoolCode: String, token: String, newPassword: String) {
        viewModelScope.launch {
            repository.confirmPasswordReset(schoolCode, token, newPassword)
                .onSuccess { emitMsg("Password reset successful. Please sign in.") }
                .onFailure { emitMsg(it.message ?: "Reset failed") }
        }
    }

    fun registerSchool(
        schoolName: String,
        city: String,
        address: String,
        board: String,
        phone: String,
        schoolEmail: String,
        principalName: String,
        adminName: String,
        adminEmail: String,
        plan: SubscriptionPlan = SubscriptionPlan.PRO,
        selfSelectedPassword: String? = null,
        autoSignIn: Boolean = false
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerSchool(schoolName, city, address, board, phone, schoolEmail, principalName, adminName, adminEmail, plan, selfSelectedPassword, autoSignIn)
                .onSuccess { outcome ->
                    emitMsg("School ${outcome.school.schoolCode} created! Activation token: ${outcome.adminUser.activationToken.ifBlank { "Active" }} (${outcome.emailStatus})")
                }
                .onFailure { emitMsg(it.message ?: "Registration failed") }
            _isBusy.value = false
        }
    }

    fun editSchool(school: SchoolEntity) = viewModelScope.launch {
        repository.editSchool(school).onSuccess { emitMsg("School profile saved") }
    }

    fun updateSchoolStatus(schoolId: String, status: SchoolStatus) = viewModelScope.launch {
        repository.updateSchoolStatus(schoolId, status).onSuccess { emitMsg("Status set to ${status.label}") }
    }

    fun updateSubscription(schoolId: String, plan: SubscriptionPlan, expiry: String) = viewModelScope.launch {
        repository.updateSchoolSubscription(schoolId, plan, expiry).onSuccess { emitMsg("Subscription updated to ${plan.label}") }
    }

    fun resendSchoolInvitation(schoolId: String, isReminder: Boolean = false) = viewModelScope.launch {
        repository.resendSchoolInvitation(schoolId, isReminder)
            .onSuccess { emitMsg(it) }
            .onFailure { emitMsg(it.message ?: "Failed") }
    }

    fun switchActiveSchool(schoolId: String) = viewModelScope.launch {
        repository.switchActiveSchool(schoolId)
        emitMsg("Switched active school workspace")
    }

    fun addClass(schoolId: String, cls: String, sec: String, teacher: String, cap: Int) = viewModelScope.launch {
        repository.addClass(schoolId, cls, sec, teacher, cap).onSuccess { emitMsg("Class $cls added") }
    }

    fun addSubject(schoolId: String, code: String, name: String, cls: String, teacher: String) = viewModelScope.launch {
        repository.addSubject(schoolId, code, name, cls, teacher).onSuccess { emitMsg("Subject $name added") }
    }

    fun addAcademicSession(schoolId: String, name: String, start: String, end: String, makeCurrent: Boolean) = viewModelScope.launch {
        repository.addAcademicSession(schoolId, name, start, end, makeCurrent).onSuccess { emitMsg("Academic session $name saved") }
    }

    fun addSchoolEvent(schoolId: String, title: String, dateIso: String, cat: String, desc: String) = viewModelScope.launch {
        repository.addSchoolEvent(schoolId, title, dateIso, cat, desc).onSuccess { emitMsg("Event added to school calendar") }
    }

    fun addStudent(schoolId: String, schoolCode: String, name: String, cls: String, sec: String, roll: Int, guard: String, phone: String, sEmail: String, pEmail: String, prevSchool: String, prevPct: Double) = viewModelScope.launch {
        repository.addStudentWithPortalAccounts(schoolId, schoolCode, name, cls, sec, roll, guard, phone, sEmail, pEmail, prevSchool, prevPct)
            .onSuccess { emitMsg("Enrolled ${it.fullName} (${it.admissionNo})") }
            .onFailure { emitMsg(it.message ?: "Failed to enroll") }
    }

    fun updateStudentPhoto(studentId: String, schoolId: String, uri: String) = viewModelScope.launch {
        repository.updateStudentPhoto(studentId, schoolId, uri).onSuccess { emitMsg("Student photo updated") }
    }

    fun promoteStudent(studentId: String, schoolId: String, nextClass: String, nextSession: String) = viewModelScope.launch {
        repository.promoteStudent(studentId, schoolId, nextClass, nextSession).onSuccess { emitMsg("Promoted to Class $nextClass") }
    }

    fun issueTcAndSharePdf(student: StudentEntity, school: SchoolEntity?) = viewModelScope.launch {
        repository.issueTransferCertificate(student.id, student.schoolId).onSuccess { tc ->
            val updated = student.copy(tcIssued = true, tcNumber = tc, tcIssuedAt = System.currentTimeMillis())
            val pdf = pdfHelper.generateTransferCertificatePdf(updated, school)
            pdfHelper.shareFile(pdf, "application/pdf")
            emitMsg("Transfer Certificate $tc generated")
        }
    }

    fun shareStudentIdCardPdf(student: StudentEntity, school: SchoolEntity?) = viewModelScope.launch {
        val pdf = pdfHelper.generateStudentIdCardPdf(student, school)
        pdfHelper.shareFile(pdf, "application/pdf")
        emitMsg("Student ID Card PDF generated")
    }

    fun deleteStudent(studentId: String, schoolId: String) = viewModelScope.launch {
        repository.deleteStudent(studentId, schoolId).onSuccess { emitMsg("Student removed") }
    }

    fun addStaff(schoolId: String, schoolCode: String, name: String, role: UserRole, dept: String, subj: String, email: String, phone: String, salary: Double, cls: String) = viewModelScope.launch {
        repository.addStaffWithAccount(schoolId, schoolCode, name, role, dept, subj, email, phone, salary, cls)
            .onSuccess { emitMsg("Staff ${it.fullName} (${it.employeeCode}) added") }
            .onFailure { emitMsg(it.message ?: "Failed to add staff") }
    }

    fun deleteStaff(staffId: String, schoolId: String) = viewModelScope.launch {
        repository.deleteStaff(staffId, schoolId).onSuccess { emitMsg("Staff removed") }
    }

    // Attendance Automation
    fun markAttendanceDraft(schoolId: String, student: StudentEntity, dateIso: String, status: AttendanceStatus, markedBy: String) = viewModelScope.launch {
        repository.markStudentAttendanceDraft(schoolId, student, dateIso, status, markedBy)
            .onSuccess { emitMsg("${student.fullName}: ${status.label} (Draft)") }
            .onFailure { emitMsg(it.message ?: "Failed") }
    }

    fun submitAndFinalizeAttendance(schoolId: String, className: String, dateIso: String, submittedBy: String) = viewModelScope.launch {
        _isBusy.value = true
        repository.submitAndFinalizeAttendance(schoolId, className, dateIso, submittedBy)
            .onSuccess { sub ->
                emitMsg("Finalized $className: ${sub.presentCount} Present, ${sub.absentCount} Absent. Parent alerts dispatched.")
            }
            .onFailure { emitMsg(it.message ?: "Submission failed") }
        _isBusy.value = false
    }

    fun correctAttendanceWithAudit(schoolId: String, student: StudentEntity, dateIso: String, oldStatus: AttendanceStatus?, newStatus: AttendanceStatus, changedBy: String, reason: String) = viewModelScope.launch {
        repository.correctAttendanceWithAudit(schoolId, student, dateIso, oldStatus, newStatus, changedBy, reason)
            .onSuccess { emitMsg("Correction logged in audit trail") }
            .onFailure { emitMsg(it.message ?: "Correction failed") }
    }

    fun markStaffAttendance(schoolId: String, staff: StaffEntity, dateIso: String, status: AttendanceStatus, checkIn: String, markedBy: String) = viewModelScope.launch {
        repository.markStaffAttendance(schoolId, staff, dateIso, status, checkIn, markedBy)
            .onSuccess { emitMsg("${staff.fullName} marked ${status.label}") }
    }

    // Fees & PDF Receipts
    fun addFeeStructure(schoolId: String, cls: String, title: String, cat: String, amt: Double, cycle: BillingCycle) = viewModelScope.launch {
        repository.addFeeStructure(schoolId, cls, title, cat, amt, cycle).onSuccess { emitMsg("Fee structure added for $cls") }
    }

    fun generateClassInvoices(schoolId: String, structure: FeeStructureEntity, dueDateIso: String) = viewModelScope.launch {
        repository.generateInvoicesFromStructure(schoolId, structure, dueDateIso)
            .onSuccess { count -> emitMsg("Generated $count fee invoices for Class ${structure.className}") }
            .onFailure { emitMsg(it.message ?: "Failed") }
    }

    fun createFeeInvoice(schoolId: String, student: StudentEntity, title: String, cat: String, amt: Double, due: String, cycle: BillingCycle) = viewModelScope.launch {
        repository.createFeeInvoice(schoolId, student, title, cat, amt, due, cycle).onSuccess { emitMsg("Invoice issued") }
    }

    fun payInvoice(invoice: FeeInvoiceEntity, amt: Double, method: PaymentMethod, collector: String, onPaid: (FeeInvoiceEntity) -> Unit = {}) = viewModelScope.launch {
        repository.payInvoice(invoice, amt, method, collector)
            .onSuccess {
                emitMsg("Receipt ${it.receiptNumber} generated!")
                onPaid(it)
            }
            .onFailure { emitMsg(it.message ?: "Payment failed") }
    }

    fun shareReceiptPdf(invoice: FeeInvoiceEntity, school: SchoolEntity?) = viewModelScope.launch {
        val pdf = pdfHelper.generateFeeReceiptPdf(invoice, school)
        pdfHelper.shareFile(pdf, "application/pdf")
        emitMsg("PDF receipt ready: ${pdf.name}")
    }

    fun sendFeeReminders(schoolId: String) = viewModelScope.launch {
        _isBusy.value = true
        repository.sendFeeReminders(schoolId)
            .onSuccess { emitMsg(it) }
            .onFailure { emitMsg(it.message ?: "Failed") }
        _isBusy.value = false
    }

    // Exams, Homework & Timetable
    fun publishExamResult(schoolId: String, exam: String, student: StudentEntity, subj: String, marks: Int, max: Int, rem: String, by: String) = viewModelScope.launch {
        repository.publishExamResult(schoolId, exam, student, subj, marks, max, rem, by)
            .onSuccess { emitMsg("Published ${it.subject} (${it.grade})") }
            .onFailure { emitMsg(it.message ?: "Failed") }
    }

    fun shareMarksheetPdf(student: StudentEntity, results: List<ExamResultEntity>, school: SchoolEntity?) = viewModelScope.launch {
        val pdf = pdfHelper.generateMarksheetPdf(student, results, school)
        pdfHelper.shareFile(pdf, "application/pdf")
        emitMsg("Marksheet PDF ready")
    }

    fun addTimetableSlot(schoolId: String, cls: String, day: String, p: Int, start: String, end: String, subj: String, teacher: String, room: String) = viewModelScope.launch {
        repository.addTimetableSlot(schoolId, cls, day, p, start, end, subj, teacher, room).onSuccess { emitMsg("Period added") }
    }

    fun deleteTimetableSlot(slotId: String, schoolId: String) = viewModelScope.launch {
        repository.deleteTimetableSlot(slotId, schoolId)
    }

    fun assignHomework(schoolId: String, cls: String, subj: String, title: String, desc: String, due: String, by: String) = viewModelScope.launch {
        repository.assignHomework(schoolId, cls, subj, title, desc, due, by).onSuccess { emitMsg("Homework assigned") }
    }

    fun submitHomeworkOnline(hwId: String, schoolId: String, text: String) = viewModelScope.launch {
        repository.submitHomeworkOnline(hwId, schoolId, text).onSuccess { emitMsg("Assignment submitted online") }
    }

    fun toggleHomeworkCompleted(hwId: String, schoolId: String, completed: Boolean) = viewModelScope.launch {
        repository.toggleHomeworkCompleted(hwId, schoolId, completed)
    }

    // Sports
    fun registerAthlete(schoolId: String, student: StudentEntity?, name: String, sport: SportType, age: Int, weight: Double, gender: String, ageCat: String, weightCat: String, team: String, coach: String) = viewModelScope.launch {
        repository.registerAthlete(schoolId, student, name, sport, age, weight, gender, ageCat, weightCat, team, coach)
            .onSuccess { emitMsg("Registered ${it.athleteName} for ${it.sport.label}") }
            .onFailure { emitMsg(it.message ?: "Failed") }
    }

    fun createCompetitionWithBrackets(schoolId: String, title: String, sport: SportType, ageCat: String, weightCat: String, venue: String, date: String, referee: String) = viewModelScope.launch {
        repository.createCompetitionWithBrackets(schoolId, title, sport, ageCat, weightCat, venue, date, referee)
            .onSuccess { emitMsg("Created ${it.title} (${it.bracketSummary})") }
            .onFailure { emitMsg(it.message ?: "Failed") }
    }

    fun updateMatchScore(match: SportMatchEntity, scoreA: Int, scoreB: Int, finalize: Boolean) = viewModelScope.launch {
        repository.updateMatchScore(match, scoreA, scoreB, finalize)
            .onSuccess { if (finalize) emitMsg("Winner recorded: ${if (scoreA >= scoreB) match.participantA else match.participantB}") }
    }

    fun awardMedal(schoolId: String, comp: SportCompetitionEntity?, athlete: SportAthleteEntity, medal: MedalType) = viewModelScope.launch {
        repository.awardMedal(schoolId, comp, athlete, medal).onSuccess { emitMsg("Awarded ${medal.label} medal to ${athlete.athleteName}") }
    }

    fun shareSportsCertificatePdf(athlete: SportAthleteEntity, medal: SportMedalEntity?, school: SchoolEntity?) = viewModelScope.launch {
        val pdf = pdfHelper.generateSportsCertificatePdf(athlete, medal, school)
        pdfHelper.shareFile(pdf, "application/pdf")
        emitMsg("Sports certificate PDF ready")
    }

    // Notices, Exports, Integrations, Backup & Updates
    fun postNotice(schoolId: String, title: String, body: String, aud: NoticeAudience, prio: NoticePriority, name: String, role: String) = viewModelScope.launch {
        repository.postNotice(schoolId, title, body, aud, prio, name, role).onSuccess { emitMsg("Announcement published") }
    }

    fun deleteNotice(id: String) = viewModelScope.launch { repository.deleteNotice(id) }
    fun markNotificationRead(id: String) = viewModelScope.launch { repository.markNotificationRead(id) }

    fun exportSchoolCsvReport(data: EduSphereDashboardData) = viewModelScope.launch {
        val csv = pdfHelper.exportSchoolReportCsv(data.activeSchool, data.students, data.invoices, data.examResults)
        pdfHelper.shareFile(csv, "text/csv")
        emitMsg("Excel CSV exported: ${csv.name}")
    }

    fun saveEmailConfig(provider: String, endpoint: String, sender: String, name: String, key: String) = viewModelScope.launch {
        repository.saveEmailProviderConfig(provider, endpoint, sender, name, key)
        emitMsg("Email provider encrypted & saved in Android Keystore")
    }

    fun saveSmsConfig(provider: String, endpoint: String, senderId: String, key: String) = viewModelScope.launch {
        repository.saveSmsProviderConfig(provider, endpoint, senderId, key)
        emitMsg("SMS provider encrypted & saved in Android Keystore")
    }

    fun saveCloudConfig(endpoint: String, key: String) = viewModelScope.launch {
        repository.saveCloudProviderConfig(endpoint, key)
        emitMsg("Cloud REST API endpoint saved")
    }

    fun toggleFeatureFlag(flagId: String, enabled: Boolean, by: String) = viewModelScope.launch {
        repository.toggleFeatureFlag(flagId, enabled, by)
    }

    fun createBackupAndCompatibilityCheck() = viewModelScope.launch {
        repository.createBackupAndRecordUpdateCheck("pre_update")
            .onSuccess {
                pdfHelper.shareFile(it.file, "application/json")
                emitMsg("Backup created (${it.schoolCount} schools, SHA256=${it.checksumSha256.take(8)})")
            }
            .onFailure { emitMsg(it.message ?: "Backup failed") }
    }

    fun syncWithBackend() {
        val cur = uiState.value
        val school = cur.activeSchool ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.syncSchoolWithBackend(
                cur.apiBaseUrl, school.id, school.schoolCode, cur.sessionToken,
                cur.students.size, cur.staff.size, cur.invoices.size, cur.attendance.size, cur.athletes.size
            ).onSuccess { emitMsg(it) }.onFailure { emitMsg(it.message ?: "Sync error") }
            _isBusy.value = false
        }
    }

    fun setDarkMode(enabled: Boolean) = viewModelScope.launch { repository.setDarkMode(enabled) }
    fun setLanguage(code: String) = viewModelScope.launch { repository.setLanguage(code) }
    fun logout() = viewModelScope.launch { repository.logout(); emitMsg("Signed out") }

    companion object {
        fun factory(repository: EduSphereRepository, pdfHelper: PdfExportHelper): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    EduSphereViewModel(repository, pdfHelper) as T
            }
    }
}

private data class CorePack(val allSchools: List<SchoolEntity>, val activeSchool: SchoolEntity?, val schoolUsers: List<UserEntity>, val students: List<StudentEntity>, val staff: List<StaffEntity>)
private data class SetupPack(val classes: List<SchoolClassEntity>, val subjects: List<SubjectEntity>, val sessions: List<AcademicSessionEntity>, val events: List<SchoolEventEntity>)
private data class AttendancePack(val attendance: List<AttendanceEntity>, val staffAttendance: List<StaffAttendanceEntity>, val audits: List<AttendanceAuditEntity>, val submissions: List<AttendanceSubmissionEntity>)
private data class FinanceExamsPack(val structures: List<FeeStructureEntity>, val invoices: List<FeeInvoiceEntity>, val exams: List<ExamResultEntity>, val timetable: List<TimetableEntity>, val homework: List<HomeworkEntity>)
private data class CommsPack(val notices: List<NoticeEntity>, val emailLogs: List<EmailDeliveryLogEntity>, val smsLogs: List<SmsDeliveryLogEntity>, val notifications: List<InAppNotificationEntity>, val auditLogs: List<AuditLogEntity>)
private data class SportsPack(val athletes: List<SportAthleteEntity>, val competitions: List<SportCompetitionEntity>, val matches: List<SportMatchEntity>, val medals: List<SportMedalEntity>, val allMedals: List<SportMedalEntity>)
private data class PlatformPack(val allStudents: List<StudentEntity>, val allStaff: List<StaffEntity>, val allInvoices: List<FeeInvoiceEntity>, val flags: List<FeatureFlagEntity>, val updates: List<AppUpdateHistoryEntity>)
