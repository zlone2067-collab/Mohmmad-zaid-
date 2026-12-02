package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AccountActivationStatus
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.BillingCycle
import com.example.domain.model.FeeStatus
import com.example.domain.model.HomeworkSubmissionStatus
import com.example.domain.model.MedalType
import com.example.domain.model.NoticeAudience
import com.example.domain.model.NoticePriority
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SchoolStatus
import com.example.domain.model.SportType
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserRole

@Entity(
    tableName = "schools",
    indices = [Index(value = ["schoolCode"], unique = true)]
)
data class SchoolEntity(
    @PrimaryKey val id: String,
    val schoolCode: String,
    val name: String,
    val city: String,
    val board: String,
    val phone: String,
    val email: String,
    val principalName: String,
    val status: SchoolStatus = SchoolStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    // v2 SaaS fields
    val address: String = "",
    val logoUri: String = "",
    val subscriptionPlan: SubscriptionPlan = SubscriptionPlan.PRO,
    val subscriptionExpiry: String = "2027-12-31",
    val maxStudents: Int = 1500
)

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["schoolId"]),
        Index(value = ["email", "schoolCode"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val schoolCode: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val passwordHash: String,
    val passwordSalt: String,
    val linkedClassName: String = "",
    val linkedStudentId: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    // v2 Identity & Activation fields
    val loginId: String = "",
    val activationToken: String = "",
    val activationStatus: AccountActivationStatus = AccountActivationStatus.ACTIVE,
    val passwordResetToken: String = ""
)

@Entity(
    tableName = "students",
    indices = [Index(value = ["schoolId"]), Index(value = ["schoolId", "admissionNo"], unique = true)]
)
data class StudentEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val admissionNo: String,
    val fullName: String,
    val className: String,
    val section: String,
    val rollNo: Int,
    val guardianName: String,
    val guardianPhone: String,
    val parentEmail: String = "",
    val studentEmail: String = "",
    val status: String = "Active",
    val createdAt: Long = System.currentTimeMillis(),
    // v2 Profile, Academic Records & TC fields
    val photoUri: String = "",
    val academicSession: String = "2026-2027",
    val previousSchool: String = "",
    val previousPercentage: Double = 0.0,
    val tcIssued: Boolean = false,
    val tcNumber: String = "",
    val tcIssuedAt: Long = 0L
)

@Entity(
    tableName = "staff",
    indices = [Index(value = ["schoolId"]), Index(value = ["schoolId", "employeeCode"], unique = true)]
)
data class StaffEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val employeeCode: String,
    val fullName: String,
    val roleTitle: String,
    val department: String,
    val subject: String,
    val email: String,
    val phone: String,
    val monthlySalary: Double,
    val status: String = "Active",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance",
    indices = [Index(value = ["schoolId", "dateIso"]), Index(value = ["schoolId", "studentId", "dateIso"], unique = true)]
)
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val studentId: String,
    val studentName: String,
    val className: String,
    val dateIso: String,
    val status: AttendanceStatus,
    val markedBy: String,
    val remarks: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "fee_invoices",
    indices = [Index(value = ["schoolId"]), Index(value = ["schoolId", "studentId"])]
)
data class FeeInvoiceEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val studentId: String,
    val studentName: String,
    val className: String,
    val title: String,
    val category: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val dueDateIso: String,
    val status: FeeStatus,
    val receiptNumber: String = "",
    val paymentMethod: PaymentMethod? = null,
    val paidAt: Long? = null,
    val collectedBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    // v2 Billing Cycle & Reminder fields
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val lastReminderSentAt: Long = 0L,
    val reminderCount: Int = 0
)

@Entity(
    tableName = "exam_results",
    indices = [Index(value = ["schoolId"]), Index(value = ["schoolId", "studentId"])]
)
data class ExamResultEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val examName: String,
    val studentId: String,
    val studentName: String,
    val className: String,
    val subject: String,
    val marksObtained: Int,
    val maxMarks: Int,
    val grade: String,
    val remarks: String = "",
    val publishedBy: String,
    val publishedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "timetable",
    indices = [Index(value = ["schoolId", "className"])]
)
data class TimetableEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val className: String,
    val dayOfWeek: String,
    val periodNumber: Int,
    val startTime: String,
    val endTime: String,
    val subject: String,
    val teacherName: String,
    val roomNumber: String
)

@Entity(
    tableName = "homework",
    indices = [Index(value = ["schoolId", "className"])]
)
data class HomeworkEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val className: String,
    val subject: String,
    val title: String,
    val description: String,
    val dueDateIso: String,
    val assignedBy: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    // v2 Online Submission fields
    val submissionText: String = "",
    val submissionStatus: HomeworkSubmissionStatus = HomeworkSubmissionStatus.ASSIGNED,
    val submittedAt: Long = 0L,
    val teacherFeedback: String = ""
)

@Entity(
    tableName = "notices",
    indices = [Index(value = ["schoolId"])]
)
data class NoticeEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val title: String,
    val body: String,
    val audience: NoticeAudience,
    val priority: NoticePriority,
    val authorName: String,
    val authorRole: String,
    val createdAt: Long = System.currentTimeMillis()
)

