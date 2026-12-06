package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole {
    ADMIN,
    MEMBER,
    UNLINKED
}

enum class GroupStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): GroupStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMode(val label: String) {
    MANUAL("Manual Cash / Bank"),
    UPI_UTR("UPI (UTR Reference)");

    companion object {
        fun fromRaw(raw: String): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class TurnStatus(val label: String) {
    SCHEDULED("Scheduled"),
    APPROVED("Approved"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): TurnStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class WithdrawalCategory(val label: String) {
    LOAN("Loan"),
    EMERGENCY("Emergency Fund");

    companion object {
        fun fromRaw(raw: String): WithdrawalCategory =
            entries.firstOrNull { it.name == raw } ?: LOAN
    }
}

@Keep
@IgnoreExtraProperties
data class AdminUser(
    @DocumentId val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "global",
    val defaultMonthlyContribution: Long = 1000L,
    val testModeEnabled: Boolean = true,
    val upiMerchantLabel: String = "CFFG Test Treasury (Manual UTR Only)",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BcGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val monthlyAmount: Long = 1000L,
    val currentCycle: Long = 1L,
    val activeMemberCount: Long = 0L,
    val totalCollected: Long = 0L,
    val totalDistributed: Long = 0L,
    val status: String = GroupStatus.ACTIVE.name,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: GroupStatus get() = GroupStatus.fromRaw(status)
    val remainingFund: Long get() = (totalCollected - totalDistributed).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class MemberProfile(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val name: String = "",
    val mobileNumber: String = "",
    val memberEmail: String = "",
    val memberUid: String = "",
    val notes: String = "",
    val active: Boolean = true,
    val lastCycleReceived: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContributionRecord(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberUid: String = "",
    val memberEmail: String = "",
    val amount: Long = 1000L,
    val cycleMonth: Long = 1L,
    val cycleYear: Long = 2026L,
    val paymentMode: String = PaymentMode.MANUAL.name,
    val utrReference: String = "",
    val remarks: String = "",
    val status: String = ApprovalStatus.PENDING.name,
    val recordedByUid: String = "",
    val approvedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paymentModeEnum: PaymentMode get() = PaymentMode.fromRaw(paymentMode)
    val statusEnum: ApprovalStatus get() = ApprovalStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class BcTurn(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val cycleNumber: Long = 1L,
    val turnOrder: Long = 1L,
    val memberId: String = "",
    val memberName: String = "",
    val memberUid: String = "",
    val memberEmail: String = "",
    val scheduledMonth: Long = 1L,
    val scheduledYear: Long = 2026L,
    val status: String = TurnStatus.SCHEDULED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: TurnStatus get() = TurnStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class BcPayout(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val turnId: String = "",
    val cycleNumber: Long = 1L,
    val memberId: String = "",
    val memberName: String = "",
    val memberUid: String = "",
    val memberEmail: String = "",
    val amount: Long = 0L,
    val payoutMonth: Long = 1L,
    val payoutYear: Long = 2026L,
    val approvedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRecord(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberUid: String = "",
    val memberEmail: String = "",
    val category: String = WithdrawalCategory.LOAN.name,
    val amount: Long = 0L,
    val reason: String = "",
    val status: String = ApprovalStatus.PENDING.name,
    val requestedByUid: String = "",
    val approvedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: WithdrawalCategory get() = WithdrawalCategory.fromRaw(category)
    val statusEnum: ApprovalStatus get() = ApprovalStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class RepaymentRecord(
    @DocumentId val id: String = "",
    val withdrawalId: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberUid: String = "",
    val memberEmail: String = "",
    val amount: Long = 0L,
    val paymentMode: String = PaymentMode.MANUAL.name,
    val utrReference: String = "",
    val status: String = ApprovalStatus.PENDING.name,
    val recordedByUid: String = "",
    val approvedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paymentModeEnum: PaymentMode get() = PaymentMode.fromRaw(paymentMode)
    val statusEnum: ApprovalStatus get() = ApprovalStatus.fromRaw(status)
}
