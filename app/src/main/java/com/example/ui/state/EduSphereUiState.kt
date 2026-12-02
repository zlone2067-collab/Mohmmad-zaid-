package com.example.ui.state

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.AcademicSessionEntity
import com.example.data.local.AppUpdateHistoryEntity
import com.example.data.local.AttendanceAuditEntity
import com.example.data.local.AttendanceEntity
import com.example.data.local.AttendanceSubmissionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.EmailDeliveryLogEntity
import com.example.data.local.ExamResultEntity
import com.example.data.local.FeatureFlagEntity
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.FeeStructureEntity
import com.example.data.local.HomeworkEntity
import com.example.data.local.InAppNotificationEntity
import com.example.data.local.NoticeEntity
import com.example.data.local.SchoolClassEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.SchoolEventEntity
import com.example.data.local.SmsDeliveryLogEntity
import com.example.data.local.SportAthleteEntity
import com.example.data.local.SportCompetitionEntity
import com.example.data.local.SportMatchEntity
import com.example.data.local.SportMedalEntity
import com.example.data.local.StaffAttendanceEntity
import com.example.data.local.StaffEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimetableEntity
import com.example.data.local.UserEntity
import com.example.data.security.IntegrationConfig
import com.example.domain.model.UserRole

enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    SCHOOLS("Schools", Icons.Rounded.Domain, Icons.Outlined.Domain),
    DIRECTORY("Directory", Icons.Rounded.Badge, Icons.Outlined.Badge),
    ATTENDANCE("Attendance", Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    FEES("Fees", Icons.Rounded.Payments, Icons.Outlined.Payments),
    EXAMS("Exams", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    SPORTS("Sports", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    TIMETABLE("Schedule", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    NOTICES("Notices", Icons.Rounded.Campaign, Icons.Outlined.Campaign),
    REPORTS("Reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings);

    companion object {
        fun primaryTabsForRole(role: UserRole): List<AppDestination> = when (role) {
            UserRole.SUPER_ADMIN -> listOf(DASHBOARD, SCHOOLS, REPORTS, NOTICES, SETTINGS)
            UserRole.SCHOOL_ADMIN -> listOf(DASHBOARD, DIRECTORY, ATTENDANCE, FEES, SETTINGS)
            UserRole.PRINCIPAL -> listOf(DASHBOARD, DIRECTORY, ATTENDANCE, SPORTS, REPORTS)
            UserRole.TEACHER -> listOf(DASHBOARD, ATTENDANCE, EXAMS, TIMETABLE, SPORTS)
            UserRole.ACCOUNTANT -> listOf(DASHBOARD, FEES, REPORTS, NOTICES, SETTINGS)
            UserRole.STUDENT, UserRole.PARENT -> listOf(DASHBOARD, ATTENDANCE, EXAMS, FEES, SPORTS)
        }

        fun allModulesForRole(role: UserRole): List<AppDestination> = when (role) {
            UserRole.SUPER_ADMIN -> entries.toList()
            UserRole.SCHOOL_ADMIN, UserRole.PRINCIPAL -> entries.filter { it != SCHOOLS }
            UserRole.TEACHER -> listOf(DASHBOARD, ATTENDANCE, EXAMS, TIMETABLE, SPORTS, NOTICES, REPORTS, SETTINGS)
            UserRole.ACCOUNTANT -> listOf(DASHBOARD, FEES, DIRECTORY, NOTICES, REPORTS, SETTINGS)
            UserRole.STUDENT, UserRole.PARENT -> listOf(DASHBOARD, ATTENDANCE, EXAMS, FEES, SPORTS, TIMETABLE, NOTICES, SETTINGS)
        }
    }
}

data class EduSphereDashboardData(
    val isReady: Boolean = false,
    val currentUser: UserEntity? = null,
    val activeSchool: SchoolEntity? = null,
    val allSchools: List<SchoolEntity> = emptyList(),
    val schoolUsers: List<UserEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val staff: List<StaffEntity> = emptyList(),
    val classes: List<SchoolClassEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val sessions: List<AcademicSessionEntity> = emptyList(),
    val events: List<SchoolEventEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val staffAttendance: List<StaffAttendanceEntity> = emptyList(),
    val attendanceAudits: List<AttendanceAuditEntity> = emptyList(),
    val attendanceSubmissions: List<AttendanceSubmissionEntity> = emptyList(),
    val feeStructures: List<FeeStructureEntity> = emptyList(),
    val invoices: List<FeeInvoiceEntity> = emptyList(),
    val examResults: List<ExamResultEntity> = emptyList(),
    val timetable: List<TimetableEntity> = emptyList(),
    val homework: List<HomeworkEntity> = emptyList(),
    val notices: List<NoticeEntity> = emptyList(),
    val emailLogs: List<EmailDeliveryLogEntity> = emptyList(),
    val smsLogs: List<SmsDeliveryLogEntity> = emptyList(),
    val notifications: List<InAppNotificationEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val athletes: List<SportAthleteEntity> = emptyList(),
    val competitions: List<SportCompetitionEntity> = emptyList(),
    val sportMatches: List<SportMatchEntity> = emptyList(),
    val medals: List<SportMedalEntity> = emptyList(),
    val allPlatformMedals: List<SportMedalEntity> = emptyList(),
    val featureFlags: List<FeatureFlagEntity> = emptyList(),
    val updateHistory: List<AppUpdateHistoryEntity> = emptyList(),
    val platformStudentsCount: Int = 0,
    val platformStaffCount: Int = 0,
    val platformCollectedRevenue: Double = 0.0,
    val platformPendingRevenue: Double = 0.0,
    val darkModeEnabled: Boolean = false,
    val preferredLanguageCode: String = "en",
    val apiBaseUrl: String = "",
    val lastSyncedAt: Long = 0L,
    val sessionToken: String = "",
    val integrationConfig: IntegrationConfig = IntegrationConfig()
)