// ==================== NEW v2 ENTITIES ====================

@Entity(tableName = "school_classes", indices = [Index(value = ["schoolId"])])
data class SchoolClassEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val className: String,
    val section: String,
    val classTeacherName: String,
    val capacity: Int = 40
)

@Entity(tableName = "subjects", indices = [Index(value = ["schoolId"])])
data class SubjectEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val code: String,
    val name: String,
    val className: String,
    val teacherName: String
)

@Entity(tableName = "academic_sessions", indices = [Index(value = ["schoolId"])])
data class AcademicSessionEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val sessionName: String,
    val startDateIso: String,
    val endDateIso: String,
    val isCurrent: Boolean = false
)

@Entity(tableName = "school_events", indices = [Index(value = ["schoolId"])])
data class SchoolEventEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val title: String,
    val eventDateIso: String,
    val category: String,
    val description: String
)

@Entity(
    tableName = "staff_attendance",
    indices = [Index(value = ["schoolId", "dateIso"]), Index(value = ["schoolId", "staffId", "dateIso"], unique = true)]
)
data class StaffAttendanceEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val staffId: String,
    val staffName: String,
    val dateIso: String,
    val status: AttendanceStatus,
    val checkInTime: String,
    val markedBy: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "attendance_audit", indices = [Index(value = ["schoolId", "dateIso"])])
data class AttendanceAuditEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val studentId: String,
    val studentName: String,
    val dateIso: String,
    val oldStatus: String,
    val newStatus: String,
    val changedBy: String,
    val reason: String,
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance_submissions",
    indices = [Index(value = ["schoolId", "className", "dateIso"], unique = true)]
)
data class AttendanceSubmissionEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val className: String,
    val dateIso: String,
    val totalStudents: Int,
    val presentCount: Int,
    val absentCount: Int,
    val presentNames: String,
    val absentNames: String,
    val submittedBy: String,
    val submittedAt: Long = System.currentTimeMillis(),
    val isFinalized: Boolean = true
)

@Entity(tableName = "fee_structures", indices = [Index(value = ["schoolId"])])
data class FeeStructureEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val className: String,
    val feeTitle: String,
    val category: String,
    val amount: Double,
    val billingCycle: BillingCycle
)

@Entity(tableName = "email_logs", indices = [Index(value = ["schoolId"])])
data class EmailDeliveryLogEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val recipientEmail: String,
    val subject: String,
    val bodyPreview: String,
    val templateType: String,
    val provider: String,
    val status: String, // SENT, FAILED, CONFIG_REQUIRED
    val errorMessage: String = "",
    val sentAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sms_logs", indices = [Index(value = ["schoolId"])])
data class SmsDeliveryLogEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val recipientPhone: String,
    val message: String,
    val provider: String,
    val status: String,
    val errorMessage: String = "",
    val sentAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "in_app_notifications", indices = [Index(value = ["schoolId"])])
data class InAppNotificationEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val userId: String, // "" or "ALL_STAFF" or specific userId
    val title: String,
    val body: String,
    val category: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs", indices = [Index(value = ["schoolId"])])
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val userId: String,
    val userEmail: String,
    val role: String,
    val action: String,
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "sport_athletes", indices = [Index(value = ["schoolId"])])
data class SportAthleteEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val studentId: String,
    val athleteName: String,
    val sport: SportType,
    val age: Int,
    val weightKg: Double,
    val gender: String,
    val ageCategory: String,
    val weightCategory: String,
    val teamName: String,
    val coachName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sport_competitions", indices = [Index(value = ["schoolId"])])
data class SportCompetitionEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val title: String,
    val sport: SportType,
    val ageCategory: String,
    val weightCategory: String,
    val venue: String,
    val eventDateIso: String,
    val refereeName: String,
    val status: String = "Scheduled",
    val bracketSummary: String = ""
)

@Entity(tableName = "sport_matches", indices = [Index(value = ["schoolId", "competitionId"])])
data class SportMatchEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val competitionId: String,
    val roundName: String,
    val participantA: String,
    val participantB: String,
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val winnerName: String = "",
    val matchTime: String,
    val refereeName: String,
    val status: String = "Scheduled"
)

@Entity(tableName = "sport_medals", indices = [Index(value = ["schoolId"])])
data class SportMedalEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val competitionId: String,
    val competitionTitle: String,
    val athleteId: String,
    val athleteName: String,
    val sport: SportType,
    val medalType: MedalType,
    val awardedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "feature_flags", indices = [Index(value = ["schoolId", "featureKey"], unique = true)])
data class FeatureFlagEntity(
    @PrimaryKey val id: String,
    val schoolId: String, // "PLATFORM" or specific schoolId
    val featureKey: String,
    val featureTitle: String,
    val description: String,
    val isEnabled: Boolean = true,
    val updatedBy: String = "Super Admin",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_update_history")
data class AppUpdateHistoryEntity(
    @PrimaryKey val id: String,
    val versionCode: Int,
    val versionName: String,
    val schemaVersion: Int,
    val notes: String,
    val compatibilityStatus: String,
    val backupCreated: Boolean = true,
    val appliedAt: Long = System.currentTimeMillis()
)
