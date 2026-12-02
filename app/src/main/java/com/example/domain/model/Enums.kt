package com.example.domain.model

enum class UserRole(val displayName: String, val badgeCode: String) {
    SUPER_ADMIN("Super Admin", "PLATFORM"),
    SCHOOL_ADMIN("School Admin", "ADMIN"),
    PRINCIPAL("Principal", "PRINCIPAL"),
    TEACHER("Teacher", "TEACHER"),
    ACCOUNTANT("Accountant", "FINANCE"),
    STUDENT("Student", "STUDENT"),
    PARENT("Parent", "PARENT");

    val isManagement: Boolean
        get() = this == SUPER_ADMIN || this == SCHOOL_ADMIN || this == PRINCIPAL

    val canManageUsers: Boolean
        get() = this == SUPER_ADMIN || this == SCHOOL_ADMIN

    val canMarkAttendance: Boolean
        get() = this == SCHOOL_ADMIN || this == PRINCIPAL || this == TEACHER

    val canManageFees: Boolean
        get() = this == SCHOOL_ADMIN || this == PRINCIPAL || this == ACCOUNTANT

    val canManageExams: Boolean
        get() = this == SCHOOL_ADMIN || this == PRINCIPAL || this == TEACHER

    val canManageSports: Boolean
        get() = this == SUPER_ADMIN || this == SCHOOL_ADMIN || this == PRINCIPAL || this == TEACHER

    val canPostNotices: Boolean
        get() = this == SUPER_ADMIN || this == SCHOOL_ADMIN || this == PRINCIPAL || this == TEACHER
}

enum class SchoolStatus(val label: String) {
    ACTIVE("Active"),
    TRIAL("Trial"),
    SUSPENDED("Suspended"),
    DEACTIVATED("Deactivated")
}

enum class SubscriptionPlan(val label: String, val maxStudents: Int, val monthlyPrice: Double) {
    STARTER("Starter", 250, 2999.0),
    PRO("Pro SaaS", 1500, 7999.0),
    ENTERPRISE("Enterprise", 10000, 19999.0)
}

enum class AccountActivationStatus(val label: String) {
    ACTIVE("Active"),
    PENDING_ACTIVATION("Pending Activation")
}

enum class AttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    LATE("Late", "L"),
    EXCUSED("Excused", "E")
}

enum class FeeStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partial"),
    PENDING("Pending"),
    OVERDUE("Overdue")
}

enum class BillingCycle(val label: String) {
    MONTHLY("Monthly"),
    ANNUAL("Annual"),
    ONE_TIME("One-Time")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CARD("Card"),
    BANK_TRANSFER("Bank Transfer"),
    CASH("Cash")
}

enum class NoticeAudience(val label: String) {
    ALL("All Members"),
    STAFF("Staff & Teachers"),
    PARENTS_STUDENTS("Parents & Students"),
    GLOBAL_SCHOOLS("All Schools")
}

enum class NoticePriority(val label: String) {
    NORMAL("Normal"),
    IMPORTANT("Important"),
    URGENT("Urgent")
}

enum class HomeworkSubmissionStatus(val label: String) {
    ASSIGNED("Assigned"),
    SUBMITTED("Submitted"),
    GRADED("Graded")
}

enum class SportType(val label: String) {
    KARATE("Karate"),
    TAEKWONDO("Taekwondo"),
    KHO_KHO("Kho-Kho"),
    FOOTBALL("Football"),
    CRICKET("Cricket"),
    ATHLETICS("Athletics"),
    BADMINTON("Badminton"),
    BASKETBALL("Basketball")
}

enum class MedalType(val label: String, val points: Int) {
    GOLD("Gold", 5),
    SILVER("Silver", 3),
    BRONZE("Bronze", 2),
    PARTICIPATION("Participation", 1)
}
