package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CffgFirestoreRepository
import com.example.data.model.AppSettings
import com.example.data.model.BcGroup
import com.example.data.model.BcPayout
import com.example.data.model.BcTurn
import com.example.data.model.ContributionRecord
import com.example.data.model.MemberProfile
import com.example.data.model.PaymentMode
import com.example.data.model.RepaymentRecord
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.model.WithdrawalCategory
import com.example.data.model.WithdrawalRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class CffgAppData(
    val role: UserRole,
    val settings: AppSettings,
    val groups: List<BcGroup>,
    val members: List<MemberProfile>,
    val contributions: List<ContributionRecord>,
    val turns: List<BcTurn>,
    val payouts: List<BcPayout>,
    val withdrawals: List<WithdrawalRecord>,
    val repayments: List<RepaymentRecord>
)

@OptIn(ExperimentalCoroutinesApi::class)
class CffgViewModel(
    private val repository: CffgFirestoreRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _roleState = MutableStateFlow<UiState<UserRole>>(UiState.Loading)
    val roleState: StateFlow<UiState<UserRole>> = _roleState.asStateFlow()

    private val _selectedGroupId = MutableStateFlow<String?>(null)
    val selectedGroupId: StateFlow<String?> = _selectedGroupId.asStateFlow()

    private val cal = Calendar.getInstance()
    private val _selectedMonth = MutableStateFlow(cal.get(Calendar.MONTH) + 1)
    val selectedMonth: StateFlow<Int> = _selectedMonth.asStateFlow()

    private val _selectedYear = MutableStateFlow(cal.get(Calendar.YEAR))
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        resolveRole()
    }

    fun resolveRole() {
        viewModelScope.launch {
            _roleState.value = UiState.Loading
            repository.resolveAndLinkRole()
                .onSuccess { role -> _roleState.value = UiState.Success(role) }
                .onFailure { err ->
                    _roleState.value = UiState.Error(err.localizedMessage ?: "Failed to verify account role")
                }
        }
    }

    val appDataState: StateFlow<UiState<CffgAppData>> = _roleState
        .flatMapLatest { roleUi ->
            when (roleUi) {
                UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> flowOf(UiState.Error(roleUi.message))
                is UiState.Success -> observeRoleScopedData(roleUi.data)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun observeRoleScopedData(role: UserRole): Flow<UiState<CffgAppData>> {
        if (role == UserRole.UNLINKED) {
            return repository.observeAppSettings()
                .map<AppSettings, UiState<CffgAppData>> { settings ->
                    UiState.Success(
                        CffgAppData(
                            role = UserRole.UNLINKED,
                            settings = settings,
                            groups = emptyList(),
                            members = emptyList(),
                            contributions = emptyList(),
                            turns = emptyList(),
                            payouts = emptyList(),
                            withdrawals = emptyList(),
                            repayments = emptyList()
                        )
                    )
                }
                .unwrapFirestoreErrors("settings")
        }

        val groupsFlow: Flow<List<BcGroup>>
        val membersFlow: Flow<List<MemberProfile>>
        val contribsFlow: Flow<List<ContributionRecord>>
        val turnsFlow: Flow<List<BcTurn>>
        val payoutsFlow: Flow<List<BcPayout>>
        val withdrawalsFlow: Flow<List<WithdrawalRecord>>
        val repaymentsFlow: Flow<List<RepaymentRecord>>

        if (role == UserRole.ADMIN) {
            groupsFlow = repository.observeAllGroups()
            membersFlow = repository.observeAllMembers()
            contribsFlow = repository.observeAllContributions()
            turnsFlow = repository.observeAllTurns()
            payoutsFlow = repository.observeAllPayouts()
            withdrawalsFlow = repository.observeAllWithdrawals()
            repaymentsFlow = repository.observeAllRepayments()
        } else {
            membersFlow = repository.observeOwnMemberships(currentUserId)
            groupsFlow = membersFlow.flatMapLatest { list ->
                repository.observeOwnGroups(list.map { it.groupId })
            }
            contribsFlow = repository.observeOwnContributions(currentUserId)
            turnsFlow = repository.observeOwnTurns(currentUserId)
            payoutsFlow = repository.observeOwnPayouts(currentUserId)
            withdrawalsFlow = repository.observeOwnWithdrawals(currentUserId)
            repaymentsFlow = repository.observeOwnRepayments(currentUserId)
        }

        val part1 = combine(
            repository.observeAppSettings(),
            groupsFlow,
            membersFlow,
            contribsFlow
        ) { settings, groups, members, contribs ->
            QuadData(settings, groups, members, contribs)
        }
        val part2 = combine(
            turnsFlow,
            payoutsFlow,
            withdrawalsFlow,
            repaymentsFlow
        ) { turns, payouts, withdrawals, repayments ->
            QuadLedger(turns, payouts, withdrawals, repayments)
        }

        return combine(part1, part2) { p1, p2 ->
            UiState.Success(
                CffgAppData(
                    role = role,
                    settings = p1.settings,
                    groups = p1.groups.sortedBy { it.name },
                    members = p1.members.sortedBy { it.name },
                    contributions = p1.contribs.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    turns = p2.turns.sortedWith(compareBy<BcTurn> { it.cycleNumber }.thenBy { it.turnOrder }),
                    payouts = p2.payouts.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    withdrawals = p2.withdrawals.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    repayments = p2.repayments.sortedByDescending { it.createdAt?.seconds ?: 0L }
                )
            ) as UiState<CffgAppData>
        }.unwrapFirestoreErrors("appData")
    }

    private fun <T> Flow<UiState<T>>.unwrapFirestoreErrors(label: String): Flow<UiState<T>> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $label", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
        }

    fun selectGroup(groupId: String?) {
        _selectedGroupId.value = groupId
    }

    fun selectMonthYear(month: Int, year: Int) {
        _selectedMonth.value = month.coerceIn(1, 12)
        _selectedYear.value = year.coerceIn(2020, 2100)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess { _statusMessage.value = successMessage }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Operation failed"
                }
            _isBusy.value = false
        }
    }

    fun updateGlobalSettings(newAmount: Long, upiLabel: String) {
        runAction("Global monthly rate updated to ₹$newAmount for future payments.") {
            repository.updateGlobalMonthlyContribution(newAmount, upiLabel)
        }
    }

    fun createGroup(name: String, description: String, monthlyAmount: Long) {
        runAction("BC group \"$name\" created.") {
            repository.createBcGroup(name, description, monthlyAmount)
        }
    }

    fun updateGroupMonthlyRate(groupId: String, newAmount: Long) {
        runAction("Group monthly amount updated to ₹$newAmount for future contributions.") {
            repository.updateGroupMonthlyAmount(groupId, newAmount)
        }
    }

    fun addMember(group: BcGroup, name: String, phone: String, email: String, notes: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addMember(group, name, phone, email, notes)
                .onSuccess {
                    _statusMessage.value = "Member \"$name\" added to ${group.name}."
                    onSuccess()
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not add member"
                }
            _isBusy.value = false
        }
    }

    fun updateMember(member: MemberProfile, name: String, phone: String, email: String, notes: String, active: Boolean) {
        runAction("Member profile updated.") {
            repository.updateMember(member, name, phone, email, notes, active)
        }
    }

    fun recordContribution(
        group: BcGroup,
        member: MemberProfile,
        amount: Long,
        month: Int,
        year: Int,
        mode: PaymentMode,
        utr: String,
        remarks: String,
        isAdmin: Boolean
    ) {
        val msg = if (isAdmin) "Payment approved & recorded." else "Payment submitted for Admin approval."
        runAction(msg) {
            repository.recordContribution(group, member, amount, month, year, mode, utr, remarks, isAdmin)
        }
    }

    fun reviewContribution(contribution: ContributionRecord, approve: Boolean) {
        val msg = if (approve) "Payment approved." else "Payment rejected."
        runAction(msg) {
            repository.reviewContribution(contribution, approve)
        }
    }

    fun scheduleBcTurn(
        group: BcGroup,
        member: MemberProfile,
        turnOrder: Long,
        month: Int,
        year: Int,
        approveImmediately: Boolean
    ) {
        runAction("BC turn assigned to ${member.name} for Cycle ${group.currentCycle}.") {
            repository.scheduleBcTurn(group, member, turnOrder, month, year, approveImmediately)
        }
    }

    fun approveBcTurn(turn: BcTurn) {
        runAction("BC turn approved for ${turn.memberName}.") {
            repository.approveBcTurn(turn)
        }
    }

    fun executeBcPayout(group: BcGroup, turn: BcTurn, payoutAmount: Long, groupMembers: List<MemberProfile>) {
        runAction("BC payout recorded for ${turn.memberName}.") {
            repository.executeBcPayout(group, turn, payoutAmount, groupMembers)
        }
    }

    fun submitWithdrawal(
        group: BcGroup,
        member: MemberProfile,
        category: WithdrawalCategory,
        amount: Long,
        reason: String,
        isAdmin: Boolean
    ) {
        val msg = if (isAdmin) "Withdrawal approved & recorded." else "Withdrawal request submitted for Admin approval."
        runAction(msg) {
            repository.requestOrRecordWithdrawal(group, member, category, amount, reason, isAdmin)
        }
    }

    fun reviewWithdrawal(withdrawal: WithdrawalRecord, approve: Boolean) {
        val msg = if (approve) "Withdrawal approved." else "Withdrawal rejected."
        runAction(msg) {
            repository.reviewWithdrawal(withdrawal, approve)
        }
    }

    fun submitRepayment(
        withdrawal: WithdrawalRecord,
        remainingPrincipal: Long,
        amount: Long,
        mode: PaymentMode,
        utr: String,
        isAdmin: Boolean
    ) {
        val msg = if (isAdmin) "Principal repayment approved." else "Repayment submitted for Admin approval."
        runAction(msg) {
            repository.recordPrincipalRepayment(withdrawal, remainingPrincipal, amount, mode, utr, isAdmin)
        }
    }

    fun reviewRepayment(repayment: RepaymentRecord, approve: Boolean) {
        val msg = if (approve) "Repayment approved." else "Repayment rejected."
        runAction(msg) {
            repository.reviewRepayment(repayment, approve)
        }
    }

    fun seedSampleData() {
        runAction("Sample test groups, members & ledgers loaded.") {
            repository.seedSampleTestData()
        }
    }

    private data class QuadData(
        val settings: AppSettings,
        val groups: List<BcGroup>,
        val members: List<MemberProfile>,
        val contribs: List<ContributionRecord>
    )

    private data class QuadLedger(
        val turns: List<BcTurn>,
        val payouts: List<BcPayout>,
        val withdrawals: List<WithdrawalRecord>,
        val repayments: List<RepaymentRecord>
    )

    private companion object {
        const val TAG = "CffgViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
