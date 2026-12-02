package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupRestoreManager
import com.example.data.export.PdfExportHelper
import com.example.data.local.EduSphereDatabase
import com.example.data.repository.EduSphereRepository
import com.example.data.security.SecureCredentialVault
import com.example.data.security.SessionManager
import com.example.domain.model.AccountActivationStatus
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.BillingCycle
import com.example.domain.model.MedalType
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SchoolStatus
import com.example.domain.model.SportType
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EduSphereProSuiteTest {

    private lateinit var context: Context
    private lateinit var db: EduSphereDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var vault: SecureCredentialVault
    private lateinit var backupManager: BackupRestoreManager
    private lateinit var pdfHelper: PdfExportHelper
    private lateinit var repository: EduSphereRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, EduSphereDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sessionManager = SessionManager(context)
        vault = SecureCredentialVault(context)
        runBlocking {
            vault.clearAll()
            sessionManager.clearSession()
        }
        backupManager = BackupRestoreManager(context, db)
        pdfHelper = PdfExportHelper(context)
        repository = EduSphereRepository(db, sessionManager, vault, backupManager = backupManager)
    }

    @After
    fun tearDown() {
        runBlocking {
            vault.clearAll()
            sessionManager.clearSession()
        }
        db.close()
    }

    @Test
    fun `all 7 roles authenticate with unique passwords and login IDs`() = runTest {
        repository.initializeDatabase()

        val logins = listOf(
            Triple("PLATFORM", "zaid.super@edusphere.pro", "Zaid#Super2026") to UserRole.SUPER_ADMIN,
            Triple("PLATFORM", "ESP-SUPER-01", "Zaid#Super2026") to UserRole.SUPER_ADMIN,
            Triple("EDU-1001", "admin@horizon.edu", "Horizon@Adm1") to UserRole.SCHOOL_ADMIN,
            Triple("EDU-1001", "principal@horizon.edu", "Horizon@Pri2") to UserRole.PRINCIPAL,
            Triple("EDU-1001", "EDU1001-TCH-01", "Horizon@Tch3") to UserRole.TEACHER,
            Triple("EDU-1001", "accounts@horizon.edu", "Horizon@Acc4") to UserRole.ACCOUNTANT,
            Triple("EDU-1001", "aarav@horizon.edu", "Aarav@Stu5") to UserRole.STUDENT,
            Triple("EDU-1001", "parent.sharma@horizon.edu", "Sharma@Par6") to UserRole.PARENT
        )

        for ((creds, expectedRole) in logins) {
            val res = repository.login(creds.first, creds.second, creds.third)
            assertTrue("Failed login for ${creds.second}: ${res.exceptionOrNull()}", res.isSuccess)
            assertEquals(expectedRole, res.getOrThrow().role)
        }

        // Wrong password must fail
        val badRes = repository.login("EDU-1001", "admin@horizon.edu", "WrongPassword!")
        assertTrue(badRes.isFailure)
    }

    @Test
    fun `school registration auto-generates unique ID, activation flow, and logs honest unconfigured email status`() = runTest {
        repository.initializeDatabase()

        val regRes = repository.registerSchool(
            schoolName = "Apex Global School",
            city = "Hyderabad",
            address = "100 Jubilee Hills",
            board = "CBSE",
            phone = "+91 40 2333 4444",
            schoolEmail = "office@apexglobal.edu",
            principalName = "Dr. Kavita Rao",
            adminName = "Sameer Ali",
            adminEmail = "sameer@apexglobal.edu",
            subscriptionPlan = SubscriptionPlan.ENTERPRISE,
            selfSelectedPassword = null,
            autoSignIn = false
        )
        assertTrue(regRes.isSuccess)
        val outcome = regRes.getOrThrow()
        val generatedCode = outcome.school.schoolCode
        assertTrue("Expected EDU-XXXX format, got $generatedCode", generatedCode.matches(Regex("EDU-\\d{4}")))
        assertTrue(generatedCode !in listOf("EDU-1001", "EDU-2002"))
        assertEquals(AccountActivationStatus.PENDING_ACTIVATION, outcome.adminUser.activationStatus)
        assertTrue(outcome.adminUser.activationToken.startsWith("ACT-"))

        // Without external email provider configured, log must honestly record CONFIG_REQUIRED (never fake SENT)
        assertEquals("CONFIG_REQUIRED", outcome.emailStatus)
        val emailLogs = repository.observeEmailLogs(outcome.school.id).first()
        assertEquals(1, emailLogs.size)
        assertEquals("CONFIG_REQUIRED", emailLogs.first().status)

        // Cannot login before activation
        val preLogin = repository.login(generatedCode, "sameer@apexglobal.edu", "AnyPass123")
        assertTrue(preLogin.isFailure)

        // Activate account with token & self-chosen password
        val actRes = repository.activateAccount(generatedCode, outcome.adminUser.activationToken, "Sameer#2026")
        assertTrue(actRes.isSuccess)
        assertEquals(AccountActivationStatus.ACTIVE, actRes.getOrThrow().activationStatus)

        // Now login succeeds with user's own password
        val postLogin = repository.login(generatedCode, "sameer@apexglobal.edu", "Sameer#2026")
        assertTrue(postLogin.isSuccess)

        // Suspend & deactivate lifecycle
        assertTrue(repository.updateSchoolStatus(outcome.school.id, SchoolStatus.SUSPENDED).isSuccess)
        val suspendedLogin = repository.login(generatedCode, "sameer@apexglobal.edu", "Sameer#2026")
        assertTrue(suspendedLogin.isFailure)
    }

    @Test
    fun `multi-school tenant data isolation prevents cross-school leakage`() = runTest {
        repository.initializeDatabase()

        val horizonStudents = repository.observeStudents("sch_horizon_01").first()
        val crestwoodStudents = repository.observeStudents("sch_crestwood_02").first()

        assertTrue(horizonStudents.all { it.schoolId == "sch_horizon_01" })
        assertTrue(crestwoodStudents.all { it.schoolId == "sch_crestwood_02" })
        assertFalse(horizonStudents.any { it.fullName == "Zoya Khan" })
        assertFalse(crestwoodStudents.any { it.fullName == "Aarav Sharma" })
    }

    @Test
    fun `morning attendance automation leaves draft unfinalized, auto-marks absent on submit, notifies staff and parents, and audits corrections`() = runTest {
        repository.initializeDatabase()
        val dateIso = "2026-12-03"
        val horizonId = "sch_horizon_01"
        val students10A = repository.observeStudents(horizonId).first().filter { it.className == "10-A" }
        assertEquals(3, students10A.size) // Aarav Sharma, Diya Patel, Kabir Roy

        val aarav = students10A.first { it.fullName == "Aarav Sharma" }
        val diya = students10A.first { it.fullName == "Diya Patel" }
        val kabir = students10A.first { it.fullName == "Kabir Roy" }

        // Draft marking only two students
        assertTrue(repository.markStudentAttendanceDraft(horizonId, aarav, dateIso, AttendanceStatus.PRESENT, "Ananya Verma").isSuccess)
        assertTrue(repository.markStudentAttendanceDraft(horizonId, diya, dateIso, AttendanceStatus.PRESENT, "Ananya Verma").isSuccess)

        // Never finalized before teacher submits
        val preSubmit = repository.observeAttendanceSubmissions(horizonId).first().find { it.dateIso == dateIso }
        assertEquals(null, preSubmit)
        val preKabir = repository.observeAttendance(horizonId).first().find { it.studentId == kabir.id && it.dateIso == dateIso }
        assertEquals(null, preKabir)

        // Submit & finalize
        val subRes = repository.submitAndFinalizeAttendance(horizonId, "10-A", dateIso, "Ananya Verma")
        assertTrue(subRes.isSuccess)
        val submission = subRes.getOrThrow()
        assertTrue(submission.isFinalized)
        assertEquals(3, submission.totalStudents)
        assertEquals(2, submission.presentCount)
        assertEquals(1, submission.absentCount)
        assertTrue(submission.presentNames.contains("Aarav Sharma"))
        assertTrue(submission.presentNames.contains("Diya Patel"))
        assertEquals("Kabir Roy", submission.absentNames)

        // Kabir was auto-marked ABSENT in DB
        val postKabir = repository.observeAttendance(horizonId).first().find { it.studentId == kabir.id && it.dateIso == dateIso }
        assertNotNull(postKabir)
        assertEquals(AttendanceStatus.ABSENT, postKabir?.status)

        // Staff notification + absent parent alert logs created
        val staffNotifs = repository.observeNotifications(horizonId, "usr_h_principal").first()
        assertTrue(staffNotifs.any { it.title.contains("Attendance Finalized") && it.body.contains("Kabir Roy") })
        val absentEmails = repository.observeEmailLogs(horizonId).first()
        assertTrue(absentEmails.any { it.recipientEmail == kabir.parentEmail && it.templateType == "ABSENT_ALERT" })

        // Authorized correction logs audit entry
        val corrRes = repository.correctAttendanceWithAudit(
            horizonId, kabir, dateIso, AttendanceStatus.ABSENT, AttendanceStatus.EXCUSED, "Dr. Meera Nair", "Medical leave approved"
        )
        assertTrue(corrRes.isSuccess)
        val audits = repository.observeAttendanceAudits(horizonId).first()
        assertTrue(audits.any { it.studentId == kabir.id && it.oldStatus == "Absent" && it.newStatus == "Excused" && it.reason == "Medical leave approved" })
    }

    @Test
    fun `fee structures, class invoicing, reminders, payment receipts, PDF and CSV exports work end to end`() = runTest {
        repository.initializeDatabase()
        val horizonId = "sch_horizon_01"
        val school = repository.observeSchool(horizonId).first()
        val structures = repository.observeFeeStructures(horizonId).first()
        val tuition = structures.first()

        val genCount = repository.generateInvoicesFromStructure(horizonId, tuition, "2026-12-25").getOrThrow()
        assertEquals(3, genCount)

        val reminderMsg = repository.sendFeeReminders(horizonId).getOrThrow()
        assertTrue(reminderMsg.contains("reminders", ignoreCase = true))

        val invoices = repository.observeInvoices(horizonId).first()
        val targetInv = invoices.first { it.status != com.example.domain.model.FeeStatus.PAID }
        val paidInv = repository.payInvoice(targetInv, targetInv.totalAmount, PaymentMethod.UPI, "Vikram Malhotra").getOrThrow()
        assertEquals(com.example.domain.model.FeeStatus.PAID, paidInv.status)
        assertTrue(paidInv.receiptNumber.startsWith("RCP-2026-"))

        // Real PDF & CSV exports
        val student = repository.observeStudents(horizonId).first().first()
        val exams = repository.observeExamResults(horizonId).first()
        val receiptPdf = pdfHelper.generateFeeReceiptPdf(paidInv, school)
        val idCardPdf = pdfHelper.generateStudentIdCardPdf(student, school)
        val tcPdf = pdfHelper.generateTransferCertificatePdf(student.copy(tcIssued = true, tcNumber = "TC-100"), school)
        val marksheetPdf = pdfHelper.generateMarksheetPdf(student, exams, school)
        val csvFile = pdfHelper.exportSchoolReportCsv(school, listOf(student), invoices, exams)

        assertTrue(receiptPdf.exists() && receiptPdf.length() > 100)
        assertTrue(idCardPdf.exists() && idCardPdf.length() > 100)
        assertTrue(tcPdf.exists() && tcPdf.length() > 100)
        assertTrue(marksheetPdf.exists() && marksheetPdf.length() > 100)
        assertTrue(csvFile.exists() && csvFile.readText().contains("STUDENTS"))
    }

    @Test
    fun `sports management supports karate tournaments, brackets, live scoreboard, medals, and certificate PDF`() = runTest {
        repository.initializeDatabase()
        val horizonId = "sch_horizon_01"
        val school = repository.observeSchool(horizonId).first()
        val student = repository.observeStudents(horizonId).first().first()

        val ath1 = repository.registerAthlete(
            horizonId, student, "Aarav Sharma", SportType.TAEKWONDO, 15, 54.0, "Boys", "Under-17", "-55 kg", "Horizon Tigers", "Master Lee"
        ).getOrThrow()
        val ath2 = repository.registerAthlete(
            horizonId, null, "Vikram Rathore", SportType.TAEKWONDO, 15, 53.5, "Boys", "Under-17", "-55 kg", "Horizon Tigers", "Master Lee"
        ).getOrThrow()

        val comp = repository.createCompetitionWithBrackets(
            horizonId, "Winter Taekwondo Open", SportType.TAEKWONDO, "Under-17", "-55 kg", "Indoor Mat 1", "2026-12-22", "Referee Sunita"
        ).getOrThrow()
        assertTrue(comp.bracketSummary.contains("bracket"))

        val matches = repository.observeMatches(horizonId).first().filter { it.competitionId == comp.id }
        assertTrue(matches.isNotEmpty())
        val firstMatch = matches.first()
        assertTrue(repository.updateMatchScore(firstMatch, 14, 9, finalize = true).isSuccess)

        val updatedMatch = repository.observeMatches(horizonId).first().first { it.id == firstMatch.id }
        assertEquals("Completed", updatedMatch.status)
        assertEquals(firstMatch.participantA, updatedMatch.winnerName)

        assertTrue(repository.awardMedal(horizonId, comp, ath1, MedalType.GOLD).isSuccess)
        val certPdf = pdfHelper.generateSportsCertificatePdf(
            ath1,
            repository.observeMedals(horizonId).first().first { it.athleteId == ath1.id },
            school
        )
        assertTrue(certPdf.exists() && certPdf.length() > 100)
        assertEquals(SportType.TAEKWONDO, ath2.sport)
    }

    @Test
    fun `encrypted vault, honest unconfigured cloud sync, and backup integrity work properly`() = runTest {
        repository.initializeDatabase()

        repository.saveEmailProviderConfig("RESEND", "https://api.resend.com/emails", "noreply@edusphere.pro", "EduSphere", "re_secret_123")
        assertEquals("re_secret_123", vault.getDecryptedEmailApiKey())
        assertTrue(vault.configFlow.first().hasEmailApiKey)

        // Blank Cloud URL fails cleanly instead of pretending success
        val syncFail = repository.syncSchoolWithBackend("", "sch_horizon_01", "EDU-1001", "tok", 4, 4, 3, 3, 2)
        assertTrue(syncFail.isFailure)

        // Backup & compatibility verification
        val summary = repository.createBackupAndRecordUpdateCheck("pre_update_test").getOrThrow()
        assertTrue(summary.file.exists())
        assertTrue(summary.schoolCount >= 2)
        assertTrue(backupManager.verifyBackupIntegrity(summary.file).isSuccess)
    }
}
