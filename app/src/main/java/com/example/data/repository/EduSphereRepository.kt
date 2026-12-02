package com.example.data.repository

import com.example.data.export.BackupRestoreManager
import com.example.data.export.BackupSummary
import com.example.data.local.*
import com.example.data.remote.EduSphereApiService
import com.example.data.remote.ExternalIntegrationClients
import com.example.data.remote.SchoolSyncPayload
import com.example.data.security.IntegrationConfig
import com.example.data.security.PasswordHasher
import com.example.data.security.SecureCredentialVault
import com.example.data.security.SessionManager
import com.example.data.security.SessionPreferences
import com.example.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.UUID

class EduSphereRepository(
    private val db: EduSphereDatabase,
    private val sessionManager: SessionManager,
    private val credentialVault: SecureCredentialVault,
    private val integrationClients: ExternalIntegrationClients = ExternalIntegrationClients(),
    private val backupManager: BackupRestoreManager? = null
) {
    private val schoolDao = db.schoolDao()
    private val userDao = db.userDao()
    private val studentDao = db.studentDao()
    private val staffDao = db.staffDao()
    private val attendanceDao = db.attendanceDao()
    private val feeDao = db.feeDao()
    private val examDao = db.examDao()
    private val timetableDao = db.timetableDao()
    private val homeworkDao = db.homeworkDao()
    private val noticeDao = db.noticeDao()
    private val academicSetupDao = db.academicSetupDao()
    private val commDao = db.communicationAndAuditDao()
    private val sportsDao = db.sportsDao()
    private val platformOpsDao = db.platformOpsDao()

    val sessionFlow: Flow<SessionPreferences> = sessionManager.sessionFlow
    val integrationConfigFlow: Flow<IntegrationConfig> = credentialVault.configFlow

    suspend fun initializeDatabase() {
        EduSphereDatabase.ensureSeeded(db)
    }

    // Reactive Streams
    fun observeAllSchools() = schoolDao.observeAllSchools()
    fun observeSchool(schoolId: String) = schoolDao.observeSchoolById(schoolId)
    fun observeUser(userId: String) = userDao.observeUserById(userId)
    fun observeUsersForSchool(schoolId: String) = userDao.observeUsersForSchool(schoolId)
    fun observeAllUsers() = userDao.observeAllUsers()
    fun observeStudents(schoolId: String) = studentDao.observeStudentsForSchool(schoolId)
    fun observeAllStudents() = studentDao.observeAllStudents()
    fun observeStaff(schoolId: String) = staffDao.observeStaffForSchool(schoolId)
    fun observeAllStaff() = staffDao.observeAllStaff()
    fun observeClasses(schoolId: String) = academicSetupDao.observeClassesForSchool(schoolId)
    fun observeSubjects(schoolId: String) = academicSetupDao.observeSubjectsForSchool(schoolId)
    fun observeSessions(schoolId: String) = academicSetupDao.observeSessionsForSchool(schoolId)
    fun observeEvents(schoolId: String) = academicSetupDao.observeEventsForSchool(schoolId)
    fun observeAttendance(schoolId: String) = attendanceDao.observeAttendanceForSchool(schoolId)
    fun observeStaffAttendance(schoolId: String) = attendanceDao.observeStaffAttendanceForSchool(schoolId)
    fun observeAttendanceAudits(schoolId: String) = attendanceDao.observeAttendanceAuditForSchool(schoolId)
    fun observeAttendanceSubmissions(schoolId: String) = attendanceDao.observeSubmissionsForSchool(schoolId)
    fun observeFeeStructures(schoolId: String) = feeDao.observeFeeStructuresForSchool(schoolId)
    fun observeInvoices(schoolId: String) = feeDao.observeInvoicesForSchool(schoolId)
    fun observeAllInvoices() = feeDao.observeAllInvoices()
    fun observeExamResults(schoolId: String) = examDao.observeResultsForSchool(schoolId)
    fun observeTimetable(schoolId: String) = timetableDao.observeTimetableForSchool(schoolId)
    fun observeHomework(schoolId: String) = homeworkDao.observeHomeworkForSchool(schoolId)
    fun observeNotices(schoolId: String) = noticeDao.observeNoticesForSchool(schoolId)
    fun observeEmailLogs(schoolId: String) = commDao.observeEmailLogs(schoolId)
    fun observeSmsLogs(schoolId: String) = commDao.observeSmsLogs(schoolId)
    fun observeNotifications(schoolId: String, userId: String) = commDao.observeNotifications(schoolId, userId)
    fun observeAuditLogs(schoolId: String) = commDao.observeAuditLogs(schoolId)
    fun observeAthletes(schoolId: String) = sportsDao.observeAthletesForSchool(schoolId)
    fun observeCompetitions(schoolId: String) = sportsDao.observeCompetitionsForSchool(schoolId)
    fun observeMatches(schoolId: String) = sportsDao.observeMatchesForSchool(schoolId)
    fun observeMedals(schoolId: String) = sportsDao.observeMedalsForSchool(schoolId)
    fun observeAllMedals() = sportsDao.observeAllMedals()
    fun observeFeatureFlags(schoolId: String) = platformOpsDao.observeFeatureFlags(schoolId)
    fun observeUpdateHistory() = platformOpsDao.observeUpdateHistory()

    // ==================== AUTH, ACTIVATION & PASSWORD RECOVERY ====================

    suspend fun login(schoolCode: String, identifier: String, password: String): Result<UserEntity> {
        return try {
            EduSphereDatabase.ensureSeeded(db)
            val normalizedCode = schoolCode.trim().uppercase()
            val normalizedId = identifier.trim()
            require(normalizedCode.isNotBlank()) { "School ID is required (use PLATFORM for Super Admin)." }
            require(normalizedId.isNotBlank()) { "Email or Login ID is required." }
            require(password.isNotBlank()) { "Password is required." }

            val user = userDao.getUserByIdentifierAndCode(normalizedId, normalizedCode)
                ?: return Result.failure(IllegalArgumentException("No account found for $normalizedId in $normalizedCode."))

            if (!user.isActive) return Result.failure(IllegalStateException("This user account has been deactivated."))
            if (user.activationStatus == AccountActivationStatus.PENDING_ACTIVATION) {
                return Result.failure(IllegalStateException("Account pending activation. Open 'Activate Account' with your token to set your password."))
            }
            if (!PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
                recordAudit(user.schoolId, user.id, user.email, user.role.displayName, "LOGIN_FAILED", "Invalid password attempt")
                return Result.failure(IllegalArgumentException("Invalid password. Please check your credentials."))
            }
            if (user.role != UserRole.SUPER_ADMIN) {
                val school = schoolDao.getSchoolById(user.schoolId)
                    ?: return Result.failure(IllegalStateException("Associated school record not found."))
                if (school.status == SchoolStatus.SUSPENDED || school.status == SchoolStatus.DEACTIVATED) {
                    return Result.failure(IllegalStateException("${school.name} is ${school.status.label}. Contact Super Admin."))
                }
            }

            val token = "esp_${UUID.randomUUID().toString().replace("-", "")}"
            val activeSchoolId = if (user.role == UserRole.SUPER_ADMIN) {
                schoolDao.observeAllSchools().first().firstOrNull()?.id ?: "PLATFORM"
            } else {
                user.schoolId
            }
            sessionManager.saveSession(user.id, activeSchoolId, token)
            recordAudit(user.schoolId, user.id, user.email, user.role.displayName, "LOGIN_SUCCESS", "Signed in via ${user.loginId.ifBlank { user.email }}")
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun quickDemoLogin(email: String, schoolCode: String): Result<UserEntity> {
        val rawPwd = when (email.lowercase()) {
            "zaid.super@edusphere.pro" -> "Zaid#Super2026"
            "admin@horizon.edu" -> "Horizon@Adm1"
            "principal@horizon.edu" -> "Horizon@Pri2"
            "teacher@horizon.edu" -> "Horizon@Tch3"
            "accounts@horizon.edu" -> "Horizon@Acc4"
            "aarav@horizon.edu" -> "Aarav@Stu5"
            "parent.sharma@horizon.edu" -> "Sharma@Par6"
            "admin@crestwood.edu" -> "Crest@Adm7"
            else -> "Password@123"
        }
        return login(schoolCode, email, rawPwd)
    }

    suspend fun activateAccount(schoolCode: String, activationToken: String, newPassword: String): Result<UserEntity> {
        return try {
            require(newPassword.length >= 8) { "New password must be at least 8 characters." }
            val user = userDao.getUserByActivationToken(activationToken.trim(), schoolCode.trim().uppercase())
                ?: return Result.failure(IllegalArgumentException("Invalid School ID or activation token."))

            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(newPassword, salt)
            userDao.activateOrResetPassword(user.id, hash, salt, AccountActivationStatus.ACTIVE)

            sendAutomatedEmail(
                schoolId = user.schoolId,
                toEmail = user.email,
                subject = "EduSphere Pro Account Activated (${user.schoolCode})",
                htmlBody = "<p>Hello ${user.fullName},</p><p>Your School Admin account (${user.loginId}) is now active.</p>",
                plainBody = "Hello ${user.fullName}, your account (${user.loginId}) for ${user.schoolCode} is now active.",
                templateType = "ACTIVATION_CONFIRMATION"
            )
            recordAudit(user.schoolId, user.id, user.email, user.role.displayName, "ACCOUNT_ACTIVATED", "Created own password & activated ${user.loginId}")
            login(user.schoolCode, user.email, newPassword)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun requestPasswordReset(schoolCode: String, identifier: String): Result<String> {
        return try {
            val user = userDao.getUserByIdentifierAndCode(identifier.trim(), schoolCode.trim().uppercase())
                ?: return Result.failure(IllegalArgumentException("Account not found for $identifier in $schoolCode."))
            val resetToken = "RST-${UUID.randomUUID().toString().take(8).uppercase()}"
            userDao.setPasswordResetToken(user.id, resetToken)
            val dispatch = sendAutomatedEmail(
                schoolId = user.schoolId,
                toEmail = user.email,
                subject = "EduSphere Pro Password Recovery",
                htmlBody = "<p>Use recovery token <b>$resetToken</b> for School ID ${user.schoolCode}.</p>",
                plainBody = "Password recovery token: $resetToken for School ID ${user.schoolCode}.",
                templateType = "PASSWORD_RESET"
            )
            recordAudit(user.schoolId, user.id, user.email, user.role.displayName, "PASSWORD_RESET_REQUEST", "Token generated (${dispatch.statusCode})")
            Result.success(
                if (dispatch.delivered) "Recovery email sent to ${user.email}."
                else "Reset token created (${dispatch.statusCode}): $resetToken"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun confirmPasswordReset(schoolCode: String, resetToken: String, newPassword: String): Result<Unit> {
        return try {
            require(newPassword.length >= 8) { "Password must be at least 8 characters." }
            val user = userDao.getUserByResetToken(resetToken.trim(), schoolCode.trim().uppercase())
                ?: return Result.failure(IllegalArgumentException("Invalid recovery token."))
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(newPassword, salt)
            userDao.activateOrResetPassword(user.id, hash, salt, AccountActivationStatus.ACTIVE)
            recordAudit(user.schoolId, user.id, user.email, user.role.displayName, "PASSWORD_RESET_COMPLETED", "Password updated")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun switchActiveSchool(schoolId: String) = sessionManager.switchActiveSchool(schoolId)
    suspend fun logout() = sessionManager.clearSession()
    suspend fun setDarkMode(enabled: Boolean) = sessionManager.setDarkMode(enabled)
    suspend fun setLanguage(code: String) = sessionManager.setLanguage(code)
    suspend fun setApiBaseUrl(url: String) = sessionManager.setApiBaseUrl(url)

    // ==================== SCHOOL REGISTRATION & EMAIL WORKFLOW ====================

    suspend fun generateUniqueSchoolCode(): String {
        val random = SecureRandom()
        repeat(25) {
            val code = "EDU-${1000 + random.nextInt(9000)}"
            if (schoolDao.getSchoolByCode(code) == null) return code
        }
        return "EDU-${System.currentTimeMillis() % 10000}"
    }

    private fun generateRandomSecret(length: Int = 12): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789@#!"
        val rng = SecureRandom()
        return (1..length).map { chars[rng.nextInt(chars.length)] }.joinToString("")
    }

    suspend fun registerSchool(
        schoolName: String,
        city: String,
        address: String,
        board: String,
        phone: String,
        schoolEmail: String,
        principalName: String,
        adminName: String,
        adminEmail: String,
        subscriptionPlan: SubscriptionPlan = SubscriptionPlan.PRO,
        selfSelectedPassword: String? = null,
        autoSignIn: Boolean = false
    ): Result<SchoolRegistrationOutcome> {
        return try {
            require(schoolName.trim().length >= 3) { "School name must be at least 3 characters." }
            require(city.trim().isNotBlank()) { "City is required." }
            require(adminEmail.contains("@")) { "Valid School Admin email is required." }

            val schoolId = "sch_${UUID.randomUUID().toString().take(8)}"
            val schoolCode = generateUniqueSchoolCode()
            val officialEmail = schoolEmail.trim().lowercase().ifBlank { adminEmail.trim().lowercase() }
            val school = SchoolEntity(
                id = schoolId,
                schoolCode = schoolCode,
                name = schoolName.trim(),
                city = city.trim(),
                address = address.trim(),
                board = board.trim().ifBlank { "CBSE" },
                phone = phone.trim().ifBlank { "+91 00000 00000" },
                email = officialEmail,
                principalName = principalName.trim().ifBlank { adminName.trim() },
                status = SchoolStatus.ACTIVE,
                subscriptionPlan = subscriptionPlan,
                maxStudents = subscriptionPlan.maxStudents
            )
            schoolDao.insertSchool(school)

            val activationToken = "ACT-${UUID.randomUUID().toString().take(10).uppercase()}"
            val tempOrChosenPwd = selfSelectedPassword?.takeIf { it.length >= 6 } ?: generateRandomSecret(14)
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(tempOrChosenPwd, salt)
            val adminId = "usr_${UUID.randomUUID().toString().take(8)}"
            val loginId = "${schoolCode.replace("-", "")}-ADM-01"
            val isSelfActivated = !selfSelectedPassword.isNullOrBlank() && autoSignIn

            val adminUser = UserEntity(
                id = adminId,
                schoolId = schoolId,
                schoolCode = schoolCode,
                fullName = adminName.trim().ifBlank { "School Admin" },
                email = adminEmail.trim().lowercase(),
                phone = phone.trim(),
                role = UserRole.SCHOOL_ADMIN,
                passwordHash = hash,
                passwordSalt = salt,
                loginId = loginId,
                activationToken = if (isSelfActivated) "" else activationToken,
                activationStatus = if (isSelfActivated) AccountActivationStatus.ACTIVE else AccountActivationStatus.PENDING_ACTIVATION
            )
            userDao.insertUser(adminUser)

            val activationLink = "edusphere://activate?school=$schoolCode&token=$activationToken"
            val dispatch = sendAutomatedEmail(
                schoolId = schoolId,
                toEmail = officialEmail,
                subject = "Welcome to EduSphere Pro — School ID $schoolCode & Admin Activation",
                htmlBody = "<h2>${school.name} Registered</h2><p>Unique School ID: <b>$schoolCode</b></p><p>Login ID: <b>$loginId</b></p><p>Activation Token: <b>$activationToken</b></p><p>Link: $activationLink</p>",
                plainBody = "School: ${school.name} | School ID: $schoolCode | Login ID: $loginId | Activation Token: $activationToken | Link: $activationLink",
                templateType = "SCHOOL_REGISTRATION"
            )

            noticeDao.insertNotice(
                NoticeEntity(
                    id = "ntc_${UUID.randomUUID().toString().take(8)}",
                    schoolId = schoolId,
                    title = "Welcome to EduSphere Pro — $schoolCode",
                    body = "${school.name} is onboarded under ${subscriptionPlan.label} plan with School ID $schoolCode.",
                    audience = NoticeAudience.ALL,
                    priority = NoticePriority.IMPORTANT,
                    authorName = adminUser.fullName,
                    authorRole = UserRole.SCHOOL_ADMIN.displayName
                )
            )

            if (isSelfActivated) {
                val sessionToken = "esp_${UUID.randomUUID().toString().replace("-", "")}"
                sessionManager.saveSession(adminId, schoolId, sessionToken)
            }
            recordAudit(schoolId, adminId, adminUser.email, "SCHOOL_ADMIN", "SCHOOL_REGISTERED", "School $schoolCode created; Email=${dispatch.statusCode}")
            Result.success(SchoolRegistrationOutcome(school, adminUser, activationLink, dispatch.statusCode, dispatch.message))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun editSchool(school: SchoolEntity): Result<Unit> = runCatching {
        schoolDao.updateSchool(school)
        recordAudit(school.id, "admin", school.email, "MANAGEMENT", "SCHOOL_UPDATED", "Updated details for ${school.schoolCode}")
    }

    suspend fun updateSchoolStatus(schoolId: String, status: SchoolStatus): Result<Unit> = runCatching {
        schoolDao.updateSchoolStatus(schoolId, status)
        recordAudit(schoolId, "super", "super", "SUPER_ADMIN", "SCHOOL_STATUS", "Changed status to ${status.label}")
    }

    suspend fun updateSchoolSubscription(schoolId: String, plan: SubscriptionPlan, expiry: String): Result<Unit> = runCatching {
        schoolDao.updateSubscription(schoolId, plan, expiry, plan.maxStudents)
        recordAudit(schoolId, "super", "super", "SUPER_ADMIN", "SUBSCRIPTION_UPDATED", "Plan=${plan.label}, Expiry=$expiry")
    }

    suspend fun resendSchoolInvitation(schoolId: String, isIncompleteReminder: Boolean = false): Result<String> {
        val school = schoolDao.getSchoolById(schoolId) ?: return Result.failure(IllegalArgumentException("School not found"))
        val users = userDao.observeUsersForSchool(schoolId).first()
        val admin = users.firstOrNull { it.role == UserRole.SCHOOL_ADMIN }
            ?: return Result.failure(IllegalArgumentException("School Admin account not found"))

        val token = admin.activationToken.ifBlank { "ACT-${UUID.randomUUID().toString().take(8).uppercase()}" }
        if (admin.activationToken.isBlank()) {
            userDao.insertUser(admin.copy(activationToken = token, activationStatus = AccountActivationStatus.PENDING_ACTIVATION))
        }
        val link = "edusphere://activate?school=${school.schoolCode}&token=$token"
        val subject = if (isIncompleteReminder) {
            "Reminder: Complete Your EduSphere Pro Activation (${school.schoolCode})"
        } else {
            "Invitation Resent: EduSphere Pro Admin Access (${school.schoolCode})"
        }
        val dispatch = sendAutomatedEmail(
            schoolId = schoolId,
            toEmail = school.email,
            subject = subject,
            htmlBody = "<p>School ID: <b>${school.schoolCode}</b><br/>Login ID: <b>${admin.loginId}</b><br/>Token: <b>$token</b><br/>Link: $link</p>",
            plainBody = "School ID: ${school.schoolCode} | Login ID: ${admin.loginId} | Token: $token | Link: $link",
            templateType = if (isIncompleteReminder) "INCOMPLETE_REMINDER" else "INVITE_RESEND"
        )
        return Result.success("${dispatch.statusCode}: ${dispatch.message}")
    }

    // ==================== ACADEMICS & STUDENT LIFECYCLE ====================

    suspend fun addClass(schoolId: String, className: String, section: String, teacherName: String, capacity: Int): Result<Unit> = runCatching {
        require(className.isNotBlank()) { "Class name required" }
        academicSetupDao.insertClass(SchoolClassEntity("cls_${UUID.randomUUID().toString().take(8)}", schoolId, className.trim(), section.trim().ifBlank { "A" }, teacherName.trim(), capacity.coerceAtLeast(10)))
    }

    suspend fun addSubject(schoolId: String, code: String, name: String, className: String, teacherName: String): Result<Unit> = runCatching {
        require(name.isNotBlank()) { "Subject name required" }
        academicSetupDao.insertSubject(SubjectEntity("sub_${UUID.randomUUID().toString().take(8)}", schoolId, code.trim().uppercase(), name.trim(), className.trim(), teacherName.trim()))
    }

    suspend fun addAcademicSession(schoolId: String, name: String, start: String, end: String, makeCurrent: Boolean): Result<Unit> = runCatching {
        require(name.isNotBlank()) { "Session name required" }
        val id = "ses_${UUID.randomUUID().toString().take(8)}"
        academicSetupDao.insertSession(AcademicSessionEntity(id, schoolId, name.trim(), start, end, makeCurrent))
        if (makeCurrent) academicSetupDao.setCurrentSession(schoolId, id)
    }

    suspend fun addSchoolEvent(schoolId: String, title: String, dateIso: String, category: String, description: String): Result<Unit> = runCatching {
        require(title.isNotBlank()) { "Event title required" }
        academicSetupDao.insertEvent(SchoolEventEntity("evt_${UUID.randomUUID().toString().take(8)}", schoolId, title.trim(), dateIso, category, description.trim()))
    }

    suspend fun addStudentWithPortalAccounts(
        schoolId: String,
        schoolCode: String,
        fullName: String,
        className: String,
        section: String,
        rollNo: Int,
        guardianName: String,
        guardianPhone: String,
        studentEmail: String,
        parentEmail: String,
        previousSchool: String = "",
        previousPct: Double = 0.0,
        photoUri: String = ""
    ): Result<StudentEntity> {
        return try {
            require(fullName.isNotBlank()) { "Student name is required." }
            require(className.isNotBlank()) { "Class is required." }
            val studentId = "stu_${UUID.randomUUID().toString().take(8)}"
            val randNum = 100 + SecureRandom().nextInt(900)
            val admNo = "${schoolCode.replace("-", "").take(6)}-2026-$randNum"
            val student = StudentEntity(
                id = studentId,
                schoolId = schoolId,
                admissionNo = admNo,
                fullName = fullName.trim(),
                className = className.trim(),
                section = section.trim().ifBlank { "A" },
                rollNo = rollNo.coerceAtLeast(1),
                guardianName = guardianName.trim().ifBlank { "Guardian" },
                guardianPhone = guardianPhone.trim(),
                parentEmail = parentEmail.trim().lowercase(),
                studentEmail = studentEmail.trim().lowercase(),
                photoUri = photoUri,
                previousSchool = previousSchool.trim(),
                previousPercentage = previousPct
            )
            studentDao.insertStudent(student)

            // Individual unique credentials per Student and Parent (never one shared password)
            if (studentEmail.isNotBlank()) {
                val stuSalt = PasswordHasher.generateSalt()
                val stuPwd = generateRandomSecret(10)
                val stuLoginId = "${schoolCode.replace("-", "")}-STU-$randNum"
                val stuToken = "ACT-${UUID.randomUUID().toString().take(8).uppercase()}"
                userDao.insertUser(
                    UserEntity(
                        id = "usr_${UUID.randomUUID().toString().take(8)}",
                        schoolId = schoolId,
                        schoolCode = schoolCode,
                        fullName = fullName.trim(),
                        email = studentEmail.trim().lowercase(),
                        phone = guardianPhone.trim(),
                        role = UserRole.STUDENT,
                        passwordHash = PasswordHasher.hashPassword(stuPwd, stuSalt),
                        passwordSalt = stuSalt,
                        linkedClassName = className.trim(),
                        linkedStudentId = studentId,
                        loginId = stuLoginId,
                        activationToken = stuToken,
                        activationStatus = AccountActivationStatus.PENDING_ACTIVATION
                    )
                )
                sendAutomatedEmail(schoolId, studentEmail.trim().lowercase(), "Student Portal Activation ($schoolCode)", "<p>Login ID: $stuLoginId | Token: $stuToken</p>", "Login ID: $stuLoginId | Token: $stuToken", "STUDENT_ONBOARDING")
            }
            if (parentEmail.isNotBlank()) {
                val parSalt = PasswordHasher.generateSalt()
                val parPwd = generateRandomSecret(10)
                val parLoginId = "${schoolCode.replace("-", "")}-PAR-$randNum"
                val parToken = "ACT-${UUID.randomUUID().toString().take(8).uppercase()}"
                userDao.insertUser(
                    UserEntity(
                        id = "usr_${UUID.randomUUID().toString().take(8)}",
                        schoolId = schoolId,
                        schoolCode = schoolCode,
                        fullName = guardianName.trim().ifBlank { "Parent of $fullName" },
                        email = parentEmail.trim().lowercase(),
                        phone = guardianPhone.trim(),
                        role = UserRole.PARENT,
                        passwordHash = PasswordHasher.hashPassword(parPwd, parSalt),
                        passwordSalt = parSalt,
                        linkedClassName = className.trim(),
                        linkedStudentId = studentId,
                        loginId = parLoginId,
                        activationToken = parToken,
                        activationStatus = AccountActivationStatus.PENDING_ACTIVATION
                    )
                )
                sendAutomatedEmail(schoolId, parentEmail.trim().lowercase(), "Parent Portal Activation ($schoolCode)", "<p>Login ID: $parLoginId | Token: $parToken</p>", "Login ID: $parLoginId | Token: $parToken", "PARENT_ONBOARDING")
            }
            Result.success(student)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStudentPhoto(studentId: String, schoolId: String, uri: String) = runCatching {
        studentDao.updateStudentPhoto(studentId, schoolId, uri)
    }

    suspend fun promoteStudent(studentId: String, schoolId: String, nextClass: String, nextSession: String): Result<Unit> = runCatching {
        require(nextClass.isNotBlank()) { "Target class required" }
        studentDao.promoteStudent(studentId, schoolId, nextClass.trim(), nextSession.trim())
    }

    suspend fun issueTransferCertificate(studentId: String, schoolId: String): Result<String> = runCatching {
        val tcNo = "TC-2026-${1000 + SecureRandom().nextInt(9000)}"
        studentDao.issueTransferCertificate(studentId, schoolId, tcNo, System.currentTimeMillis())
        tcNo
    }

    suspend fun deleteStudent(studentId: String, schoolId: String) = runCatching {
        studentDao.deleteStudent(studentId, schoolId)
    }

    suspend fun addStaffWithAccount(
        schoolId: String,
        schoolCode: String,
        fullName: String,
        role: UserRole,
        department: String,
        subject: String,
        email: String,
        phone: String,
        salary: Double,
        assignedClass: String
    ): Result<StaffEntity> {
        return try {
            require(fullName.isNotBlank()) { "Staff name is required." }
            require(email.contains("@")) { "Valid email is required." }
            val randNum = 100 + SecureRandom().nextInt(900)
            val staffId = "stf_${UUID.randomUUID().toString().take(8)}"
            val empCode = "EMP-$randNum"
            val staff = StaffEntity(
                id = staffId,
                schoolId = schoolId,
                employeeCode = empCode,
                fullName = fullName.trim(),
                roleTitle = role.displayName,
                department = department.trim().ifBlank { "Academics" },
                subject = subject.trim().ifBlank { "General" },
                email = email.trim().lowercase(),
                phone = phone.trim(),
                monthlySalary = salary.coerceAtLeast(0.0)
            )
            staffDao.insertStaff(staff)

            val salt = PasswordHasher.generateSalt()
            val pwd = generateRandomSecret(12)
            val loginId = "${schoolCode.replace("-", "")}-${role.badgeCode.take(3)}-$randNum"
            val actToken = "ACT-${UUID.randomUUID().toString().take(8).uppercase()}"
            userDao.insertUser(
                UserEntity(
                    id = "usr_${UUID.randomUUID().toString().take(8)}",
                    schoolId = schoolId,
                    schoolCode = schoolCode,
                    fullName = fullName.trim(),
                    email = email.trim().lowercase(),
                    phone = phone.trim(),
                    role = role,
                    passwordHash = PasswordHasher.hashPassword(pwd, salt),
                    passwordSalt = salt,
                    linkedClassName = assignedClass.trim(),
                    loginId = loginId,
                    activationToken = actToken,
                    activationStatus = AccountActivationStatus.PENDING_ACTIVATION
                )
            )
            sendAutomatedEmail(schoolId, email.trim().lowercase(), "Staff Portal Activation ($schoolCode)", "<p>Login ID: $loginId | Token: $actToken</p>", "Login ID: $loginId | Token: $actToken", "STAFF_ONBOARDING")
            Result.success(staff)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteStaff(staffId: String, schoolId: String) = runCatching {
        staffDao.deleteStaff(staffId, schoolId)
    }

    // ==================== MORNING ATTENDANCE AUTOMATION ====================

    suspend fun markStudentAttendanceDraft(
        schoolId: String,
        student: StudentEntity,
        dateIso: String,
        status: AttendanceStatus,
        markedBy: String
    ): Result<Unit> = runCatching {
        val existingSub = attendanceDao.getSubmission(schoolId, student.className, dateIso)
        if (existingSub?.isFinalized == true) {
            throw IllegalStateException("Attendance for ${student.className} on $dateIso is already finalized. Use Authorized Correction.")
        }
        val recordId = "att_${schoolId}_${student.id}_$dateIso"
        attendanceDao.insertAttendance(
            AttendanceEntity(
                id = recordId,
                schoolId = schoolId,
                studentId = student.id,
                studentName = student.fullName,
                className = student.className,
                dateIso = dateIso,
                status = status,
                markedBy = markedBy,
                remarks = ""
            )
        )
    }

    /**
     * Submits and finalizes attendance for a class & date:
     * 1. Auto-marks any unmarked student in that class as ABSENT.
     * 2. Computes Present & Absent totals and English name lists.
     * 3. Sends in-app summary to authorized school staff.
     * 4. Sends absent alerts to each absent student's parent via configured Email & SMS services.
     */
    suspend fun submitAndFinalizeAttendance(
        schoolId: String,
        className: String,
        dateIso: String,
        submittedBy: String
    ): Result<AttendanceSubmissionEntity> {
        return try {
            val classStudents = studentDao.getStudentsListForSchool(schoolId)
                .filter { it.className.equals(className, ignoreCase = true) }
            require(classStudents.isNotEmpty()) { "No students enrolled in Class $className." }

            val existingRecords = attendanceDao.getAttendanceForClassDate(schoolId, className, dateIso)
                .associateBy { it.studentId }

            val autoAbsentRecords = mutableListOf<AttendanceEntity>()
            val presentNamesList = mutableListOf<String>()
            val absentStudents = mutableListOf<StudentEntity>()

            for (student in classStudents) {
                val rec = existingRecords[student.id]
                when (rec?.status) {
                    AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.EXCUSED -> {
                        presentNamesList.add(student.fullName)
                    }
                    AttendanceStatus.ABSENT -> {
                        absentStudents.add(student)
                    }
                    null -> {
                        // Automatically mark unmarked students ABSENT upon submission
                        val autoRecord = AttendanceEntity(
                            id = "att_${schoolId}_${student.id}_$dateIso",
                            schoolId = schoolId,
                            studentId = student.id,
                            studentName = student.fullName,
                            className = student.className,
                            dateIso = dateIso,
                            status = AttendanceStatus.ABSENT,
                            markedBy = submittedBy,
                            remarks = "Auto-marked absent upon submission"
                        )
                        autoAbsentRecords.add(autoRecord)
                        absentStudents.add(student)
                    }
                }
            }

            if (autoAbsentRecords.isNotEmpty()) {
                attendanceDao.insertAttendanceList(autoAbsentRecords)
            }

            val absentNamesStr = absentStudents.joinToString(", ") { it.fullName }.ifBlank { "None" }
            val presentNamesStr = presentNamesList.joinToString(", ").ifBlank { "None" }
            val submission = AttendanceSubmissionEntity(
                id = "sub_${schoolId}_${className}_$dateIso",
                schoolId = schoolId,
                className = className,
                dateIso = dateIso,
                totalStudents = classStudents.size,
                presentCount = presentNamesList.size,
                absentCount = absentStudents.size,
                presentNames = presentNamesStr,
                absentNames = absentNamesStr,
                submittedBy = submittedBy,
                isFinalized = true
            )
            attendanceDao.insertSubmission(submission)

            // Summary notification to authorized staff
            commDao.insertNotification(
                InAppNotificationEntity(
                    id = "notif_${UUID.randomUUID().toString().take(8)}",
                    schoolId = schoolId,
                    userId = "ALL_STAFF",
                    title = "Attendance Finalized: Class $className ($dateIso)",
                    body = "Present (${presentNamesList.size}): $presentNamesStr | Absent (${absentStudents.size}): $absentNamesStr",
                    category = "ATTENDANCE"
                )
            )

            // Send absent alerts to parents via configured Email & SMS
            for (absent in absentStudents) {
                if (absent.parentEmail.isNotBlank()) {
                    sendAutomatedEmail(
                        schoolId = schoolId,
                        toEmail = absent.parentEmail,
                        subject = "Absence Alert: ${absent.fullName} ($dateIso)",
                        htmlBody = "<p>Dear ${absent.guardianName}, ${absent.fullName} (Class ${absent.className}) was marked <b>Absent</b> on $dateIso.</p>",
                        plainBody = "Dear ${absent.guardianName}, ${absent.fullName} (Class ${absent.className}) was marked Absent on $dateIso.",
                        templateType = "ABSENT_ALERT"
                    )
                }
                if (absent.guardianPhone.isNotBlank()) {
                    sendAutomatedSms(
                        schoolId = schoolId,
                        toPhone = absent.guardianPhone,
                        message = "EduSphere Alert: ${absent.fullName} (Class ${absent.className}) is marked ABSENT on $dateIso."
                    )
                }
            }

            recordAudit(schoolId, submittedBy, submittedBy, "STAFF", "ATTENDANCE_SUBMITTED", "Class $className ($dateIso): ${presentNamesList.size} Present, ${absentStudents.size} Absent")
            Result.success(submission)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun correctAttendanceWithAudit(
        schoolId: String,
        student: StudentEntity,
        dateIso: String,
        oldStatus: AttendanceStatus?,
        newStatus: AttendanceStatus,
        changedBy: String,
        reason: String
    ): Result<Unit> = runCatching {
        require(reason.trim().length >= 3) { "Correction reason is required for the audit log." }
        attendanceDao.insertAttendance(
            AttendanceEntity(
                id = "att_${schoolId}_${student.id}_$dateIso",
                schoolId = schoolId,
                studentId = student.id,
                studentName = student.fullName,
                className = student.className,
                dateIso = dateIso,
                status = newStatus,
                markedBy = changedBy,
                remarks = "Corrected: $reason"
            )
        )
        attendanceDao.insertAttendanceAudit(
            AttendanceAuditEntity(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                studentId = student.id,
                studentName = student.fullName,
                dateIso = dateIso,
                oldStatus = oldStatus?.label ?: "Unmarked",
                newStatus = newStatus.label,
                changedBy = changedBy,
                reason = reason.trim()
            )
        )
    }

    suspend fun markStaffAttendance(
        schoolId: String,
        staff: StaffEntity,
        dateIso: String,
        status: AttendanceStatus,
        checkInTime: String,
        markedBy: String
    ): Result<Unit> = runCatching {
        attendanceDao.insertStaffAttendance(
            StaffAttendanceEntity(
                id = "stfatt_${schoolId}_${staff.id}_$dateIso",
                schoolId = schoolId,
                staffId = staff.id,
                staffName = staff.fullName,
                dateIso = dateIso,
                status = status,
                checkInTime = checkInTime,
                markedBy = markedBy
            )
        )
    }

    // ==================== FEES, STRUCTURES & REMINDERS ====================

    suspend fun addFeeStructure(schoolId: String, className: String, title: String, category: String, amount: Double, cycle: BillingCycle): Result<Unit> = runCatching {
        require(title.isNotBlank() && amount > 0) { "Title and positive amount required" }
        feeDao.insertFeeStructure(FeeStructureEntity("fs_${UUID.randomUUID().toString().take(8)}", schoolId, className.trim(), title.trim(), category.trim(), amount, cycle))
    }

    suspend fun generateInvoicesFromStructure(schoolId: String, structure: FeeStructureEntity, dueDateIso: String): Result<Int> {
        return try {
            val students = studentDao.getStudentsListForSchool(schoolId)
                .filter { it.className.equals(structure.className, ignoreCase = true) }
            require(students.isNotEmpty()) { "No students in Class ${structure.className}." }
            val created = students.map { s ->
                FeeInvoiceEntity(
                    id = "fee_${UUID.randomUUID().toString().take(8)}",
                    schoolId = schoolId,
                    studentId = s.id,
                    studentName = s.fullName,
                    className = s.className,
                    title = structure.feeTitle,
                    category = structure.category,
                    totalAmount = structure.amount,
                    paidAmount = 0.0,
                    dueDateIso = dueDateIso,
                    status = FeeStatus.PENDING,
                    billingCycle = structure.billingCycle
                )
            }
            feeDao.insertInvoices(created)
            Result.success(created.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createFeeInvoice(schoolId: String, student: StudentEntity, title: String, category: String, amount: Double, dueDateIso: String, cycle: BillingCycle = BillingCycle.MONTHLY): Result<FeeInvoiceEntity> {
        return try {
            require(title.isNotBlank() && amount > 0.0) { "Valid title and positive amount required." }
            val invoice = FeeInvoiceEntity(
                id = "fee_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                studentId = student.id,
                studentName = student.fullName,
                className = student.className,
                title = title.trim(),
                category = category.trim().ifBlank { "Tuition" },
                totalAmount = amount,
                paidAmount = 0.0,
                dueDateIso = dueDateIso.ifBlank { "2026-12-31" },
                status = FeeStatus.PENDING,
                billingCycle = cycle
            )
            feeDao.insertInvoice(invoice)
            Result.success(invoice)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun payInvoice(invoice: FeeInvoiceEntity, paymentAmount: Double, method: PaymentMethod, collectorName: String): Result<FeeInvoiceEntity> {
        return try {
            require(paymentAmount > 0.0) { "Payment amount must be positive." }
            val newPaid = (invoice.paidAmount + paymentAmount).coerceAtMost(invoice.totalAmount)
            val newStatus = if (newPaid >= invoice.totalAmount - 0.01) FeeStatus.PAID else FeeStatus.PARTIAL
            val receipt = invoice.receiptNumber.ifBlank { "RCP-2026-${1000 + SecureRandom().nextInt(9000)}" }
            val updated = invoice.copy(
                paidAmount = newPaid,
                status = newStatus,
                receiptNumber = receipt,
                paymentMethod = method,
                paidAt = System.currentTimeMillis(),
                collectedBy = collectorName
            )
            feeDao.updateInvoice(updated)
            recordAudit(invoice.schoolId, collectorName, collectorName, "FINANCE", "FEE_PAYMENT", "${invoice.studentName}: Paid ${paymentAmount.toInt()} (${receipt})")
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendFeeReminders(schoolId: String): Result<String> {
        return try {
            val studentsMap = studentDao.getStudentsListForSchool(schoolId).associateBy { it.id }
            val dueInvoices = feeDao.observeInvoicesForSchool(schoolId).first()
                .filter { it.status == FeeStatus.PENDING || it.status == FeeStatus.PARTIAL || it.status == FeeStatus.OVERDUE }
            if (dueInvoices.isEmpty()) return Result.success("No pending fee dues found.")

            var sentCount = 0
            var configNeeded = false
            val now = System.currentTimeMillis()
            for (inv in dueInvoices) {
                val due = (inv.totalAmount - inv.paidAmount).coerceAtLeast(0.0)
                val student = studentsMap[inv.studentId]
                feeDao.updateInvoice(inv.copy(lastReminderSentAt = now, reminderCount = inv.reminderCount + 1))
                commDao.insertNotification(
                    InAppNotificationEntity(
                        id = "notif_${UUID.randomUUID().toString().take(8)}",
                        schoolId = schoolId,
                        userId = "",
                        title = "Fee Reminder: ${inv.title}",
                        body = "INR ${due.toInt()} due for ${inv.studentName} by ${inv.dueDateIso}",
                        category = "FEE_REMINDER"
                    )
                )
                if (!student?.parentEmail.isNullOrBlank()) {
                    val res = sendAutomatedEmail(
                        schoolId = schoolId,
                        toEmail = student!!.parentEmail,
                        subject = "Fee Payment Reminder: ${inv.title}",
                        htmlBody = "<p>Dear ${student.guardianName}, balance of <b>INR ${due.toInt()}</b> is due for ${inv.studentName} by ${inv.dueDateIso}.</p>",
                        plainBody = "Fee due INR ${due.toInt()} for ${inv.studentName} by ${inv.dueDateIso}.",
                        templateType = "FEE_REMINDER"
                    )
                    if (res.delivered) sentCount++ else if (res.statusCode == "CONFIG_REQUIRED") configNeeded = true
                }
            }
            Result.success(
                if (configNeeded) "Processed ${dueInvoices.size} reminders (in-app logged; configure Email API key for external email)."
                else "Dispatched $sentCount fee reminder emails."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== EXAMS, TIMETABLE & HOMEWORK ====================

    suspend fun publishExamResult(schoolId: String, examName: String, student: StudentEntity, subject: String, marksObtained: Int, maxMarks: Int, remarks: String, publishedBy: String): Result<ExamResultEntity> {
        return try {
            require(examName.isNotBlank() && subject.isNotBlank()) { "Exam name and subject required." }
            require(maxMarks > 0 && marksObtained in 0..maxMarks) { "Marks must be 0..$maxMarks." }
            val pct = (marksObtained * 100.0) / maxMarks
            val grade = when {
                pct >= 90.0 -> "A+"
                pct >= 80.0 -> "A"
                pct >= 70.0 -> "B+"
                pct >= 60.0 -> "B"
                pct >= 50.0 -> "C"
                pct >= 40.0 -> "D"
                else -> "F"
            }
            val res = ExamResultEntity("exm_${UUID.randomUUID().toString().take(8)}", schoolId, examName.trim(), student.id, student.fullName, student.className, subject.trim(), marksObtained, maxMarks, grade, remarks.trim(), publishedBy)
            examDao.insertResult(res)
            Result.success(res)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addTimetableSlot(schoolId: String, className: String, dayOfWeek: String, periodNumber: Int, startTime: String, endTime: String, subject: String, teacherName: String, roomNumber: String) = runCatching {
        require(subject.isNotBlank()) { "Subject required" }
        timetableDao.insertSlot(TimetableEntity("tt_${UUID.randomUUID().toString().take(8)}", schoolId, className.trim(), dayOfWeek, periodNumber, startTime, endTime, subject.trim(), teacherName.trim(), roomNumber.trim().ifBlank { "Room 101" }))
    }

    suspend fun deleteTimetableSlot(slotId: String, schoolId: String) = runCatching { timetableDao.deleteSlot(slotId, schoolId) }

    suspend fun assignHomework(schoolId: String, className: String, subject: String, title: String, description: String, dueDateIso: String, assignedBy: String) = runCatching {
        require(title.isNotBlank()) { "Title required" }
        homeworkDao.insertHomework(HomeworkEntity("hw_${UUID.randomUUID().toString().take(8)}", schoolId, className.trim(), subject.trim(), title.trim(), description.trim(), dueDateIso.ifBlank { "2026-12-10" }, assignedBy))
    }

    suspend fun submitHomeworkOnline(homeworkId: String, schoolId: String, submissionText: String) = runCatching {
        require(submissionText.isNotBlank()) { "Enter your assignment response or link." }
        homeworkDao.submitHomeworkOnline(homeworkId, schoolId, submissionText.trim(), HomeworkSubmissionStatus.SUBMITTED, System.currentTimeMillis())
    }

    suspend fun toggleHomeworkCompleted(homeworkId: String, schoolId: String, completed: Boolean) = runCatching {
        homeworkDao.updateHomeworkCompleted(homeworkId, schoolId, completed)
    }

    // ==================== SPORTS MANAGEMENT ====================

    suspend fun registerAthlete(
        schoolId: String,
        student: StudentEntity?,
        athleteName: String,
        sport: SportType,
        age: Int,
        weightKg: Double,
        gender: String,
        ageCategory: String,
        weightCategory: String,
        teamName: String,
        coachName: String
    ): Result<SportAthleteEntity> {
        return try {
            val name = athleteName.ifBlank { student?.fullName.orEmpty() }
            require(name.isNotBlank()) { "Athlete name is required." }
            val athlete = SportAthleteEntity(
                id = "ath_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                studentId = student?.id.orEmpty(),
                athleteName = name.trim(),
                sport = sport,
                age = age.coerceIn(5, 25),
                weightKg = weightKg.coerceIn(15.0, 150.0),
                gender = gender,
                ageCategory = ageCategory.ifBlank { "U-17" },
                weightCategory = weightCategory.ifBlank { "Open" },
                teamName = teamName.ifBlank { "School Squad" },
                coachName = coachName.ifBlank { "Head Coach" }
            )
            sportsDao.insertAthlete(athlete)
            Result.success(athlete)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createCompetitionWithBrackets(
        schoolId: String,
        title: String,
        sport: SportType,
        ageCategory: String,
        weightCategory: String,
        venue: String,
        eventDateIso: String,
        refereeName: String
    ): Result<SportCompetitionEntity> {
        return try {
            require(title.isNotBlank()) { "Competition title required." }
            val compId = "cmp_${UUID.randomUUID().toString().take(8)}"
            val athletes = sportsDao.observeAthletesForSchool(schoolId).first()
                .filter { it.sport == sport }
            val matches = mutableListOf<SportMatchEntity>()
            val pairedNames = athletes.map { it.athleteName }.ifEmpty { listOf("Team Alpha", "Team Beta") }
            val chunks = pairedNames.chunked(2)
            chunks.forEachIndexed { idx, pair ->
                val pA = pair.getOrElse(0) { "Bye" }
                val pB = pair.getOrElse(1) { "BYE" }
                matches.add(
                    SportMatchEntity(
                        id = "mat_${UUID.randomUUID().toString().take(8)}",
                        schoolId = schoolId,
                        competitionId = compId,
                        roundName = if (chunks.size == 1) "Final" else "Round 1 - Match ${idx + 1}",
                        participantA = pA,
                        participantB = pB,
                        matchTime = "${9 + idx}:30 AM",
                        refereeName = refereeName.ifBlank { "Official Referee" },
                        status = "Scheduled"
                    )
                )
            }
            val comp = SportCompetitionEntity(
                id = compId,
                schoolId = schoolId,
                title = title.trim(),
                sport = sport,
                ageCategory = ageCategory,
                weightCategory = weightCategory,
                venue = venue.ifBlank { "Main Sports Arena" },
                eventDateIso = eventDateIso.ifBlank { "2026-12-20" },
                refereeName = refereeName.ifBlank { "Official Referee" },
                status = "Draws Generated",
                bracketSummary = "${matches.size} bracket match(es) generated"
            )
            sportsDao.insertCompetition(comp)
            sportsDao.insertMatches(matches)
            Result.success(comp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMatchScore(match: SportMatchEntity, scoreA: Int, scoreB: Int, finalize: Boolean): Result<Unit> = runCatching {
        val winner = if (finalize) {
            if (scoreA >= scoreB) match.participantA else match.participantB
        } else ""
        sportsDao.updateMatch(
            match.copy(
                scoreA = scoreA.coerceAtLeast(0),
                scoreB = scoreB.coerceAtLeast(0),
                winnerName = winner,
                status = if (finalize) "Completed" else "Live"
            )
        )
    }

    suspend fun awardMedal(schoolId: String, competition: SportCompetitionEntity?, athlete: SportAthleteEntity, medalType: MedalType): Result<Unit> = runCatching {
        sportsDao.insertMedal(
            SportMedalEntity(
                id = "med_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                competitionId = competition?.id.orEmpty(),
                competitionTitle = competition?.title ?: "${athlete.sport.label} Championship",
                athleteId = athlete.id,
                athleteName = athlete.athleteName,
                sport = athlete.sport,
                medalType = medalType
            )
        )
    }

    // ==================== NOTICES, INTEGRATIONS, BACKUP & UPDATES ====================

    suspend fun postNotice(schoolId: String, title: String, body: String, audience: NoticeAudience, priority: NoticePriority, authorName: String, authorRole: String) = runCatching {
        require(title.isNotBlank() && body.isNotBlank()) { "Title and message required" }
        val targetSchool = if (audience == NoticeAudience.GLOBAL_SCHOOLS) "PLATFORM" else schoolId
        noticeDao.insertNotice(NoticeEntity("ntc_${UUID.randomUUID().toString().take(8)}", targetSchool, title.trim(), body.trim(), audience, priority, authorName, authorRole))
    }

    suspend fun deleteNotice(noticeId: String) = runCatching { noticeDao.deleteNotice(noticeId) }
    suspend fun markNotificationRead(id: String) = commDao.markNotificationRead(id)

    suspend fun saveEmailProviderConfig(provider: String, endpoint: String, senderEmail: String, senderName: String, apiKey: String) {
        credentialVault.saveEmailConfig(provider, endpoint, senderEmail, senderName, apiKey)
    }

    suspend fun saveSmsProviderConfig(provider: String, endpoint: String, senderId: String, apiKey: String) {
        credentialVault.saveSmsConfig(provider, endpoint, senderId, apiKey)
    }

    suspend fun saveCloudProviderConfig(endpoint: String, apiKey: String) {
        credentialVault.saveCloudConfig(endpoint, apiKey)
        sessionManager.setApiBaseUrl(endpoint)
    }

    suspend fun toggleFeatureFlag(flagId: String, enabled: Boolean, updatedBy: String) {
        platformOpsDao.updateFeatureFlag(flagId, enabled, updatedBy, System.currentTimeMillis())
    }

    suspend fun createBackupAndRecordUpdateCheck(label: String = "pre_update"): Result<BackupSummary> {
        return try {
            val mgr = backupManager ?: return Result.failure(IllegalStateException("Backup manager unavailable"))
            val summary = mgr.createBackup(label)
            platformOpsDao.insertUpdateHistory(
                AppUpdateHistoryEntity(
                    id = "upd_${UUID.randomUUID().toString().take(8)}",
                    versionCode = 3,
                    versionName = "3.0.0",
                    schemaVersion = EduSphereDatabase.SCHEMA_VERSION,
                    notes = "Backup verified (${summary.schoolCount} schools, ${summary.studentCount} students, SHA256=${summary.checksumSha256.take(10)})",
                    compatibilityStatus = "Compatible (Schema v${EduSphereDatabase.SCHEMA_VERSION})",
                    backupCreated = true
                )
            )
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncSchoolWithBackend(
        apiBaseUrl: String,
        schoolId: String,
        schoolCode: String,
        token: String,
        studentCount: Int,
        staffCount: Int,
        invoiceCount: Int,
        attendanceCount: Int,
        athleteCount: Int
    ): Result<String> {
        val trimmedUrl = apiBaseUrl.trim()
        if (trimmedUrl.isBlank()) {
            return Result.failure(IllegalStateException("Cloud Backend URL not configured. Set your REST API endpoint in Integrations to sync."))
        }
        return try {
            val apiKey = credentialVault.getDecryptedCloudApiKey().orEmpty()
            val checksum = backupManager?.createBackup("sync")?.checksumSha256 ?: "no_checksum"
            val api = EduSphereApiService.create(trimmedUrl)
            val health = api.checkHealth(apiKey)
            if (health.isSuccessful) {
                val syncResp = api.pushSchoolSnapshot(
                    schoolId = schoolId,
                    tenantHeader = schoolId,
                    bearerToken = "Bearer $token",
                    apiKey = apiKey,
                    payload = SchoolSyncPayload(schoolId, schoolCode, studentCount, staffCount, invoiceCount, attendanceCount, athleteCount, checksum)
                )
                sessionManager.markSynced()
                if (syncResp.isSuccessful) Result.success("Cloud sync succeeded ($trimmedUrl)")
                else Result.failure(IllegalStateException("Cloud sync endpoint returned HTTP ${syncResp.code()}"))
            } else {
                Result.failure(IllegalStateException("Cloud server returned HTTP ${health.code()}"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Cloud sync failed: ${e.javaClass.simpleName} (${e.message ?: "Unreachable"})"))
        }
    }

    suspend fun sendAutomatedEmail(
        schoolId: String,
        toEmail: String,
        subject: String,
        htmlBody: String,
        plainBody: String,
        templateType: String
    ) = withContext(Dispatchers.IO) {
        val config = credentialVault.configFlow.first()
        val apiKey = credentialVault.getDecryptedEmailApiKey()
        val res = integrationClients.sendEmail(config, apiKey, toEmail, subject, htmlBody, plainBody)
        commDao.insertEmailLog(
            EmailDeliveryLogEntity(
                id = "eml_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                recipientEmail = toEmail,
                subject = subject,
                bodyPreview = plainBody.take(180),
                templateType = templateType,
                provider = config.emailProvider,
                status = res.statusCode,
                errorMessage = if (res.delivered) "" else res.message
            )
        )
        res
    }

    suspend fun sendAutomatedSms(
        schoolId: String,
        toPhone: String,
        message: String
    ) = withContext(Dispatchers.IO) {
        val config = credentialVault.configFlow.first()
        val apiKey = credentialVault.getDecryptedSmsApiKey()
        val res = integrationClients.sendSms(config, apiKey, toPhone, message)
        commDao.insertSmsLog(
            SmsDeliveryLogEntity(
                id = "sms_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                recipientPhone = toPhone,
                message = message,
                provider = config.smsProvider,
                status = res.statusCode,
                errorMessage = if (res.delivered) "" else res.message
            )
        )
        res
    }

    private suspend fun recordAudit(schoolId: String, userId: String, email: String, role: String, action: String, details: String) {
        commDao.insertAuditLog(
            AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                userId = userId,
                userEmail = email,
                role = role,
                action = action,
                details = details
            )
        )
    }
}

data class SchoolRegistrationOutcome(
    val school: SchoolEntity,
    val adminUser: UserEntity,
    val activationLink: String,
    val emailStatus: String,
    val emailDetail: String
)
