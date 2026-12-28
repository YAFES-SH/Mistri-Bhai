package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Carpenter
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.localization.AppLanguage
import com.example.ui.theme.TradeAc
import com.example.ui.theme.TradeCarpenter
import com.example.ui.theme.TradeCleaner
import com.example.ui.theme.TradeElectric
import com.example.ui.theme.TradeGas
import com.example.ui.theme.TradeLock
import com.example.ui.theme.TradePainter
import com.example.ui.theme.TradePlumber
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class WorkerStatus(val value: String) {
    PENDING("pending"),
    APPROVED("approved"),
    SUSPENDED("suspended");

    companion object {
        fun fromValue(raw: String?): WorkerStatus =
            entries.firstOrNull { it.value == raw } ?: PENDING
    }
}

enum class SortOption {
    RATING, EXPERIENCE, NEWEST
}

enum class ReportReason(val value: String, val bn: String, val en: String) {
    FAKE_INFO("fake_info", "ভুল বা ভুয়া তথ্য", "Fake or misleading info"),
    WRONG_NUMBER("wrong_number", "ভুল মোবাইল নম্বর", "Wrong phone number"),
    OVERCHARGE("overcharge", "অতিরিক্ত চার্জ দাবি", "Overcharging"),
    MISBEHAVIOR("misbehavior", "খারাপ ব্যবহার", "Misbehavior"),
    OTHER("other", "অন্যান্য সমস্যা", "Other issue");

    fun label(language: AppLanguage): String = if (language == AppLanguage.BN) bn else en
}

enum class FeedbackType(val value: String) {
    BUG("bug"),
    FEATURE("feature");

    companion object {
        fun fromValue(raw: String?): FeedbackType =
            entries.firstOrNull { it.value == raw } ?: BUG
    }
}

enum class FeedbackStatus(val value: String) {
    OPEN("open"),
    REVIEWED("reviewed"),
    RESOLVED("resolved");

    companion object {
        fun fromValue(raw: String?): FeedbackStatus =
            entries.firstOrNull { it.value == raw } ?: OPEN
    }
}

enum class NotificationType(val value: String) {
    WORKER_APPROVED("worker_approved"),
    WORKER_SUSPENDED("worker_suspended"),
    NEW_REVIEW("new_review"),
    FEEDBACK_RESOLVED("feedback_resolved");

    companion object {
        fun fromValue(raw: String?): NotificationType =
            entries.firstOrNull { it.value == raw } ?: WORKER_APPROVED
    }
}

data class CategoryInfo(
    val id: String,
    val bn: String,
    val en: String,
    val icon: ImageVector,
    val accent: Color
) {
    fun label(language: AppLanguage): String = if (language == AppLanguage.BN) bn else en
}

object MistriCatalog {
    const val ADMIN_EMAIL = "mdyafes09@gmail.com"

    val categories: List<CategoryInfo> = listOf(
        CategoryInfo("electrician", "ইলেকট্রিশিয়ান", "Electrician", Icons.Rounded.Bolt, TradeElectric),
        CategoryInfo("plumber", "প্লাম্বার", "Plumber", Icons.Rounded.Plumbing, TradePlumber),
        CategoryInfo("carpenter", "কাঠমিস্ত্রি", "Carpenter", Icons.Rounded.Carpenter, TradeCarpenter),
        CategoryInfo("ac_fridge", "এসি ও ফ্রিজ", "AC & Fridge", Icons.Rounded.AcUnit, TradeAc),
        CategoryInfo("painter", "রংমিস্ত্রি", "Painter", Icons.Rounded.FormatPaint, TradePainter),
        CategoryInfo("cleaner", "ক্লিনার", "Cleaner", Icons.Rounded.CleaningServices, TradeCleaner),
        CategoryInfo("gas_stove", "গ্যাস ও চুলা", "Gas Stove", Icons.Rounded.LocalFireDepartment, TradeGas),
        CategoryInfo("locksmith", "তালা-চাবি", "Locksmith", Icons.Rounded.Key, TradeLock)
    )

    val areas: List<AreaInfo> get() = BangladeshLocations.allAreas

    fun categoryById(id: String): CategoryInfo =
        categories.firstOrNull { it.id == id } ?: categories.first()

    fun areaById(id: String): AreaInfo = BangladeshLocations.byId(id)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val language: String = "bn",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkerProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val categoryId: String = "electrician",
    val areaId: String = "dhaka_mirpur",
    val phone: String = "",
    val whatsapp: String? = null,
    val experienceYears: Long = 0L,
    val rateText: String = "",
    val bio: String = "",
    val availableToday: Boolean = true,
    val hasPhoto: Boolean = false,
    val status: String = WorkerStatus.PENDING.value,
    val avgRating: Double = 0.0,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val workerStatus: WorkerStatus get() = WorkerStatus.fromValue(status)
}

@Keep
@IgnoreExtraProperties
data class WorkerPhoto(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val photoDataUri: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkerReview(
    @DocumentId val id: String = "",
    val workerId: String = "",
    val workerOwnerUid: String = "",
    val reviewerUid: String = "",
    val reviewerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkerReport(
    @DocumentId val id: String = "",
    val workerId: String = "",
    val reporterUid: String = "",
    val reason: String = ReportReason.FAKE_INFO.value,
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppFeedback(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val type: String = FeedbackType.BUG.value,
    val message: String = "",
    val deviceInfo: String = "",
    val status: String = FeedbackStatus.OPEN.value,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val feedbackType: FeedbackType get() = FeedbackType.fromValue(type)
    val feedbackStatus: FeedbackStatus get() = FeedbackStatus.fromValue(status)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val senderUid: String = "",
    val type: String = NotificationType.WORKER_APPROVED.value,
    val titleBn: String = "",
    val titleEn: String = "",
    val bodyBn: String = "",
    val bodyEn: String = "",
    val refId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val notificationType: NotificationType get() = NotificationType.fromValue(type)
    fun title(language: AppLanguage): String = if (language == AppLanguage.BN) titleBn else titleEn
    fun body(language: AppLanguage): String = if (language == AppLanguage.BN) bodyBn else bodyEn
}


