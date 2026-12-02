package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.domain.model.AccountActivationStatus
import com.example.domain.model.HomeworkSubmissionStatus
import com.example.domain.model.SchoolStatus
import com.example.domain.model.SubscriptionPlan
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {
    @Query("SELECT * FROM schools ORDER BY createdAt DESC")
    fun observeAllSchools(): Flow<List<SchoolEntity>>

    @Query("SELECT * FROM schools WHERE id = :schoolId LIMIT 1")
    fun observeSchoolById(schoolId: String): Flow<SchoolEntity?>

    @Query("SELECT * FROM schools WHERE UPPER(schoolCode) = UPPER(:code) LIMIT 1")
    suspend fun getSchoolByCode(code: String): SchoolEntity?

    @Query("SELECT * FROM schools WHERE id = :id LIMIT 1")
    suspend fun getSchoolById(id: String): SchoolEntity?

    @Query("SELECT COUNT(*) FROM schools")
    suspend fun getSchoolCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchool(school: SchoolEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchools(schools: List<SchoolEntity>)

    @Query("UPDATE schools SET status = :status WHERE id = :schoolId")
    suspend fun updateSchoolStatus(schoolId: String, status: SchoolStatus)

    @Query("UPDATE schools SET subscriptionPlan = :plan, subscriptionExpiry = :expiry, maxStudents = :maxStudents WHERE id = :schoolId")
    suspend fun updateSubscription(schoolId: String, plan: SubscriptionPlan, expiry: String, maxStudents: Int)

    @Update
    suspend fun updateSchool(school: SchoolEntity)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE schoolId = :schoolId ORDER BY role ASC, fullName ASC")
    fun observeUsersForSchool(schoolId: String): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE (LOWER(email) = LOWER(:identifier) OR UPPER(loginId) = UPPER(:identifier)) AND UPPER(schoolCode) = UPPER(:schoolCode) LIMIT 1")
    suspend fun getUserByIdentifierAndCode(identifier: String, schoolCode: String): UserEntity?

    @Query("SELECT * FROM users WHERE activationToken = :token AND UPPER(schoolCode) = UPPER(:schoolCode) LIMIT 1")
    suspend fun getUserByActivationToken(token: String, schoolCode: String): UserEntity?

    @Query("SELECT * FROM users WHERE passwordResetToken = :token AND UPPER(schoolCode) = UPPER(:schoolCode) LIMIT 1")
    suspend fun getUserByResetToken(token: String, schoolCode: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Query("UPDATE users SET isActive = :isActive WHERE id = :userId")
    suspend fun updateUserActive(userId: String, isActive: Boolean)

    @Query("UPDATE users SET passwordHash = :hash, passwordSalt = :salt, activationStatus = :status, activationToken = '', passwordResetToken = '' WHERE id = :userId")
    suspend fun activateOrResetPassword(userId: String, hash: String, salt: String, status: AccountActivationStatus)

    @Query("UPDATE users SET passwordResetToken = :token WHERE id = :userId")
    suspend fun setPasswordResetToken(userId: String, token: String)
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students WHERE schoolId = :schoolId ORDER BY className ASC, rollNo ASC")
    fun observeStudentsForSchool(schoolId: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY createdAt DESC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE schoolId = :schoolId")
    suspend fun getStudentsListForSchool(schoolId: String): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("UPDATE students SET className = :newClass, academicSession = :newSession WHERE id = :studentId AND schoolId = :schoolId")
    suspend fun promoteStudent(studentId: String, schoolId: String, newClass: String, newSession: String)

    @Query("UPDATE students SET photoUri = :uri WHERE id = :studentId AND schoolId = :schoolId")
    suspend fun updateStudentPhoto(studentId: String, schoolId: String, uri: String)

    @Query("UPDATE students SET tcIssued = 1, tcNumber = :tcNumber, tcIssuedAt = :issuedAt, status = 'Transferred' WHERE id = :studentId AND schoolId = :schoolId")
    suspend fun issueTransferCertificate(studentId: String, schoolId: String, tcNumber: String, issuedAt: Long)

    @Query("DELETE FROM students WHERE id = :studentId AND schoolId = :schoolId")
    suspend fun deleteStudent(studentId: String, schoolId: String)
}

@Dao
interface StaffDao {
    @Query("SELECT * FROM staff WHERE schoolId = :schoolId ORDER BY fullName ASC")
    fun observeStaffForSchool(schoolId: String): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff ORDER BY createdAt DESC")
    fun observeAllStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff WHERE schoolId = :schoolId")
    suspend fun getStaffListForSchool(schoolId: String): List<StaffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffList(staffList: List<StaffEntity>)

    @Query("DELETE FROM staff WHERE id = :staffId AND schoolId = :schoolId")
    suspend fun deleteStaff(staffId: String, schoolId: String)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance WHERE schoolId = :schoolId ORDER BY dateIso DESC, studentName ASC")
    fun observeAttendanceForSchool(schoolId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE schoolId = :schoolId AND dateIso = :dateIso AND className = :className")
    suspend fun getAttendanceForClassDate(schoolId: String, className: String, dateIso: String): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceList(records: List<AttendanceEntity>)

    @Query("SELECT * FROM staff_attendance WHERE schoolId = :schoolId ORDER BY dateIso DESC, staffName ASC")
    fun observeStaffAttendanceForSchool(schoolId: String): Flow<List<StaffAttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffAttendance(record: StaffAttendanceEntity)

    @Query("SELECT * FROM attendance_audit WHERE schoolId = :schoolId ORDER BY changedAt DESC")
    fun observeAttendanceAuditForSchool(schoolId: String): Flow<List<AttendanceAuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceAudit(audit: AttendanceAuditEntity)

    @Query("SELECT * FROM attendance_submissions WHERE schoolId = :schoolId ORDER BY submittedAt DESC")
    fun observeSubmissionsForSchool(schoolId: String): Flow<List<AttendanceSubmissionEntity>>

    @Query("SELECT * FROM attendance_submissions WHERE schoolId = :schoolId AND className = :className AND dateIso = :dateIso LIMIT 1")
    suspend fun getSubmission(schoolId: String, className: String, dateIso: String): AttendanceSubmissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmission(submission: AttendanceSubmissionEntity)
}

@Dao
interface FeeDao {
    @Query("SELECT * FROM fee_invoices WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeInvoicesForSchool(schoolId: String): Flow<List<FeeInvoiceEntity>>

    @Query("SELECT * FROM fee_invoices ORDER BY createdAt DESC")
    fun observeAllInvoices(): Flow<List<FeeInvoiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: FeeInvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<FeeInvoiceEntity>)

    @Update
    suspend fun updateInvoice(invoice: FeeInvoiceEntity)

    @Query("SELECT * FROM fee_structures WHERE schoolId = :schoolId ORDER BY className ASC")
    fun observeFeeStructuresForSchool(schoolId: String): Flow<List<FeeStructureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeStructure(structure: FeeStructureEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeStructures(structures: List<FeeStructureEntity>)

    @Query("DELETE FROM fee_structures WHERE id = :id AND schoolId = :schoolId")
    suspend fun deleteFeeStructure(id: String, schoolId: String)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exam_results WHERE schoolId = :schoolId ORDER BY publishedAt DESC")
    fun observeResultsForSchool(schoolId: String): Flow<List<ExamResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: ExamResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResults(results: List<ExamResultEntity>)
}

@Dao
interface TimetableDao {
    @Query("SELECT * FROM timetable WHERE schoolId = :schoolId ORDER BY dayOfWeek ASC, periodNumber ASC")
    fun observeTimetableForSchool(schoolId: String): Flow<List<TimetableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlot(slot: TimetableEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlots(slots: List<TimetableEntity>)

    @Query("DELETE FROM timetable WHERE id = :slotId AND schoolId = :schoolId")
    suspend fun deleteSlot(slotId: String, schoolId: String)
}

@Dao
interface HomeworkDao {
    @Query("SELECT * FROM homework WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeHomeworkForSchool(schoolId: String): Flow<List<HomeworkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomework(homework: HomeworkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeworkList(list: List<HomeworkEntity>)

    @Query("UPDATE homework SET isCompleted = :completed WHERE id = :homeworkId AND schoolId = :schoolId")
    suspend fun updateHomeworkCompleted(homeworkId: String, schoolId: String, completed: Boolean)

    @Query("UPDATE homework SET submissionText = :text, submissionStatus = :status, submittedAt = :submittedAt, isCompleted = 1 WHERE id = :homeworkId AND schoolId = :schoolId")
    suspend fun submitHomeworkOnline(homeworkId: String, schoolId: String, text: String, status: HomeworkSubmissionStatus, submittedAt: Long)
}

@Dao
interface NoticeDao {
    @Query("SELECT * FROM notices WHERE schoolId = :schoolId OR schoolId = 'PLATFORM' ORDER BY createdAt DESC")
    fun observeNoticesForSchool(schoolId: String): Flow<List<NoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotice(notice: NoticeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotices(notices: List<NoticeEntity>)

    @Query("DELETE FROM notices WHERE id = :noticeId")
    suspend fun deleteNotice(noticeId: String)
}

@Dao
interface AcademicSetupDao {
    @Query("SELECT * FROM school_classes WHERE schoolId = :schoolId ORDER BY className ASC, section ASC")
    fun observeClassesForSchool(schoolId: String): Flow<List<SchoolClassEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(cls: SchoolClassEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClasses(classes: List<SchoolClassEntity>)

    @Query("DELETE FROM school_classes WHERE id = :id AND schoolId = :schoolId")
    suspend fun deleteClass(id: String, schoolId: String)

    @Query("SELECT * FROM subjects WHERE schoolId = :schoolId ORDER BY className ASC, name ASC")
    fun observeSubjectsForSchool(schoolId: String): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Query("DELETE FROM subjects WHERE id = :id AND schoolId = :schoolId")
    suspend fun deleteSubject(id: String, schoolId: String)

    @Query("SELECT * FROM academic_sessions WHERE schoolId = :schoolId ORDER BY startDateIso DESC")
    fun observeSessionsForSchool(schoolId: String): Flow<List<AcademicSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AcademicSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<AcademicSessionEntity>)

    @Query("UPDATE academic_sessions SET isCurrent = (id = :sessionId) WHERE schoolId = :schoolId")
    suspend fun setCurrentSession(schoolId: String, sessionId: String)

    @Query("SELECT * FROM school_events WHERE schoolId = :schoolId ORDER BY eventDateIso ASC")
    fun observeEventsForSchool(schoolId: String): Flow<List<SchoolEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: SchoolEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<SchoolEventEntity>)

    @Query("DELETE FROM school_events WHERE id = :id AND schoolId = :schoolId")
    suspend fun deleteEvent(id: String, schoolId: String)
}

@Dao
interface CommunicationAndAuditDao {
    @Query("SELECT * FROM email_logs WHERE schoolId = :schoolId OR :schoolId = 'PLATFORM' ORDER BY sentAt DESC")
    fun observeEmailLogs(schoolId: String): Flow<List<EmailDeliveryLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmailLog(log: EmailDeliveryLogEntity)

    @Query("SELECT * FROM sms_logs WHERE schoolId = :schoolId OR :schoolId = 'PLATFORM' ORDER BY sentAt DESC")
    fun observeSmsLogs(schoolId: String): Flow<List<SmsDeliveryLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsLog(log: SmsDeliveryLogEntity)

    @Query("SELECT * FROM in_app_notifications WHERE (schoolId = :schoolId OR schoolId = 'PLATFORM') AND (userId = '' OR userId = :userId OR userId = 'ALL_STAFF') ORDER BY createdAt DESC")
    fun observeNotifications(schoolId: String, userId: String): Flow<List<InAppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: InAppNotificationEntity)

    @Query("UPDATE in_app_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("SELECT * FROM audit_logs WHERE schoolId = :schoolId OR :schoolId = 'PLATFORM' ORDER BY timestamp DESC LIMIT 150")
    fun observeAuditLogs(schoolId: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)
}

@Dao
interface SportsDao {
    @Query("SELECT * FROM sport_athletes WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeAthletesForSchool(schoolId: String): Flow<List<SportAthleteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAthlete(athlete: SportAthleteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAthletes(athletes: List<SportAthleteEntity>)

    @Query("SELECT * FROM sport_competitions WHERE schoolId = :schoolId ORDER BY eventDateIso DESC")
    fun observeCompetitionsForSchool(schoolId: String): Flow<List<SportCompetitionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompetition(competition: SportCompetitionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompetitions(competitions: List<SportCompetitionEntity>)

    @Query("SELECT * FROM sport_matches WHERE schoolId = :schoolId ORDER BY roundName ASC")
    fun observeMatchesForSchool(schoolId: String): Flow<List<SportMatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: SportMatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatches(matches: List<SportMatchEntity>)

    @Update
    suspend fun updateMatch(match: SportMatchEntity)

    @Query("SELECT * FROM sport_medals WHERE schoolId = :schoolId ORDER BY awardedAt DESC")
    fun observeMedalsForSchool(schoolId: String): Flow<List<SportMedalEntity>>

    @Query("SELECT * FROM sport_medals ORDER BY awardedAt DESC")
    fun observeAllMedals(): Flow<List<SportMedalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedal(medal: SportMedalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedals(medals: List<SportMedalEntity>)
}

@Dao
interface PlatformOpsDao {
    @Query("SELECT * FROM feature_flags WHERE schoolId = :schoolId OR schoolId = 'PLATFORM' ORDER BY featureTitle ASC")
    fun observeFeatureFlags(schoolId: String): Flow<List<FeatureFlagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeatureFlags(flags: List<FeatureFlagEntity>)

    @Query("UPDATE feature_flags SET isEnabled = :enabled, updatedBy = :updatedBy, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFeatureFlag(id: String, enabled: Boolean, updatedBy: String, updatedAt: Long)

    @Query("SELECT * FROM app_update_history ORDER BY appliedAt DESC")
    fun observeUpdateHistory(): Flow<List<AppUpdateHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdateHistory(history: AppUpdateHistoryEntity)
}
