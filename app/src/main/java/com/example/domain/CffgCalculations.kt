package com.example.domain

import com.example.data.model.ApprovalStatus
import com.example.data.model.BcGroup
import com.example.data.model.BcPayout
import com.example.data.model.BcTurn
import com.example.data.model.ContributionRecord
import com.example.data.model.MemberProfile
import com.example.data.model.RepaymentRecord
import com.example.data.model.TurnStatus
import com.example.data.model.WithdrawalRecord
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MemberFinancialSummary(
    val member: MemberProfile,
    val totalContributed: Long,
    val pendingContributed: Long,
    val totalPayoutsReceived: Long,
    val totalApprovedWithdrawals: Long,
    val totalApprovedRepayments: Long,
    val remainingLoanBalance: Long,
    val netStanding: Long
)

data class GroupDashboardMetrics(
    val totalGroupBalance: Long,
    val totalMembers: Int,
    val totalMonthlyCollection: Long,
    val totalBcPayouts: Long,
    val pendingPaymentsAmount: Long,
    val pendingPaymentsCount: Int,
    val upcomingTurnsCount: Int,
    val pendingRepaymentsAmount: Long,
    val pendingWithdrawalsCount: Int
)

data class PaidUnpaidStatus(
    val paidMembers: List<Pair<MemberProfile, ContributionRecord>>,
    val pendingMembers: List<Pair<MemberProfile, ContributionRecord>>,
    val unpaidMembers: List<MemberProfile>
)

object CffgCalculations {

