package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.security.PasswordHasher
import com.example.domain.model.AccountActivationStatus
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.BillingCycle
import com.example.domain.model.FeeStatus
import com.example.domain.model.MedalType
import com.example.domain.model.NoticeAudience
import com.example.domain.model.NoticePriority
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SchoolStatus
import com.example.domain.model.SportType
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserRole
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        SchoolEntity::class,
        UserEntity::class,
        StudentEntity::class,
        StaffEntity::class,
        AttendanceEntity::class,
        FeeInvoiceEntity::class,
        ExamResultEntity::class,
        TimetableEntity::class,
        HomeworkEntity::class,
        NoticeEntity::class,
        SchoolClassEntity::class,
        SubjectEntity::class,
        AcademicSessionEntity::class,
        SchoolEventEntity::class,
        StaffAttendanceEntity::class,
        AttendanceAuditEntity::class,
        AttendanceSubmissionEntity::class,
        FeeStructureEntity::class,
        EmailDeliveryLogEntity::class,
        SmsDeliveryLogEntity::class,
        InAppNotificationEntity::class,
        AuditLogEntity::class,
        SportAthleteEntity::class,
        SportCompetitionEntity::class,
        SportMatchEntity::class,
        SportMedalEntity::class,
        FeatureFlagEntity::class,
        AppUpdateHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(EduSphereConverters::class)
abstract class EduSphereDatabase : RoomDatabase() {
    abstract fun schoolDao(): SchoolDao
    abstract fun userDao(): UserDao
    abstract fun studentDao(): StudentDao
    abstract fun staffDao(): StaffDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun feeDao(): FeeDao
    abstract fun examDao(): ExamDao
    abstract fun timetableDao(): TimetableDao
    abstract fun homeworkDao(): HomeworkDao
    abstract fun noticeDao(): NoticeDao
    abstract fun academicSetupDao(): AcademicSetupDao
    abstract fun communicationAndAuditDao(): CommunicationAndAuditDao
    abstract fun sportsDao(): SportsDao
    abstract fun platformOpsDao(): PlatformOpsDao

