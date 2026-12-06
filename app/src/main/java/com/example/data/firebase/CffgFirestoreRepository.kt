package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ApprovalStatus
import com.example.data.model.AppSettings
import com.example.data.model.BcGroup
import com.example.data.model.BcPayout
import com.example.data.model.BcTurn
import com.example.data.model.ContributionRecord
import com.example.data.model.GroupStatus
import com.example.data.model.MemberProfile
import com.example.data.model.PaymentMode
import com.example.data.model.RepaymentRecord
import com.example.data.model.TurnStatus
import com.example.data.model.UserRole
import com.example.data.model.WithdrawalCategory
import com.example.data.model.WithdrawalRecord
import com.example.domain.CffgCalculations
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val BOOTSTRAP_ADMIN_EMAIL = "chandankumarsharma1432@gmail.com"

class CffgFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun currentVerifiedEmail(): String {
        val user = auth.currentUser ?: return ""
        return if (user.isEmailVerified) (user.email ?: "").trim().lowercase() else ""
    }

    suspend fun resolveAndLinkRole(): Result<UserRole> {
        return try {
            val user = auth.currentUser ?: return Result.success(UserRole.UNLINKED)
            val uid = user.uid
            val email = (user.email ?: "").trim().lowercase()
            val emailVerified = user.isEmailVerified

            // 1. Check bootstrap admin or /admins/{uid}
            val adminRef = db.collection("admins").document(uid)
            val adminSnap = try {
                adminRef.get().await()
            } catch (_: Exception) {
                null
            }

            if ((emailVerified && email == BOOTSTRAP_ADMIN_EMAIL) || (adminSnap != null && adminSnap.exists())) {
                if (adminSnap == null || !adminSnap.exists()) {
                    adminRef.set(
                        mapOf(
                            "email" to email.ifBlank { BOOTSTRAP_ADMIN_EMAIL },
                            "displayName" to (user.displayName?.take(80)?.ifBlank { "Super Admin" } ?: "Super Admin"),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                ensureGlobalSettingsInitialized(uid)
                return Result.success(UserRole.ADMIN)
            }

            // 2. Link any pre-created MemberProfile matching verified email
            if (emailVerified && email.isNotBlank()) {
                val matchingMembers = db.collection("members")
                    .whereEqualTo("memberEmail", email)
                    .get()
                    .await()
                    .toObjects(MemberProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

                for (member in matchingMembers) {
                    if (member.memberUid.isBlank()) {
                        db.collection("members").document(member.id).update(
                            mapOf(
                                "memberUid" to uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    val accessRef = db.collection("bcGroups").document(member.groupId)
                        .collection("access").document(uid)
                    val accessSnap = accessRef.get().await()
                    if (!accessSnap.exists()) {
                        accessRef.set(
                            mapOf(
                                "memberId" to member.id,
                                "memberUid" to uid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                if (matchingMembers.isNotEmpty()) {
                    return Result.success(UserRole.MEMBER)
                }
            }

            val uidMembers = db.collection("members")
                .whereEqualTo("memberUid", uid)
                .get()
                .await()
            if (!uidMembers.isEmpty) {
                return Result.success(UserRole.MEMBER)
            }

            Result.success(UserRole.UNLINKED)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/role")
            Result.failure(e)
        }
    }

    private suspend fun ensureGlobalSettingsInitialized(adminUid: String) {
        val ref = db.collection("appSettings").document("global")
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "defaultMonthlyContribution" to 1000L,
                    "testModeEnabled" to true,
                    "upiMerchantLabel" to "CFFG Test Treasury (Manual UTR Only)",
                    "updatedByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeAppSettings(): Flow<AppSettings> =
        db.collection("appSettings").document("global")
            .snapshots()
            .map { snap ->
                snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppSettings()
            }

    // --- ADMIN OBSERVERS ---

    fun observeAllGroups(): Flow<List<BcGroup>> =
        db.collection("bcGroups")
            .snapshots()
            .map { it.toObjects(BcGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllMembers(): Flow<List<MemberProfile>> =
        db.collection("members")
            .snapshots()
            .map { it.toObjects(MemberProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllContributions(): Flow<List<ContributionRecord>> =
        db.collection("contributions")
            .snapshots()
            .map { it.toObjects(ContributionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllTurns(): Flow<List<BcTurn>> =
        db.collection("bcTurns")
            .snapshots()
            .map { it.toObjects(BcTurn::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllPayouts(): Flow<List<BcPayout>> =
        db.collection("bcPayouts")
            .snapshots()
            .map { it.toObjects(BcPayout::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRecord>> =
        db.collection("withdrawals")
            .snapshots()
            .map { it.toObjects(WithdrawalRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllRepayments(): Flow<List<RepaymentRecord>> =
        db.collection("repayments")
            .snapshots()
            .map { it.toObjects(RepaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    // --- MEMBER-SCOPED OBSERVERS (Rule-aligned) ---

    private inline fun <reified T : Any> observeMemberScoped(
        collection: String,
        uid: String,
        verifiedEmail: String,
        crossinline idExtractor: (T) -> String
    ): Flow<List<T>> {
        val byUid = db.collection(collection)
            .whereEqualTo("memberUid", uid)
            .snapshots()
            .map { it.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        return if (verifiedEmail.isBlank()) {
            byUid
        } else {
            val byEmail = db.collection(collection)
                .whereEqualTo("memberEmail", verifiedEmail)
                .snapshots()
                .map { it.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            combine(byUid, byEmail) { a, b ->
                (a + b).distinctBy { idExtractor(it) }
            }
        }
    }

    fun observeOwnMemberships(uid: String): Flow<List<MemberProfile>> =
        observeMemberScoped("members", uid, currentVerifiedEmail()) { it.id }

    fun observeOwnGroups(groupIds: List<String>): Flow<List<BcGroup>> = flow {
        if (groupIds.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        val flows = groupIds.distinct().map { gid ->
            db.collection("bcGroups").document(gid).snapshots()
                .map { it.toObject(BcGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e ->
                    val fsErr = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && e is CancellationException) throw e
                    emit(null)
                }
        }
        combine(flows) { arr -> arr.filterNotNull() }.collect { emit(it) }
    }

    fun observeOwnContributions(uid: String): Flow<List<ContributionRecord>> =
        observeMemberScoped("contributions", uid, currentVerifiedEmail()) { it.id }

    fun observeOwnTurns(uid: String): Flow<List<BcTurn>> =
        observeMemberScoped("bcTurns", uid, currentVerifiedEmail()) { it.id }

    fun observeOwnPayouts(uid: String): Flow<List<BcPayout>> =
        observeMemberScoped("bcPayouts", uid, currentVerifiedEmail()) { it.id }

    fun observeOwnWithdrawals(uid: String): Flow<List<WithdrawalRecord>> =
        observeMemberScoped("withdrawals", uid, currentVerifiedEmail()) { it.id }

    fun observeOwnRepayments(uid: String): Flow<List<RepaymentRecord>> =
        observeMemberScoped("repayments", uid, currentVerifiedEmail()) { it.id }

    // --- MUTATIONS ---

    suspend fun updateGlobalMonthlyContribution(
        newAmount: Long,
        upiLabel: String
    ): Result<Unit> {
        val path = "appSettings/global"
        return try {
            val uid = requireUid()
            require(newAmount in 100L..1_000_000L) { "Amount must be between ₹100 and ₹10,00,000" }
            val cleanLabel = upiLabel.trim().take(100).ifBlank { "CFFG Test Treasury (Manual UTR Only)" }
            val docRef = db.collection("appSettings").document("global")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "defaultMonthlyContribution" to newAmount,
                        "upiMerchantLabel" to cleanLabel,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "defaultMonthlyContribution" to newAmount,
                        "testModeEnabled" to true,
                        "upiMerchantLabel" to cleanLabel,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createBcGroup(
        name: String,
        description: String,
        monthlyAmount: Long
    ): Result<String> {
        var path = "bcGroups"
        return try {
            val uid = requireUid()
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            require(cleanName.length in 2..80) { "Group name must be 2-80 characters" }
            require(cleanDesc.length <= 300) { "Description must be <= 300 characters" }
            require(monthlyAmount in 100L..1_000_000L) { "Monthly amount must be ₹100 - ₹10,00,000" }

            val docRef = db.collection("bcGroups").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "monthlyAmount" to monthlyAmount,
                    "currentCycle" to 1L,
                    "activeMemberCount" to 0L,
                    "totalCollected" to 0L,
                    "totalDistributed" to 0L,
                    "status" to GroupStatus.ACTIVE.name,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupMonthlyAmount(groupId: String, newAmount: Long): Result<Unit> {
        val path = "bcGroups/$groupId"
        return try {
            requireUid()
            require(groupId.isNotBlank())
            require(newAmount in 100L..1_000_000L) { "Amount must be ₹100 - ₹10,00,000" }
            db.collection("bcGroups").document(groupId).update(
                mapOf(
                    "monthlyAmount" to newAmount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMember(
        group: BcGroup,
        name: String,
        mobileNumber: String,
        email: String,
        notes: String
    ): Result<String> {
        var path = "members"
        return try {
            requireUid()
            val cleanName = name.trim()
            val cleanPhone = mobileNumber.trim()
            val cleanEmail = email.trim().lowercase()
            val cleanNotes = notes.trim()
            require(cleanName.length in 2..80) { "Member name must be 2-80 characters" }
            require(cleanPhone.length in 7..20) { "Mobile number must be 7-20 digits" }
            require(cleanEmail.length <= 120) { "Email too long" }
            require(cleanNotes.length <= 300) { "Notes too long" }

            val docRef = db.collection("members").document()
            path = docRef.path
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "groupId" to group.id,
                    "groupName" to group.name,
                    "name" to cleanName,
                    "mobileNumber" to cleanPhone,
                    "memberEmail" to cleanEmail,
                    "memberUid" to "",
                    "notes" to cleanNotes,
                    "active" to true,
                    "lastCycleReceived" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("bcGroups").document(group.id),
                mapOf(
                    "activeMemberCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMember(
        member: MemberProfile,
        name: String,
        mobileNumber: String,
        email: String,
        notes: String,
        active: Boolean
    ): Result<Unit> {
        val path = "members/${member.id}"
        return try {
            requireUid()
            val cleanName = name.trim()
            val cleanPhone = mobileNumber.trim()
            val cleanEmail = email.trim().lowercase()
            val cleanNotes = notes.trim()
            require(cleanName.length in 2..80) { "Member name must be 2-80 characters" }
            require(cleanPhone.length in 7..20) { "Mobile number must be 7-20 digits" }

            val batch = db.batch()
            batch.update(
                db.collection("members").document(member.id),
                mapOf(
                    "name" to cleanName,
                    "mobileNumber" to cleanPhone,
                    "memberEmail" to cleanEmail,
                    "notes" to cleanNotes,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (member.active != active) {
                val delta = if (active) 1L else -1L
                val groupRef = db.collection("bcGroups").document(member.groupId)
                val groupSnap = groupRef.get().await()
                val currentCount = (groupSnap.getLong("activeMemberCount") ?: 0L)
                val nextCount = (currentCount + delta).coerceAtLeast(0L)
                batch.update(
                    groupRef,
                    mapOf(
                        "activeMemberCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordContribution(
        group: BcGroup,
        member: MemberProfile,
        amount: Long,
        month: Int,
        year: Int,
        paymentMode: PaymentMode,
        utrReference: String,
        remarks: String,
        approveImmediatelyAsAdmin: Boolean
    ): Result<String> {
        var path = "contributions"
        return try {
            val uid = requireUid()
            require(amount in 100L..1_000_000L) { "Contribution must be ₹100 - ₹10,00,000" }
            require(month in 1..12) { "Invalid month" }
            require(year in 2020..2100) { "Invalid year" }
            val cleanUtr = utrReference.trim().take(64)
            if (paymentMode == PaymentMode.UPI_UTR) {
                require(cleanUtr.length >= 4) { "Enter a valid UPI UTR reference (min 4 characters)" }
            }
            val cleanRemarks = remarks.trim().take(200)
            val status = if (approveImmediatelyAsAdmin) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name
            val approvedBy = if (approveImmediatelyAsAdmin) uid else ""

            val docRef = db.collection("contributions").document()
            path = docRef.path
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "groupId" to group.id,
                    "groupName" to group.name,
                    "memberId" to member.id,
                    "memberName" to member.name,
                    "memberUid" to member.memberUid,
                    "memberEmail" to member.memberEmail,
                    "amount" to amount,
                    "cycleMonth" to month.toLong(),
                    "cycleYear" to year.toLong(),
                    "paymentMode" to paymentMode.name,
                    "utrReference" to cleanUtr,
                    "remarks" to cleanRemarks,
                    "status" to status,
                    "recordedByUid" to uid,
                    "approvedByUid" to approvedBy,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approveImmediatelyAsAdmin) {
                batch.update(
                    db.collection("bcGroups").document(group.id),
                    mapOf(
                        "totalCollected" to FieldValue.increment(amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewContribution(
        contribution: ContributionRecord,
        approve: Boolean
    ): Result<Unit> {
        val path = "contributions/${contribution.id}"
        return try {
            val uid = requireUid()
            require(contribution.statusEnum == ApprovalStatus.PENDING) {
                "Historical approved or rejected payments cannot be modified."
            }
            val nextStatus = if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name
            val batch = db.batch()
            batch.update(
                db.collection("contributions").document(contribution.id),
                mapOf(
                    "status" to nextStatus,
                    "approvedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                batch.update(
                    db.collection("bcGroups").document(contribution.groupId),
                    mapOf(
                        "totalCollected" to FieldValue.increment(contribution.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun scheduleBcTurn(
        group: BcGroup,
        member: MemberProfile,
        turnOrder: Long,
        scheduledMonth: Int,
        scheduledYear: Int,
        approveTurnImmediately: Boolean
    ): Result<String> {
        // Deterministic ID per (group, cycle, member) prevents duplicate turns in the same cycle
        val turnId = "turn_${group.id}_c${group.currentCycle}_${member.id}"
        val path = "bcTurns/$turnId"
        return try {
            requireUid()
            require(member.active) { "Only active members can receive a BC turn." }
            require(member.lastCycleReceived < group.currentCycle) {
                "${member.name} has already received a turn in Cycle ${group.currentCycle}."
            }
            val existingTurn = db.collection("bcTurns").document(turnId).get().await()
            require(!existingTurn.exists()) {
                "${member.name} already has an assigned turn in Cycle ${group.currentCycle}."
            }

            val status = if (approveTurnImmediately) TurnStatus.APPROVED.name else TurnStatus.SCHEDULED.name
            db.collection("bcTurns").document(turnId).set(
                mapOf(
                    "groupId" to group.id,
                    "groupName" to group.name,
                    "cycleNumber" to group.currentCycle,
                    "turnOrder" to turnOrder.coerceAtLeast(1L),
                    "memberId" to member.id,
                    "memberName" to member.name,
                    "memberUid" to member.memberUid,
                    "memberEmail" to member.memberEmail,
                    "scheduledMonth" to scheduledMonth.toLong(),
                    "scheduledYear" to scheduledYear.toLong(),
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(turnId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveBcTurn(turn: BcTurn): Result<Unit> {
        val path = "bcTurns/${turn.id}"
        return try {
            requireUid()
            require(turn.statusEnum == TurnStatus.SCHEDULED) { "Turn is already ${turn.status}." }
            db.collection("bcTurns").document(turn.id).update(
                mapOf(
                    "status" to TurnStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun executeBcPayout(
        group: BcGroup,
        turn: BcTurn,
        payoutAmount: Long,
        groupMembers: List<MemberProfile>
    ): Result<String> {
        var path = "bcPayouts"
        return try {
            val uid = requireUid()
            require(turn.statusEnum != TurnStatus.COMPLETED) { "This turn is already completed." }
            require(payoutAmount >= 100L) { "Payout amount must be at least ₹100." }

            val payoutRef = db.collection("bcPayouts").document()
            path = payoutRef.path

            val simulatedUpdatedMembers = groupMembers.map { m ->
                if (m.id == turn.memberId) m.copy(lastCycleReceived = turn.cycleNumber) else m
            }
            val cycleComplete = CffgCalculations.shouldAdvanceCycle(simulatedUpdatedMembers, group.currentCycle)
            val nextCycle = if (cycleComplete) group.currentCycle + 1L else group.currentCycle

            val batch = db.batch()
            batch.set(
                payoutRef,
                mapOf(
                    "groupId" to group.id,
                    "groupName" to group.name,
                    "turnId" to turn.id,
                    "cycleNumber" to turn.cycleNumber,
                    "memberId" to turn.memberId,
                    "memberName" to turn.memberName,
                    "memberUid" to turn.memberUid,
                    "memberEmail" to turn.memberEmail,
                    "amount" to payoutAmount,
                    "payoutMonth" to turn.scheduledMonth,
                    "payoutYear" to turn.scheduledYear,
                    "approvedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("bcTurns").document(turn.id),
                mapOf(
                    "status" to TurnStatus.COMPLETED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("members").document(turn.memberId),
                mapOf(
                    "lastCycleReceived" to turn.cycleNumber,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("bcGroups").document(group.id),
                mapOf(
                    "totalDistributed" to FieldValue.increment(payoutAmount),
                    "currentCycle" to nextCycle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(payoutRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestOrRecordWithdrawal(
        group: BcGroup,
        member: MemberProfile,
        category: WithdrawalCategory,
        amount: Long,
        reason: String,
        approveImmediatelyAsAdmin: Boolean
    ): Result<String> {
        var path = "withdrawals"
        return try {
            val uid = requireUid()
            val cleanReason = reason.trim()
            require(amount in 100L..10_000_000L) { "Amount must be ₹100 - ₹1,00,00,000" }
            require(cleanReason.length in 2..250) { "Please enter a brief reason (2-250 chars)." }

            val status = if (approveImmediatelyAsAdmin) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name
            val approvedBy = if (approveImmediatelyAsAdmin) uid else ""

            val docRef = db.collection("withdrawals").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "groupId" to group.id,
                    "groupName" to group.name,
                    "memberId" to member.id,
                    "memberName" to member.name,
                    "memberUid" to member.memberUid,
                    "memberEmail" to member.memberEmail,
                    "category" to category.name,
                    "amount" to amount,
                    "reason" to cleanReason,
                    "status" to status,
                    "requestedByUid" to uid,
                    "approvedByUid" to approvedBy,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewWithdrawal(withdrawal: WithdrawalRecord, approve: Boolean): Result<Unit> {
        val path = "withdrawals/${withdrawal.id}"
        return try {
            val uid = requireUid()
            require(withdrawal.statusEnum == ApprovalStatus.PENDING) { "Only pending withdrawals can be reviewed." }
            val nextStatus = if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name
            db.collection("withdrawals").document(withdrawal.id).update(
                mapOf(
                    "status" to nextStatus,
                    "approvedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPrincipalRepayment(
        withdrawal: WithdrawalRecord,
        remainingPrincipal: Long,
        amount: Long,
        paymentMode: PaymentMode,
        utrReference: String,
        approveImmediatelyAsAdmin: Boolean
    ): Result<String> {
        var path = "repayments"
        return try {
            val uid = requireUid()
            require(withdrawal.statusEnum == ApprovalStatus.APPROVED) { "Repayment applies only to approved withdrawals." }
            require(amount >= 1L) { "Repayment amount must be positive." }
            require(amount <= remainingPrincipal) {
                "Principal-only rule: repayment (${CffgCalculations.formatRupees(amount)}) exceeds remaining principal (${CffgCalculations.formatRupees(remainingPrincipal)})."
            }
            val cleanUtr = utrReference.trim().take(64)
            if (paymentMode == PaymentMode.UPI_UTR) {
                require(cleanUtr.length >= 4) { "Enter a valid UPI UTR reference (min 4 chars)." }
            }
            val status = if (approveImmediatelyAsAdmin) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name
            val approvedBy = if (approveImmediatelyAsAdmin) uid else ""

            val docRef = db.collection("repayments").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "withdrawalId" to withdrawal.id,
                    "groupId" to withdrawal.groupId,
                    "groupName" to withdrawal.groupName,
                    "memberId" to withdrawal.memberId,
                    "memberName" to withdrawal.memberName,
                    "memberUid" to withdrawal.memberUid,
                    "memberEmail" to withdrawal.memberEmail,
                    "amount" to amount,
                    "paymentMode" to paymentMode.name,
                    "utrReference" to cleanUtr,
                    "status" to status,
                    "recordedByUid" to uid,
                    "approvedByUid" to approvedBy,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewRepayment(repayment: RepaymentRecord, approve: Boolean): Result<Unit> {
        val path = "repayments/${repayment.id}"
        return try {
            val uid = requireUid()
            require(repayment.statusEnum == ApprovalStatus.PENDING) { "Only pending repayments can be reviewed." }
            val nextStatus = if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name
            db.collection("repayments").document(repayment.id).update(
                mapOf(
                    "status" to nextStatus,
                    "approvedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleTestData(): Result<Unit> {
        return CffgSampleSeeder.seed(db, auth)
    }
}
