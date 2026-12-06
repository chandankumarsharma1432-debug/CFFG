package com.example

import com.example.data.model.ApprovalStatus
import com.example.data.model.BcGroup
import com.example.data.model.BcTurn
import com.example.data.model.ContributionRecord
import com.example.data.model.MemberProfile
import com.example.data.model.RepaymentRecord
import com.example.data.model.WithdrawalRecord
import com.example.domain.CffgCalculations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CffgCalculationsTest {

    @Test
    fun `eligibleMembersForTurn blocks duplicate turn in same cycle`() {
        val m1 = MemberProfile(id = "m1", groupId = "g1", name = "Aarav", active = true, lastCycleReceived = 1L)
        val m2 = MemberProfile(id = "m2", groupId = "g1", name = "Priya", active = true, lastCycleReceived = 0L)
        val m3 = MemberProfile(id = "m3", groupId = "g1", name = "Rohan", active = true, lastCycleReceived = 0L)

        val turnsInCycle1 = listOf(
            BcTurn(id = "t1", groupId = "g1", cycleNumber = 1L, memberId = "m1"),
            BcTurn(id = "t2", groupId = "g1", cycleNumber = 1L, memberId = "m2")
        )

        val eligible = CffgCalculations.eligibleMembersForTurn(
            groupMembers = listOf(m1, m2, m3),
            turnsInCycle = turnsInCycle1,
            currentCycle = 1L
        )
        assertEquals(listOf(m3), eligible)
    }

    @Test
    fun `shouldAdvanceCycle returns true only when all active members received turn`() {
        val m1 = MemberProfile(id = "m1", active = true, lastCycleReceived = 1L)
        val m2 = MemberProfile(id = "m2", active = true, lastCycleReceived = 0L)
        assertFalse(CffgCalculations.shouldAdvanceCycle(listOf(m1, m2), 1L))

        val m2Done = m2.copy(lastCycleReceived = 1L)
        assertTrue(CffgCalculations.shouldAdvanceCycle(listOf(m1, m2Done), 1L))
    }

    @Test
    fun `principal-only remaining balance ignores interest and deducts approved repayments`() {
        val w = WithdrawalRecord(id = "w1", amount = 5000L, status = ApprovalStatus.APPROVED.name)
        val r1 = RepaymentRecord(id = "r1", withdrawalId = "w1", amount = 1500L, status = ApprovalStatus.APPROVED.name)
        val r2 = RepaymentRecord(id = "r2", withdrawalId = "w1", amount = 1000L, status = ApprovalStatus.PENDING.name)

        val remaining = CffgCalculations.remainingPrincipalForWithdrawal(w, listOf(r1, r2))
        assertEquals(3500L, remaining)
    }

    @Test
    fun `paidUnpaidMatrix separates approved pending and unpaid members`() {
        val g = BcGroup(id = "g1", monthlyAmount = 1000L)
        val m1 = MemberProfile(id = "m1", groupId = "g1", name = "Aarav", active = true)
        val m2 = MemberProfile(id = "m2", groupId = "g1", name = "Priya", active = true)
        val m3 = MemberProfile(id = "m3", groupId = "g1", name = "Rohan", active = true)

        val c1 = ContributionRecord(id = "c1", groupId = "g1", memberId = "m1", amount = 1000L, cycleMonth = 11L, cycleYear = 2026L, status = ApprovalStatus.APPROVED.name)
        val c2 = ContributionRecord(id = "c2", groupId = "g1", memberId = "m2", amount = 1000L, cycleMonth = 11L, cycleYear = 2026L, status = ApprovalStatus.PENDING.name)

        val status = CffgCalculations.computePaidUnpaidForMonth(
            groupMembers = listOf(m1, m2, m3),
            contributions = listOf(c1, c2),
            groupId = g.id,
            month = 11,
            year = 2026
        )
        assertEquals(1, status.paidMembers.size)
        assertEquals(1, status.pendingMembers.size)
        assertEquals(1, status.unpaidMembers.size)
        assertEquals("m3", status.unpaidMembers.first().id)
    }
}