    companion object {
        const val SCHEMA_VERSION = 2

        @Volatile
        private var INSTANCE: EduSphereDatabase? = null
        private val seedMutex = Mutex()

        /**
         * Preserves existing v1 school data while upgrading schema to v2 with new SaaS,
         * Attendance Automation, Sports Management, Email/SMS Logs, and Update History tables.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE schools ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE schools ADD COLUMN logoUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE schools ADD COLUMN subscriptionPlan TEXT NOT NULL DEFAULT 'PRO'")
                db.execSQL("ALTER TABLE schools ADD COLUMN subscriptionExpiry TEXT NOT NULL DEFAULT '2027-12-31'")
                db.execSQL("ALTER TABLE schools ADD COLUMN maxStudents INTEGER NOT NULL DEFAULT 1500")

                db.execSQL("ALTER TABLE users ADD COLUMN loginId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN activationToken TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN activationStatus TEXT NOT NULL DEFAULT 'ACTIVE'")
                db.execSQL("ALTER TABLE users ADD COLUMN passwordResetToken TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE students ADD COLUMN photoUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE students ADD COLUMN academicSession TEXT NOT NULL DEFAULT '2026-2027'")
                db.execSQL("ALTER TABLE students ADD COLUMN previousSchool TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE students ADD COLUMN previousPercentage REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE students ADD COLUMN tcIssued INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE students ADD COLUMN tcNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE students ADD COLUMN tcIssuedAt INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE fee_invoices ADD COLUMN billingCycle TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE fee_invoices ADD COLUMN lastReminderSentAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE fee_invoices ADD COLUMN reminderCount INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE homework ADD COLUMN submissionText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE homework ADD COLUMN submissionStatus TEXT NOT NULL DEFAULT 'ASSIGNED'")
                db.execSQL("ALTER TABLE homework ADD COLUMN submittedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE homework ADD COLUMN teacherFeedback TEXT NOT NULL DEFAULT ''")

                db.execSQL("CREATE TABLE IF NOT EXISTS school_classes (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, className TEXT NOT NULL, section TEXT NOT NULL, classTeacherName TEXT NOT NULL, capacity INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_school_classes_schoolId ON school_classes(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS subjects (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, code TEXT NOT NULL, name TEXT NOT NULL, className TEXT NOT NULL, teacherName TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_subjects_schoolId ON subjects(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS academic_sessions (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, sessionName TEXT NOT NULL, startDateIso TEXT NOT NULL, endDateIso TEXT NOT NULL, isCurrent INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_academic_sessions_schoolId ON academic_sessions(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS school_events (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, title TEXT NOT NULL, eventDateIso TEXT NOT NULL, category TEXT NOT NULL, description TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_school_events_schoolId ON school_events(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS staff_attendance (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, staffId TEXT NOT NULL, staffName TEXT NOT NULL, dateIso TEXT NOT NULL, status TEXT NOT NULL, checkInTime TEXT NOT NULL, markedBy TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_staff_attendance_schoolId_dateIso ON staff_attendance(schoolId, dateIso)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_staff_attendance_schoolId_staffId_dateIso ON staff_attendance(schoolId, staffId, dateIso)")

                db.execSQL("CREATE TABLE IF NOT EXISTS attendance_audit (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, studentId TEXT NOT NULL, studentName TEXT NOT NULL, dateIso TEXT NOT NULL, oldStatus TEXT NOT NULL, newStatus TEXT NOT NULL, changedBy TEXT NOT NULL, reason TEXT NOT NULL, changedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_attendance_audit_schoolId_dateIso ON attendance_audit(schoolId, dateIso)")

                db.execSQL("CREATE TABLE IF NOT EXISTS attendance_submissions (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, className TEXT NOT NULL, dateIso TEXT NOT NULL, totalStudents INTEGER NOT NULL, presentCount INTEGER NOT NULL, absentCount INTEGER NOT NULL, presentNames TEXT NOT NULL, absentNames TEXT NOT NULL, submittedBy TEXT NOT NULL, submittedAt INTEGER NOT NULL, isFinalized INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_attendance_submissions_schoolId_className_dateIso ON attendance_submissions(schoolId, className, dateIso)")

                db.execSQL("CREATE TABLE IF NOT EXISTS fee_structures (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, className TEXT NOT NULL, feeTitle TEXT NOT NULL, category TEXT NOT NULL, amount REAL NOT NULL, billingCycle TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_fee_structures_schoolId ON fee_structures(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS email_logs (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, recipientEmail TEXT NOT NULL, subject TEXT NOT NULL, bodyPreview TEXT NOT NULL, templateType TEXT NOT NULL, provider TEXT NOT NULL, status TEXT NOT NULL, errorMessage TEXT NOT NULL, sentAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_email_logs_schoolId ON email_logs(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS sms_logs (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, recipientPhone TEXT NOT NULL, message TEXT NOT NULL, provider TEXT NOT NULL, status TEXT NOT NULL, errorMessage TEXT NOT NULL, sentAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_logs_schoolId ON sms_logs(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS in_app_notifications (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, userId TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, category TEXT NOT NULL, isRead INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_in_app_notifications_schoolId ON in_app_notifications(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS audit_logs (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, userId TEXT NOT NULL, userEmail TEXT NOT NULL, role TEXT NOT NULL, action TEXT NOT NULL, details TEXT NOT NULL, timestamp INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_schoolId ON audit_logs(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS sport_athletes (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, studentId TEXT NOT NULL, athleteName TEXT NOT NULL, sport TEXT NOT NULL, age INTEGER NOT NULL, weightKg REAL NOT NULL, gender TEXT NOT NULL, ageCategory TEXT NOT NULL, weightCategory TEXT NOT NULL, teamName TEXT NOT NULL, coachName TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sport_athletes_schoolId ON sport_athletes(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS sport_competitions (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, title TEXT NOT NULL, sport TEXT NOT NULL, ageCategory TEXT NOT NULL, weightCategory TEXT NOT NULL, venue TEXT NOT NULL, eventDateIso TEXT NOT NULL, refereeName TEXT NOT NULL, status TEXT NOT NULL, bracketSummary TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sport_competitions_schoolId ON sport_competitions(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS sport_matches (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, competitionId TEXT NOT NULL, roundName TEXT NOT NULL, participantA TEXT NOT NULL, participantB TEXT NOT NULL, scoreA INTEGER NOT NULL, scoreB INTEGER NOT NULL, winnerName TEXT NOT NULL, matchTime TEXT NOT NULL, refereeName TEXT NOT NULL, status TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sport_matches_schoolId_competitionId ON sport_matches(schoolId, competitionId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS sport_medals (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, competitionId TEXT NOT NULL, competitionTitle TEXT NOT NULL, athleteId TEXT NOT NULL, athleteName TEXT NOT NULL, sport TEXT NOT NULL, medalType TEXT NOT NULL, awardedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sport_medals_schoolId ON sport_medals(schoolId)")

                db.execSQL("CREATE TABLE IF NOT EXISTS feature_flags (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, featureKey TEXT NOT NULL, featureTitle TEXT NOT NULL, description TEXT NOT NULL, isEnabled INTEGER NOT NULL, updatedBy TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_feature_flags_schoolId_featureKey ON feature_flags(schoolId, featureKey)")

                db.execSQL("CREATE TABLE IF NOT EXISTS app_update_history (id TEXT NOT NULL PRIMARY KEY, versionCode INTEGER NOT NULL, versionName TEXT NOT NULL, schemaVersion INTEGER NOT NULL, notes TEXT NOT NULL, compatibilityStatus TEXT NOT NULL, backupCreated INTEGER NOT NULL, appliedAt INTEGER NOT NULL)")
            }
        }

        fun getInstance(context: Context): EduSphereDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EduSphereDatabase::class.java,
                    "edusphere_pro.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensureSeeded(db: EduSphereDatabase) {
            seedMutex.withLock {
                if (db.schoolDao().getSchoolCount() > 0) return

                val now = System.currentTimeMillis()
                val dayMs = 86_400_000L

                val horizonId = "sch_horizon_01"
                val crestwoodId = "sch_crestwood_02"

                val schools = listOf(
                    SchoolEntity(
                        id = horizonId,
                        schoolCode = "EDU-1001",
                        name = "Horizon International Academy",
                        city = "New Delhi",
                        board = "CBSE",
                        phone = "+91 11 4520 8800",
                        email = "info@horizon.edu",
                        principalName = "Dr. Meera Nair",
                        status = SchoolStatus.ACTIVE,
                        createdAt = now - 60 * dayMs,
                        address = "Plot 14, Knowledge Park III, New Delhi 110045",
                        subscriptionPlan = SubscriptionPlan.ENTERPRISE,
                        subscriptionExpiry = "2027-12-31",
                        maxStudents = 10000
                    ),
                    SchoolEntity(
                        id = crestwoodId,
                        schoolCode = "EDU-2002",
                        name = "Crestwood STEM High",
                        city = "Bengaluru",
                        board = "ICSE",
                        phone = "+91 80 4192 7700",
                        email = "contact@crestwood.edu",
                        principalName = "Prof. Arvind Menon",
                        status = SchoolStatus.ACTIVE,
                        createdAt = now - 35 * dayMs,
                        address = "88 Innovation Avenue, Whitefield, Bengaluru 560066",
                        subscriptionPlan = SubscriptionPlan.PRO,
                        subscriptionExpiry = "2027-06-30",
                        maxStudents = 1500
                    )
                )
                db.schoolDao().insertSchools(schools)

                fun mkUser(
                    id: String,
                    schoolId: String,
                    schoolCode: String,
                    loginId: String,
                    name: String,
                    email: String,
                    phone: String,
                    role: UserRole,
                    rawPassword: String,
                    linkedClass: String = "",
                    linkedStudentId: String = ""
                ): UserEntity {
                    val salt = PasswordHasher.generateSalt()
                    val hash = PasswordHasher.hashPassword(rawPassword, salt)
                    return UserEntity(
                        id = id,
                        schoolId = schoolId,
                        schoolCode = schoolCode,
                        fullName = name,
                        email = email,
                        phone = phone,
                        role = role,
                        passwordHash = hash,
                        passwordSalt = salt,
                        linkedClassName = linkedClass,
                        linkedStudentId = linkedStudentId,
                        createdAt = now - 30 * dayMs,
                        loginId = loginId,
                        activationStatus = AccountActivationStatus.ACTIVE
                    )
                }

                // Individual unique login IDs and distinct per-user passwords
                val users = listOf(
                    mkUser("usr_super_zaid", "PLATFORM", "PLATFORM", "ESP-SUPER-01", "Mohammad Zaid", "zaid.super@edusphere.pro", "+91 98100 00001", UserRole.SUPER_ADMIN, "Zaid#Super2026"),
                    // School 1: Horizon International Academy (EDU-1001)
                    mkUser("usr_h_admin", horizonId, "EDU-1001", "EDU1001-ADM-01", "Farhan Siddiqui", "admin@horizon.edu", "+91 98110 10001", UserRole.SCHOOL_ADMIN, "Horizon@Adm1"),
                    mkUser("usr_h_principal", horizonId, "EDU-1001", "EDU1001-PRI-01", "Dr. Meera Nair", "principal@horizon.edu", "+91 98110 10002", UserRole.PRINCIPAL, "Horizon@Pri2"),
                    mkUser("usr_h_teacher", horizonId, "EDU-1001", "EDU1001-TCH-01", "Ananya Verma", "teacher@horizon.edu", "+91 98110 10003", UserRole.TEACHER, "Horizon@Tch3", linkedClass = "10-A"),
                    mkUser("usr_h_accountant", horizonId, "EDU-1001", "EDU1001-ACC-01", "Vikram Malhotra", "accounts@horizon.edu", "+91 98110 10004", UserRole.ACCOUNTANT, "Horizon@Acc4"),
                    mkUser("usr_h_student_1", horizonId, "EDU-1001", "EDU1001-STU-01", "Aarav Sharma", "aarav@horizon.edu", "+91 98110 10005", UserRole.STUDENT, "Aarav@Stu5", linkedClass = "10-A", linkedStudentId = "stu_h_01"),
                    mkUser("usr_h_parent_1", horizonId, "EDU-1001", "EDU1001-PAR-01", "Rajesh Sharma", "parent.sharma@horizon.edu", "+91 98110 10006", UserRole.PARENT, "Sharma@Par6", linkedClass = "10-A", linkedStudentId = "stu_h_01"),
                    // School 2: Crestwood STEM High (EDU-2002)
                    mkUser("usr_c_admin", crestwoodId, "EDU-2002", "EDU2002-ADM-01", "Karan Deshmukh", "admin@crestwood.edu", "+91 98450 20001", UserRole.SCHOOL_ADMIN, "Crest@Adm7"),
                    mkUser("usr_c_principal", crestwoodId, "EDU-2002", "EDU2002-PRI-01", "Prof. Arvind Menon", "principal@crestwood.edu", "+91 98450 20002", UserRole.PRINCIPAL, "Crest@Pri8"),
                    mkUser("usr_c_teacher", crestwoodId, "EDU-2002", "EDU2002-TCH-01", "Priya Iyer", "teacher@crestwood.edu", "+91 98450 20003", UserRole.TEACHER, "Crest@Tch9", linkedClass = "9-B"),
                    mkUser("usr_c_student_1", crestwoodId, "EDU-2002", "EDU2002-STU-01", "Zoya Khan", "zoya@crestwood.edu", "+91 98450 20004", UserRole.STUDENT, "Zoya@Stu10", linkedClass = "9-B", linkedStudentId = "stu_c_01"),
                    mkUser("usr_c_parent_1", crestwoodId, "EDU-2002", "EDU2002-PAR-01", "Imran Khan", "parent.khan@crestwood.edu", "+91 98450 20005", UserRole.PARENT, "Khan@Par11", linkedClass = "9-B", linkedStudentId = "stu_c_01")
                )
                db.userDao().insertUsers(users)

                val students = listOf(
                    StudentEntity("stu_h_01", horizonId, "HIA-2026-001", "Aarav Sharma", "10-A", "A", 1, "Rajesh Sharma", "+91 98110 10006", "parent.sharma@horizon.edu", "aarav@horizon.edu", previousSchool = "Delhi Public Junior", previousPercentage = 91.5),
                    StudentEntity("stu_h_02", horizonId, "HIA-2026-002", "Diya Patel", "10-A", "A", 2, "Suresh Patel", "+91 98110 10012", "suresh.patel@horizon.edu", "diya@horizon.edu", previousSchool = "Horizon Primary", previousPercentage = 88.2),
                    StudentEntity("stu_h_03", horizonId, "HIA-2026-003", "Kabir Roy", "10-A", "A", 3, "Neha Roy", "+91 98110 10013", "neha.roy@horizon.edu", "kabir@horizon.edu", previousSchool = "St. Xavier Junior", previousPercentage = 84.0),
                    StudentEntity("stu_h_04", horizonId, "HIA-2026-004", "Sana Mirza", "9-A", "A", 1, "Tariq Mirza", "+91 98110 10014", "tariq.mirza@horizon.edu", "sana@horizon.edu", previousSchool = "Lotus Valley", previousPercentage = 93.0),
                    StudentEntity("stu_c_01", crestwoodId, "CSH-2026-001", "Zoya Khan", "9-B", "B", 1, "Imran Khan", "+91 98450 20005", "parent.khan@crestwood.edu", "zoya@crestwood.edu", previousSchool = "Bishop Cotton", previousPercentage = 95.0),
                    StudentEntity("stu_c_02", crestwoodId, "CSH-2026-002", "Rohan Hegde", "9-B", "B", 2, "Sunita Hegde", "+91 98450 20012", "sunita.hegde@crestwood.edu", "rohan@crestwood.edu", previousSchool = "National Public", previousPercentage = 87.4)
                )
                db.studentDao().insertStudents(students)

                val staff = listOf(
                    StaffEntity("stf_h_01", horizonId, "EMP-101", "Dr. Meera Nair", "Principal", "Administration", "Leadership", "principal@horizon.edu", "+91 98110 10002", 125000.0),
                    StaffEntity("stf_h_02", horizonId, "EMP-102", "Ananya Verma", "Senior Teacher", "Mathematics", "Mathematics", "teacher@horizon.edu", "+91 98110 10003", 68000.0),
                    StaffEntity("stf_h_03", horizonId, "EMP-103", "Raghav Joshi", "Physics Lecturer", "Science", "Physics", "raghav@horizon.edu", "+91 98110 10021", 64000.0),
                    StaffEntity("stf_h_04", horizonId, "EMP-104", "Vikram Malhotra", "Chief Accountant", "Finance", "Accounts", "accounts@horizon.edu", "+91 98110 10004", 72000.0),
                    StaffEntity("stf_c_01", crestwoodId, "EMP-201", "Prof. Arvind Menon", "Principal", "Administration", "Leadership", "principal@crestwood.edu", "+91 98450 20002", 130000.0),
                    StaffEntity("stf_c_02", crestwoodId, "EMP-202", "Priya Iyer", "STEM Coordinator", "Computer Science", "AI & Robotics", "teacher@crestwood.edu", "+91 98450 20003", 74000.0)
                )
                db.staffDao().insertStaffList(staff)

                db.academicSetupDao().insertClasses(
                    listOf(
                        SchoolClassEntity("cls_h_10a", horizonId, "10-A", "A", "Ananya Verma", 40),
                        SchoolClassEntity("cls_h_9a", horizonId, "9-A", "A", "Raghav Joshi", 40),
                        SchoolClassEntity("cls_c_9b", crestwoodId, "9-B", "B", "Priya Iyer", 35)
                    )
                )
                db.academicSetupDao().insertSubjects(
                    listOf(
                        SubjectEntity("sub_h_mth", horizonId, "MTH-10", "Mathematics", "10-A", "Ananya Verma"),
                        SubjectEntity("sub_h_phy", horizonId, "PHY-10", "Physics", "10-A", "Raghav Joshi"),
                        SubjectEntity("sub_h_cs", horizonId, "CSC-10", "Computer Science", "10-A", "Ananya Verma"),
                        SubjectEntity("sub_c_ai", crestwoodId, "AIR-09", "AI & Robotics", "9-B", "Priya Iyer")
                    )
                )
                db.academicSetupDao().insertSessions(
                    listOf(
                        AcademicSessionEntity("ses_h_26", horizonId, "2026-2027", "2026-04-01", "2027-03-31", true),
                        AcademicSessionEntity("ses_c_26", crestwoodId, "2026-2027", "2026-04-01", "2027-03-31", true)
                    )
                )
                db.academicSetupDao().insertEvents(
                    listOf(
                        SchoolEventEntity("evt_h_1", horizonId, "Annual Inter-House Sports Meet", "2026-12-18", "Sports", "Karate, Football & Athletics Finals at Main Ground"),
                        SchoolEventEntity("evt_h_2", horizonId, "Parent-Teacher Conference", "2026-12-12", "Academic", "Term 2 progress review in Main Auditorium"),
                        SchoolEventEntity("evt_c_1", crestwoodId, "Winter Robotics Expo", "2026-12-20", "STEM", "Live robotics demonstration by Grade 9-B")
                    )
                )

                val attendance = listOf(
                    AttendanceEntity("att_h_1", horizonId, "stu_h_01", "Aarav Sharma", "10-A", "2026-12-01", AttendanceStatus.PRESENT, "Ananya Verma", "On time"),
                    AttendanceEntity("att_h_2", horizonId, "stu_h_02", "Diya Patel", "10-A", "2026-12-01", AttendanceStatus.PRESENT, "Ananya Verma", ""),
                    AttendanceEntity("att_h_3", horizonId, "stu_h_03", "Kabir Roy", "10-A", "2026-12-01", AttendanceStatus.ABSENT, "Ananya Verma", "Parent notified"),
                    AttendanceEntity("att_c_1", crestwoodId, "stu_c_01", "Zoya Khan", "9-B", "2026-12-01", AttendanceStatus.PRESENT, "Priya Iyer", ""),
                    AttendanceEntity("att_c_2", crestwoodId, "stu_c_02", "Rohan Hegde", "9-B", "2026-12-01", AttendanceStatus.PRESENT, "Priya Iyer", "")
                )
                db.attendanceDao().insertAttendanceList(attendance)

                db.feeDao().insertFeeStructures(
                    listOf(
                        FeeStructureEntity("fs_h_10a", horizonId, "10-A", "Monthly Tuition & Lab", "Tuition", 9500.0, BillingCycle.MONTHLY),
                        FeeStructureEntity("fs_h_10a_ann", horizonId, "10-A", "Annual Academic & Sports Kit", "Annual", 18000.0, BillingCycle.ANNUAL),
                        FeeStructureEntity("fs_c_9b", crestwoodId, "9-B", "STEM Robotics & Tuition", "Tuition", 11000.0, BillingCycle.MONTHLY)
                    )
                )

                val invoices = listOf(
                    FeeInvoiceEntity(
                        id = "fee_h_01",
                        schoolId = horizonId,
                        studentId = "stu_h_01",
                        studentName = "Aarav Sharma",
                        className = "10-A",
                        title = "Term 2 Tuition & Lab Fee",
                        category = "Tuition",
                        totalAmount = 28500.0,
                        paidAmount = 28500.0,
                        dueDateIso = "2026-11-30",
                        status = FeeStatus.PAID,
                        receiptNumber = "RCP-2026-8412",
                        paymentMethod = PaymentMethod.UPI,
                        paidAt = now - 4 * dayMs,
                        collectedBy = "Vikram Malhotra",
                        billingCycle = BillingCycle.MONTHLY
                    ),
                    FeeInvoiceEntity(
                        id = "fee_h_02",
                        schoolId = horizonId,
                        studentId = "stu_h_01",
                        studentName = "Aarav Sharma",
                        className = "10-A",
                        title = "Winter Transport & Exam Fee",
                        category = "Transport & Exam",
                        totalAmount = 6400.0,
                        paidAmount = 0.0,
                        dueDateIso = "2026-12-15",
                        status = FeeStatus.PENDING,
                        billingCycle = BillingCycle.MONTHLY
                    ),
                    FeeInvoiceEntity(
                        id = "fee_h_03",
                        schoolId = horizonId,
                        studentId = "stu_h_02",
                        studentName = "Diya Patel",
                        className = "10-A",
                        title = "Term 2 Tuition & Lab Fee",
                        category = "Tuition",
                        totalAmount = 28500.0,
                        paidAmount = 15000.0,
                        dueDateIso = "2026-12-10",
                        status = FeeStatus.PARTIAL,
                        receiptNumber = "RCP-2026-8429",
                        paymentMethod = PaymentMethod.BANK_TRANSFER,
                        paidAt = now - 2 * dayMs,
                        collectedBy = "Vikram Malhotra",
                        billingCycle = BillingCycle.MONTHLY
                    ),
                    FeeInvoiceEntity(
                        id = "fee_h_04",
                        schoolId = horizonId,
                        studentId = "stu_h_03",
                        studentName = "Kabir Roy",
                        className = "10-A",
                        title = "Term 2 Tuition & Sports Fee",
                        category = "Tuition",
                        totalAmount = 26000.0,
                        paidAmount = 0.0,
                        dueDateIso = "2026-11-25",
                        status = FeeStatus.OVERDUE,
                        billingCycle = BillingCycle.ANNUAL
                    ),
                    FeeInvoiceEntity(
                        id = "fee_c_01",
                        schoolId = crestwoodId,
                        studentId = "stu_c_01",
                        studentName = "Zoya Khan",
                        className = "9-B",
                        title = "STEM Robotics & Term Fee",
                        category = "Tuition",
                        totalAmount = 32000.0,
                        paidAmount = 32000.0,
                        dueDateIso = "2026-11-28",
                        status = FeeStatus.PAID,
                        receiptNumber = "RCP-2026-9011",
                        paymentMethod = PaymentMethod.CARD,
                        paidAt = now - 3 * dayMs,
                        collectedBy = "Karan Deshmukh",
                        billingCycle = BillingCycle.ANNUAL
                    )
                )
                db.feeDao().insertInvoices(invoices)

                val exams = listOf(
                    ExamResultEntity("exm_h_01", horizonId, "Mid-Term Assessment 2026", "stu_h_01", "Aarav Sharma", "10-A", "Mathematics", 94, 100, "A+", "Outstanding analytical skills", "Ananya Verma"),
                    ExamResultEntity("exm_h_02", horizonId, "Mid-Term Assessment 2026", "stu_h_01", "Aarav Sharma", "10-A", "Physics", 89, 100, "A", "Strong conceptual clarity", "Raghav Joshi"),
                    ExamResultEntity("exm_h_03", horizonId, "Mid-Term Assessment 2026", "stu_h_01", "Aarav Sharma", "10-A", "Computer Science", 97, 100, "A+", "Top scorer in coding lab", "Ananya Verma"),
                    ExamResultEntity("exm_h_04", horizonId, "Mid-Term Assessment 2026", "stu_h_02", "Diya Patel", "10-A", "Mathematics", 88, 100, "A", "Consistent performer", "Ananya Verma"),
                    ExamResultEntity("exm_h_05", horizonId, "Mid-Term Assessment 2026", "stu_h_03", "Kabir Roy", "10-A", "Mathematics", 76, 100, "B+", "Good improvement", "Ananya Verma"),
                    ExamResultEntity("exm_c_01", crestwoodId, "Term 1 STEM Eval", "stu_c_01", "Zoya Khan", "9-B", "AI & Robotics", 96, 100, "A+", "Built autonomous rover prototype", "Priya Iyer")
                )
                db.examDao().insertResults(exams)

                val timetable = listOf(
                    TimetableEntity("tt_h_1", horizonId, "10-A", "Monday", 1, "08:30", "09:20", "Mathematics", "Ananya Verma", "Room 204"),
                    TimetableEntity("tt_h_2", horizonId, "10-A", "Monday", 2, "09:25", "10:15", "Physics", "Raghav Joshi", "Lab 02"),
                    TimetableEntity("tt_h_3", horizonId, "10-A", "Tuesday", 1, "08:30", "09:20", "Computer Science", "Ananya Verma", "CS Lab"),
                    TimetableEntity("tt_h_4", horizonId, "10-A", "Wednesday", 1, "08:30", "09:20", "English Literature", "Meera Nair", "Room 204"),
                    TimetableEntity("tt_c_1", crestwoodId, "9-B", "Monday", 1, "09:00", "09:50", "AI & Robotics", "Priya Iyer", "Maker Lab")
                )
                db.timetableDao().insertSlots(timetable)

                val homework = listOf(
                    HomeworkEntity("hw_h_1", horizonId, "10-A", "Mathematics", "Quadratic Equations Problem Set", "Complete Exercise 4.3 Questions 1–12 in your notebook.", "2026-12-05", "Ananya Verma", false),
                    HomeworkEntity("hw_h_2", horizonId, "10-A", "Physics", "Optics Ray Diagram Worksheet", "Draw concave & convex lens ray diagrams for 5 focal distances.", "2026-12-06", "Raghav Joshi", true),
                    HomeworkEntity("hw_c_1", crestwoodId, "9-B", "AI & Robotics", "Sensor Calibration Report", "Document ultrasonic distance calibration readings.", "2026-12-07", "Priya Iyer", false)
                )
                db.homeworkDao().insertHomeworkList(homework)

                val notices = listOf(
                    NoticeEntity(
                        id = "ntc_global_1",
                        schoolId = "PLATFORM",
                        title = "EduSphere Pro v3.0 ERP & Sports Suite Live",
                        body = "All schools now include Morning Attendance Automation, PDF Marksheets & Receipts, Multi-School Sports Brackets, and Cloud Sync.",
                        audience = NoticeAudience.GLOBAL_SCHOOLS,
                        priority = NoticePriority.IMPORTANT,
                        authorName = "Mohammad Zaid",
                        authorRole = "Super Admin",
                        createdAt = now - dayMs
                    ),
                    NoticeEntity(
                        id = "ntc_h_1",
                        schoolId = horizonId,
                        title = "Parent-Teacher Conference Schedule",
                        body = "Term 2 Parent-Teacher Conference will be held on Saturday, December 12 from 9:00 AM to 1:30 PM in the Main Auditorium.",
                        audience = NoticeAudience.PARENTS_STUDENTS,
                        priority = NoticePriority.URGENT,
                        authorName = "Dr. Meera Nair",
                        authorRole = "Principal",
                        createdAt = now - 12 * 3_600_000L
                    ),
                    NoticeEntity(
                        id = "ntc_c_1",
                        schoolId = crestwoodId,
                        title = "Annual Robotics & STEM Expo",
                        body = "Project registrations for the Winter STEM Expo close this Friday. Submit team rosters to Ms. Priya Iyer.",
                        audience = NoticeAudience.ALL,
                        priority = NoticePriority.IMPORTANT,
                        authorName = "Prof. Arvind Menon",
                        authorRole = "Principal",
                        createdAt = now - 18 * 3_600_000L
                    )
                )
                db.noticeDao().insertNotices(notices)

                // Sports Seed Data
                db.sportsDao().insertAthletes(
                    listOf(
                        SportAthleteEntity("ath_h_1", horizonId, "stu_h_01", "Aarav Sharma", SportType.KARATE, 15, 52.0, "Boys", "U-17", "Under 55 kg", "Horizon Dragons", "Sensei Vikram"),
                        SportAthleteEntity("ath_h_2", horizonId, "stu_h_02", "Diya Patel", SportType.TAEKWONDO, 15, 48.0, "Girls", "U-17", "Under 50 kg", "Horizon Falcons", "Coach Ritu"),
                        SportAthleteEntity("ath_h_3", horizonId, "stu_h_03", "Kabir Roy", SportType.FOOTBALL, 16, 58.0, "Boys", "U-17", "Open", "Horizon XI", "Coach Arjun"),
                        SportAthleteEntity("ath_h_4", horizonId, "stu_h_04", "Sana Mirza", SportType.KHO_KHO, 14, 44.0, "Girls", "U-14", "Open", "Horizon Swift", "Coach Ritu"),
                        SportAthleteEntity("ath_c_1", crestwoodId, "stu_c_01", "Zoya Khan", SportType.BADMINTON, 14, 46.0, "Girls", "U-14", "Singles", "Crestwood Smashers", "Coach Kiran")
                    )
                )
                db.sportsDao().insertCompetitions(
                    listOf(
                        SportCompetitionEntity("cmp_h_1", horizonId, "Winter Inter-House Karate Championship", SportType.KARATE, "U-17", "Under 55 kg", "Indoor Dojo Arena", "2026-12-18", "Sensei Rajesh", "Live", "Round 1: Aarav Sharma vs Kabir Roy"),
                        SportCompetitionEntity("cmp_c_1", crestwoodId, "Crestwood STEM Cup Badminton", SportType.BADMINTON, "U-14", "Singles", "Indoor Court 1", "2026-12-20", "Coach Meena", "Scheduled", "Knockout Draw Ready")
                    )
                )
                db.sportsDao().insertMatches(
                    listOf(
                        SportMatchEntity("mat_h_1", horizonId, "cmp_h_1", "Final", "Aarav Sharma", "Kabir Roy", 8, 5, "Aarav Sharma", "10:30 AM", "Sensei Rajesh", "Completed"),
                        SportMatchEntity("mat_c_1", crestwoodId, "cmp_c_1", "Semifinal", "Zoya Khan", "Rohan Hegde", 21, 16, "Zoya Khan", "11:15 AM", "Coach Meena", "Completed")
                    )
                )
                db.sportsDao().insertMedals(
                    listOf(
                        SportMedalEntity("med_h_1", horizonId, "cmp_h_1", "Winter Inter-House Karate Championship", "ath_h_1", "Aarav Sharma", SportType.KARATE, MedalType.GOLD),
                        SportMedalEntity("med_h_2", horizonId, "cmp_h_1", "Winter Inter-House Karate Championship", "ath_h_3", "Kabir Roy", SportType.KARATE, MedalType.SILVER),
                        SportMedalEntity("med_c_1", crestwoodId, "cmp_c_1", "Crestwood STEM Cup Badminton", "ath_c_1", "Zoya Khan", SportType.BADMINTON, MedalType.GOLD)
                    )
                )

                // Feature Flags & Update History
                db.platformOpsDao().insertFeatureFlags(
                    listOf(
                        FeatureFlagEntity("ff_sports", "PLATFORM", "sports_management", "Sports Management & Brackets", "Athletes, Karate/Taekwondo/Kho-Kho/Football/Cricket draws & medals", true),
                        FeatureFlagEntity("ff_att_auto", "PLATFORM", "attendance_automation", "Morning Attendance Automation", "Auto-mark unmarked absent on submission + audit log", true),
                        FeatureFlagEntity("ff_email_sms", "PLATFORM", "email_sms_alerts", "Automated Email & SMS Notifications", "Real REST notifications for onboarding, absentees & fee dues", true),
                        FeatureFlagEntity("ff_pdf_excel", "PLATFORM", "pdf_excel_export", "PDF Marksheets, Receipts & CSV Export", "Generate downloadable PDFs and Excel-compatible CSV reports", true),
                        FeatureFlagEntity("ff_parent_pay", "PLATFORM", "parent_fee_portal", "Parent Online Fee Payment", "Enable parents to pay pending invoices and download receipts", true)
                    )
                )
                db.platformOpsDao().insertUpdateHistory(
                    AppUpdateHistoryEntity("upd_1", 1, "1.0.0", 1, "Initial multi-school launch with Room & Retrofit", "Verified", true, now - 30 * dayMs)
                )
                db.platformOpsDao().insertUpdateHistory(
                    AppUpdateHistoryEntity("upd_2", 2, "3.0.0", 2, "100-Feature ERP Upgrade: Migration 1->2, Sports, Attendance Automation, PDF/CSV, Encrypted Vault", "Verified", true, now)
                )
            }
        }
    }
}
