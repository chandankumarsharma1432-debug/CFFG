package com.example.data.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Calendar

object CffgSampleSeeder {

    suspend fun seed(db: FirebaseFirestore, auth: FirebaseAuth): Result<Unit> {
        val path = "sampleSeed"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("Admin must be signed in to seed sample data.")

            val cal = Calendar.getInstance()
            val curMonth = (cal.get(Calendar.MONTH) + 1).toLong()
            val curYear = cal.get(Calendar.YEAR).toLong()
            val prevMonth = if (curMonth == 1L) 12L else curMonth - 1L
            val prevYear = if (curMonth == 1L) curYear - 1L else curYear

            val gAlpha = "sample_group_alpha"
            val gBeta = "sample_group_beta"

            val existing = db.collection("bcGroups").document(gAlpha).get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }

            val batch = db.batch()

            // Global settings
            batch.set(
                db.collection("appSettings").document("global"),
                mapOf(
                    "defaultMonthlyContribution" to 1000L,
                    "testModeEnabled" to true,
                    "upiMerchantLabel" to "CFFG Test Treasury (Manual UTR Only)",
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 2 BC Groups
            batch.set(
                db.collection("bcGroups").document(gAlpha),
                mapOf(
                    "name" to "CFFG Swarna Alpha",
                    "description" to "Primary ₹1,000 monthly community savings & rotational BC group",
                    "monthlyAmount" to 1000L,
                    "currentCycle" to 1L,
                    "activeMemberCount" to 4L,
                    "totalCollected" to 6000L,
                    "totalDistributed" to 4000L,
                    "status" to "ACTIVE",
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("bcGroups").document(gBeta),
                mapOf(
                    "name" to "CFFG Harit Beta",
                    "description" to "High-growth ₹2,000 monthly BC circle",
                    "monthlyAmount" to 2000L,
                    "currentCycle" to 1L,
                    "activeMemberCount" to 2L,
                    "totalCollected" to 4000L,
                    "totalDistributed" to 0L,
                    "status" to "ACTIVE",
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 6 Sample Members
            val members = listOf(
                listOf("sample_m1", gAlpha, "CFFG Swarna Alpha", "Aarav Sharma", "9810011223", "aarav.cffg@example.com", "Founding member", 1L),
                listOf("sample_m2", gAlpha, "CFFG Swarna Alpha", "Priya Patel", "9820022334", "priya.cffg@example.com", "Co-organizer", 0L),
                listOf("sample_m3", gAlpha, "CFFG Swarna Alpha", "Rohan Verma", "9830033445", "rohan.cffg@example.com", "Active saver", 0L),
                listOf("sample_m4", gAlpha, "CFFG Swarna Alpha", "Neha Gupta", "9840044556", "neha.cffg@example.com", "Active saver", 0L),
                listOf("sample_m5", gBeta, "CFFG Harit Beta", "Vikram Singh", "9850055667", "vikram.cffg@example.com", "Beta lead", 0L),
                listOf("sample_m6", gBeta, "CFFG Harit Beta", "Kavita Nair", "9860066778", "kavita.cffg@example.com", "Beta member", 0L)
            )
            for (m in members) {
                batch.set(
                    db.collection("members").document(m[0] as String),
                    mapOf(
                        "groupId" to m[1],
                        "groupName" to m[2],
                        "name" to m[3],
                        "mobileNumber" to m[4],
                        "memberEmail" to m[5],
                        "memberUid" to "",
                        "notes" to m[6],
                        "active" to true,
                        "lastCycleReceived" to m[7],
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Previous month approved contributions (4 x 1000) + current month (2 approved, 1 pending, 1 unpaid)
            val contribs = listOf(
                Triple("sample_c1", "sample_m1", Triple("Aarav Sharma", "aarav.cffg@example.com", prevMonth to prevYear)) to Triple(1000L, "MANUAL", "APPROVED" to ""),
                Triple("sample_c2", "sample_m2", Triple("Priya Patel", "priya.cffg@example.com", prevMonth to prevYear)) to Triple(1000L, "UPI_UTR", "APPROVED" to "UTR6011223344"),
                Triple("sample_c3", "sample_m3", Triple("Rohan Verma", "rohan.cffg@example.com", prevMonth to prevYear)) to Triple(1000L, "MANUAL", "APPROVED" to ""),
                Triple("sample_c4", "sample_m4", Triple("Neha Gupta", "neha.cffg@example.com", prevMonth to prevYear)) to Triple(1000L, "UPI_UTR", "APPROVED" to "UTR6011223399"),
                Triple("sample_c5", "sample_m1", Triple("Aarav Sharma", "aarav.cffg@example.com", curMonth to curYear)) to Triple(1000L, "UPI_UTR", "APPROVED" to "UTR7788112201"),
                Triple("sample_c6", "sample_m2", Triple("Priya Patel", "priya.cffg@example.com", curMonth to curYear)) to Triple(1000L, "MANUAL", "APPROVED" to ""),
                Triple("sample_c7", "sample_m3", Triple("Rohan Verma", "rohan.cffg@example.com", curMonth to curYear)) to Triple(1000L, "UPI_UTR", "PENDING" to "UTR7788990044")
            )
            for ((left, right) in contribs) {
                val (cid, mid, person) = left
                val (mName, mEmail, my) = person
                val (amt, mode, statusUtr) = right
                val (st, utr) = statusUtr
                batch.set(
                    db.collection("contributions").document(cid),
                    mapOf(
                        "groupId" to gAlpha,
                        "groupName" to "CFFG Swarna Alpha",
                        "memberId" to mid,
                        "memberName" to mName,
                        "memberUid" to "",
                        "memberEmail" to mEmail,
                        "amount" to amt,
                        "cycleMonth" to my.first,
                        "cycleYear" to my.second,
                        "paymentMode" to mode,
                        "utrReference" to utr,
                        "remarks" to "Sample installment record",
                        "status" to st,
                        "recordedByUid" to uid,
                        "approvedByUid" to if (st == "APPROVED") uid else "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Beta group approved contributions
            listOf(
                Triple("sample_cb1", "sample_m5", "Vikram Singh" to "vikram.cffg@example.com"),
                Triple("sample_cb2", "sample_m6", "Kavita Nair" to "kavita.cffg@example.com")
            ).forEach { (cid, mid, person) ->
                batch.set(
                    db.collection("contributions").document(cid),
                    mapOf(
                        "groupId" to gBeta,
                        "groupName" to "CFFG Harit Beta",
                        "memberId" to mid,
                        "memberName" to person.first,
                        "memberUid" to "",
                        "memberEmail" to person.second,
                        "amount" to 2000L,
                        "cycleMonth" to curMonth,
                        "cycleYear" to curYear,
                        "paymentMode" to "UPI_UTR",
                        "utrReference" to "UTR9900${cid.takeLast(3)}",
                        "remarks" to "Beta pool contribution",
                        "status" to "APPROVED",
                        "recordedByUid" to uid,
                        "approvedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // BC Turns: Turn 1 Completed (Aarav), Turn 2 Approved (Priya)
            val turn1Id = "turn_${gAlpha}_c1_sample_m1"
            val turn2Id = "turn_${gAlpha}_c1_sample_m2"
            batch.set(
                db.collection("bcTurns").document(turn1Id),
                mapOf(
                    "groupId" to gAlpha,
                    "groupName" to "CFFG Swarna Alpha",
                    "cycleNumber" to 1L,
                    "turnOrder" to 1L,
                    "memberId" to "sample_m1",
                    "memberName" to "Aarav Sharma",
                    "memberUid" to "",
                    "memberEmail" to "aarav.cffg@example.com",
                    "scheduledMonth" to prevMonth,
                    "scheduledYear" to prevYear,
                    "status" to "COMPLETED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("bcTurns").document(turn2Id),
                mapOf(
                    "groupId" to gAlpha,
                    "groupName" to "CFFG Swarna Alpha",
                    "cycleNumber" to 1L,
                    "turnOrder" to 2L,
                    "memberId" to "sample_m2",
                    "memberName" to "Priya Patel",
                    "memberUid" to "",
                    "memberEmail" to "priya.cffg@example.com",
                    "scheduledMonth" to curMonth,
                    "scheduledYear" to curYear,
                    "status" to "APPROVED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 1 Completed BC Payout
            batch.set(
                db.collection("bcPayouts").document("sample_payout_1"),
                mapOf(
                    "groupId" to gAlpha,
                    "groupName" to "CFFG Swarna Alpha",
                    "turnId" to turn1Id,
                    "cycleNumber" to 1L,
                    "memberId" to "sample_m1",
                    "memberName" to "Aarav Sharma",
                    "memberUid" to "",
                    "memberEmail" to "aarav.cffg@example.com",
                    "amount" to 4000L,
                    "payoutMonth" to prevMonth,
                    "payoutYear" to prevYear,
                    "approvedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            // 2 Withdrawals (1 Approved Loan, 1 Pending Emergency)
            batch.set(
                db.collection("withdrawals").document("sample_w1"),
                mapOf(
                    "groupId" to gAlpha,
                    "groupName" to "CFFG Swarna Alpha",
                    "memberId" to "sample_m3",
                    "memberName" to "Rohan Verma",
                    "memberUid" to "",
                    "memberEmail" to "rohan.cffg@example.com",
                    "category" to "LOAN",
                    "amount" to 2500L,
                    "reason" to "Family medical checkup (0% interest principal-only)",
                    "status" to "APPROVED",
                    "requestedByUid" to uid,
                    "approvedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("withdrawals").document("sample_w2"),
                mapOf(
                    "groupId" to gAlpha,
                    "groupName" to "CFFG Swarna Alpha",
                    "memberId" to "sample_m4",
                    "memberName" to "Neha Gupta",
                    "memberUid" to "",
                    "memberEmail" to "neha.cffg@example.com",
                    "category" to "EMERGENCY",
                    "amount" to 1500L,
                    "reason" to "Urgent tuition fee support",
                    "status" to "PENDING",
                    "requestedByUid" to uid,
                    "approvedByUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 1 Principal-Only Repayment against sample_w1
            batch.set(
                db.collection("repayments").document("sample_rep1"),
                mapOf(
                    "withdrawalId" to "sample_w1",
                    "groupId" to gAlpha,
                    "groupName" to "CFFG Swarna Alpha",
                    "memberId" to "sample_m3",
                    "memberName" to "Rohan Verma",
                    "memberUid" to "",
                    "memberEmail" to "rohan.cffg@example.com",
                    "amount" to 1000L,
                    "paymentMode" to "UPI_UTR",
                    "utrReference" to "UTR5544332211",
                    "status" to "APPROVED",
                    "recordedByUid" to uid,
                    "approvedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