    private val inrFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }

    private val dateTimeFormatter by lazy {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    }

    private val shortDateFormatter by lazy {
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    }

    private val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun formatRupees(amount: Long): String = inrFormat.format(amount)

    fun formatTimestamp(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Pending sync"
        return dateTimeFormatter.format(date)
    }

    fun formatShortDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        return shortDateFormatter.format(date)
    }

    fun monthName(month: Int): String =
        monthNames.getOrElse((month - 1).coerceIn(0, 11)) { "Month $month" }

    fun monthYearLabel(month: Long, year: Long): String =
        "${monthName(month.toInt())} $year"

    fun computeMemberSummary(
        member: MemberProfile,
        contributions: List<ContributionRecord>,
        payouts: List<BcPayout>,
        withdrawals: List<WithdrawalRecord>,
        repayments: List<RepaymentRecord>
    ): MemberFinancialSummary {
        val memberContribs = contributions.filter { it.memberId == member.id }
        val totalContributed = memberContribs
            .filter { it.statusEnum == ApprovalStatus.APPROVED }
            .sumOf { it.amount }
        val pendingContributed = memberContribs
            .filter { it.statusEnum == ApprovalStatus.PENDING }
            .sumOf { it.amount }
        val totalPayouts = payouts
            .filter { it.memberId == member.id }
            .sumOf { it.amount }
        val totalWithdrawn = withdrawals
            .filter { it.memberId == member.id && it.statusEnum == ApprovalStatus.APPROVED }
            .sumOf { it.amount }
        val totalRepaid = repayments
            .filter { it.memberId == member.id && it.statusEnum == ApprovalStatus.APPROVED }
            .sumOf { it.amount }
        val remainingLoan = (totalWithdrawn - totalRepaid).coerceAtLeast(0L)
        val netStanding = totalContributed - remainingLoan

        return MemberFinancialSummary(
            member = member,
            totalContributed = totalContributed,
            pendingContributed = pendingContributed,
            totalPayoutsReceived = totalPayouts,
            totalApprovedWithdrawals = totalWithdrawn,
            totalApprovedRepayments = totalRepaid,
            remainingLoanBalance = remainingLoan,
            netStanding = netStanding
        )
    }

    fun remainingPrincipalForWithdrawal(
        withdrawal: WithdrawalRecord,
        repayments: List<RepaymentRecord>
    ): Long {
        if (withdrawal.statusEnum != ApprovalStatus.APPROVED) return 0L
        val approvedRepaid = repayments
            .filter { it.withdrawalId == withdrawal.id && it.statusEnum == ApprovalStatus.APPROVED }
            .sumOf { it.amount }
        return (withdrawal.amount - approvedRepaid).coerceAtLeast(0L)
    }

    fun computeDashboardMetrics(
        groups: List<BcGroup>,
        members: List<MemberProfile>,
        contributions: List<ContributionRecord>,
        turns: List<BcTurn>,
        payouts: List<BcPayout>,
        withdrawals: List<WithdrawalRecord>,
        repayments: List<RepaymentRecord>,
        selectedMonth: Int,
        selectedYear: Int
    ): GroupDashboardMetrics {
        val approvedContributions = contributions.filter { it.statusEnum == ApprovalStatus.APPROVED }
        val totalCollected = approvedContributions.sumOf { it.amount }
        val totalPayouts = payouts.sumOf { it.amount }
        val approvedWithdrawals = withdrawals
            .filter { it.statusEnum == ApprovalStatus.APPROVED }
            .sumOf { it.amount }
        val approvedRepayments = repayments
            .filter { it.statusEnum == ApprovalStatus.APPROVED }
            .sumOf { it.amount }

        val outstandingPrincipal = (approvedWithdrawals - approvedRepayments).coerceAtLeast(0L)
        val totalGroupBalance = (totalCollected - totalPayouts - outstandingPrincipal).coerceAtLeast(0L)

        val monthlyCollection = approvedContributions
            .filter { it.cycleMonth.toInt() == selectedMonth && it.cycleYear.toInt() == selectedYear }
            .sumOf { it.amount }

        val pendingContributions = contributions.filter { it.statusEnum == ApprovalStatus.PENDING }
        val upcomingTurns = turns.filter { it.statusEnum != TurnStatus.COMPLETED }
        val pendingWithdrawals = withdrawals.count { it.statusEnum == ApprovalStatus.PENDING }

        return GroupDashboardMetrics(
            totalGroupBalance = totalGroupBalance,
            totalMembers = members.count { it.active },
            totalMonthlyCollection = monthlyCollection,
            totalBcPayouts = totalPayouts,
            pendingPaymentsAmount = pendingContributions.sumOf { it.amount },
            pendingPaymentsCount = pendingContributions.size,
            upcomingTurnsCount = upcomingTurns.size,
            pendingRepaymentsAmount = outstandingPrincipal,
            pendingWithdrawalsCount = pendingWithdrawals
        )
    }

    fun computePaidUnpaidForMonth(
        groupMembers: List<MemberProfile>,
        contributions: List<ContributionRecord>,
        groupId: String,
        month: Int,
        year: Int
    ): PaidUnpaidStatus {
        val activeMembers = groupMembers.filter { it.groupId == groupId && it.active }
        val monthContribs = contributions.filter {
            it.groupId == groupId && it.cycleMonth.toInt() == month && it.cycleYear.toInt() == year
        }

        val paid = mutableListOf<Pair<MemberProfile, ContributionRecord>>()
        val pending = mutableListOf<Pair<MemberProfile, ContributionRecord>>()
        val unpaid = mutableListOf<MemberProfile>()

        for (member in activeMembers) {
            val approved = monthContribs.firstOrNull {
                it.memberId == member.id && it.statusEnum == ApprovalStatus.APPROVED
            }
            if (approved != null) {
                paid.add(member to approved)
                continue
            }
            val pendingItem = monthContribs.firstOrNull {
                it.memberId == member.id && it.statusEnum == ApprovalStatus.PENDING
            }
            if (pendingItem != null) {
                pending.add(member to pendingItem)
            } else {
                unpaid.add(member)
            }
        }
        return PaidUnpaidStatus(paid, pending, unpaid)
    }

    /**
     * Enforces strict BC turn fairness:
     * A member who has already received or been assigned a turn in [currentCycle]
     * cannot receive another turn until every other eligible active member has received theirs.
     */
    fun eligibleMembersForTurn(
        groupMembers: List<MemberProfile>,
        turnsInCycle: List<BcTurn>,
        currentCycle: Long
    ): List<MemberProfile> {
        val assignedOrCompletedIds = turnsInCycle
            .filter { it.cycleNumber == currentCycle }
            .map { it.memberId }
            .toSet()

        return groupMembers.filter { member ->
            member.active &&
                member.lastCycleReceived < currentCycle &&
                member.id !in assignedOrCompletedIds
        }
    }

    fun shouldAdvanceCycle(
        groupMembers: List<MemberProfile>,
        currentCycle: Long
    ): Boolean {
        val active = groupMembers.filter { it.active }
        if (active.isEmpty()) return false
        return active.all { it.lastCycleReceived >= currentCycle }
    }
}
