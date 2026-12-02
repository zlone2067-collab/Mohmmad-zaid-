package com.example.data.local

import androidx.room.TypeConverter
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

class EduSphereConverters {
    @TypeConverter fun fromUserRole(value: UserRole): String = value.name
    @TypeConverter fun toUserRole(value: String): UserRole =
        enumValues<UserRole>().firstOrNull { it.name == value } ?: UserRole.STUDENT

    @TypeConverter fun fromSchoolStatus(value: SchoolStatus): String = value.name
    @TypeConverter fun toSchoolStatus(value: String): SchoolStatus =
        enumValues<SchoolStatus>().firstOrNull { it.name == value } ?: SchoolStatus.ACTIVE

    @TypeConverter fun fromSubscriptionPlan(value: SubscriptionPlan): String = value.name
    @TypeConverter fun toSubscriptionPlan(value: String): SubscriptionPlan =
        enumValues<SubscriptionPlan>().firstOrNull { it.name == value } ?: SubscriptionPlan.PRO

    @TypeConverter fun fromActivationStatus(value: AccountActivationStatus): String = value.name
    @TypeConverter fun toActivationStatus(value: String): AccountActivationStatus =
        enumValues<AccountActivationStatus>().firstOrNull { it.name == value } ?: AccountActivationStatus.ACTIVE

    @TypeConverter fun fromAttendanceStatus(value: AttendanceStatus): String = value.name
    @TypeConverter fun toAttendanceStatus(value: String): AttendanceStatus =
        enumValues<AttendanceStatus>().firstOrNull { it.name == value } ?: AttendanceStatus.PRESENT

    @TypeConverter fun fromFeeStatus(value: FeeStatus): String = value.name
    @TypeConverter fun toFeeStatus(value: String): FeeStatus =
        enumValues<FeeStatus>().firstOrNull { it.name == value } ?: FeeStatus.PENDING

    @TypeConverter fun fromBillingCycle(value: BillingCycle): String = value.name
    @TypeConverter fun toBillingCycle(value: String): BillingCycle =
        enumValues<BillingCycle>().firstOrNull { it.name == value } ?: BillingCycle.MONTHLY

    @TypeConverter fun fromPaymentMethod(value: PaymentMethod?): String? = value?.name
    @TypeConverter fun toPaymentMethod(value: String?): PaymentMethod? =
        value?.let { raw -> enumValues<PaymentMethod>().firstOrNull { it.name == raw } }

    @TypeConverter fun fromNoticeAudience(value: NoticeAudience): String = value.name
    @TypeConverter fun toNoticeAudience(value: String): NoticeAudience =
        enumValues<NoticeAudience>().firstOrNull { it.name == value } ?: NoticeAudience.ALL

    @TypeConverter fun fromNoticePriority(value: NoticePriority): String = value.name
    @TypeConverter fun toNoticePriority(value: String): NoticePriority =
        enumValues<NoticePriority>().firstOrNull { it.name == value } ?: NoticePriority.NORMAL

    @TypeConverter fun fromHomeworkSubmissionStatus(value: HomeworkSubmissionStatus): String = value.name
    @TypeConverter fun toHomeworkSubmissionStatus(value: String): HomeworkSubmissionStatus =
        enumValues<HomeworkSubmissionStatus>().firstOrNull { it.name == value } ?: HomeworkSubmissionStatus.ASSIGNED

    @TypeConverter fun fromSportType(value: SportType): String = value.name
    @TypeConverter fun toSportType(value: String): SportType =
        enumValues<SportType>().firstOrNull { it.name == value } ?: SportType.CRICKET

    @TypeConverter fun fromMedalType(value: MedalType): String = value.name
    @TypeConverter fun toMedalType(value: String): MedalType =
        enumValues<MedalType>().firstOrNull { it.name == value } ?: MedalType.PARTICIPATION
}
