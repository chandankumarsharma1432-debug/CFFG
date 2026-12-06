package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalStatus
import com.example.data.model.BcGroup
import com.example.data.model.MemberProfile
import com.example.data.model.PaymentMode
import com.example.data.model.RepaymentRecord
import com.example.data.model.UserRole
import com.example.data.model.WithdrawalCategory
import com.example.data.model.WithdrawalRecord
import com.example.domain.CffgCalculations
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GroupSelectorRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldBadgeBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldObsidian
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.PineCard
import com.example.ui.viewmodel.CffgAppData

@Composable
fun FundWithdrawalScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    onSelectGroup: (String?) -> Unit,
    onSubmitWithdrawal: (BcGroup, MemberProfile, WithdrawalCategory, Long, String, Boolean) -> Unit,
    onReviewWithdrawal: (WithdrawalRecord, Boolean) -> Unit
) {
    val isAdmin = data.role == UserRole.ADMIN
    val activeGroup = data.groups.firstOrNull { it.id == selectedGroupId } ?: data.groups.firstOrNull()
    val groupMembers = remember(data.members, activeGroup?.id) {
        data.members.filter { it.groupId == activeGroup?.id && it.active }
    }
    var selectedMemberId by remember(activeGroup?.id, groupMembers) {
        mutableStateOf(groupMembers.firstOrNull()?.id)
    }
    val selectedMember = groupMembers.firstOrNull { it.id == selectedMemberId } ?: groupMembers.firstOrNull()

    var category by remember { mutableStateOf(WithdrawalCategory.LOAN) }
    var amountStr by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Fund Withdrawal (Loan & Emergency)", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                Text(
                    "All withdrawals are 0% interest (principal-only repayment) and require Admin approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (activeGroup != null && selectedMember != null) {
            item {
                GroupSelectorRow(groups = data.groups, selectedGroupId = activeGroup.id, onSelect = onSelectGroup)
            }
            if (isAdmin) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groupMembers.forEach { m ->
                            FilterChip(
                                selected = m.id == selectedMember.id,
                                onClick = { selectedMemberId = m.id },
                                label = { Text(m.name) }
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, EmeraldBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("New Withdrawal • ${selectedMember.name}", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WithdrawalCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Withdrawal Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("withdrawal_amount_input")
                        )
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Purpose / Emergency Note *") },
                            modifier = Modifier.fillMaxWidth().testTag("withdrawal_reason_input")
                        )
                        Button(
                            onClick = {
                                val amt = amountStr.toLongOrNull() ?: 0L
                                onSubmitWithdrawal(activeGroup, selectedMember, category, amt, reason, isAdmin)
                                amountStr = ""
                                reason = ""
                            },
                            enabled = (amountStr.toLongOrNull() ?: 0L) >= 100L && reason.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_withdrawal_button")
                        ) {
                            Text(if (isAdmin) "Approve & Issue Withdrawal" else "Request Withdrawal")
                        }
                    }
                }
            }
        }

        item {
            Text("Withdrawal History (${data.withdrawals.size})", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
        }

        if (data.withdrawals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "No Withdrawals Recorded",
                    message = "Member loans and emergency fund disbursements appear here."
                )
            }
        } else {
            items(data.withdrawals, key = { it.id }) { w ->
                val remaining = CffgCalculations.remainingPrincipalForWithdrawal(w, data.repayments)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, EmeraldBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.memberName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${w.groupName} • ${w.categoryEnum.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(CffgCalculations.formatRupees(w.amount), style = MaterialTheme.typography.titleMedium, color = ChampagneGold, fontWeight = FontWeight.Bold)
                                ApprovalStatusBadge(w.statusEnum)
                            }
                        }
                        Text("Reason: ${w.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Issued: ${CffgCalculations.formatTimestamp(w.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (w.statusEnum == ApprovalStatus.APPROVED) {
                                StatusPill(
                                    label = if (remaining == 0L) "Repaid in Full" else "Due: ${CffgCalculations.formatRupees(remaining)}",
                                    background = if (remaining == 0L) EmeraldBadgeBg else GoldContainer,
                                    foreground = if (remaining == 0L) EmeraldSage else ChampagneGold
                                )
                            }
                        }
                        if (isAdmin && w.statusEnum == ApprovalStatus.PENDING) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onReviewWithdrawal(w, true) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage, contentColor = EmeraldObsidian)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { onReviewWithdrawal(w, false) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    border = BorderStroke(1.dp, CoralCrimson)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, tint = CoralCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", color = CoralCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RepaymentScreen(
    data: CffgAppData,
    onSubmitRepayment: (WithdrawalRecord, Long, Long, PaymentMode, String, Boolean) -> Unit,
    onReviewRepayment: (RepaymentRecord, Boolean) -> Unit
) {
    val isAdmin = data.role == UserRole.ADMIN
    val openWithdrawals = data.withdrawals.mapNotNull { w ->
        val rem = CffgCalculations.remainingPrincipalForWithdrawal(w, data.repayments)
        if (w.statusEnum == ApprovalStatus.APPROVED && rem > 0L) w to rem else null
    }

    var selectedWithdrawalId by remember(openWithdrawals) {
        mutableStateOf(openWithdrawals.firstOrNull()?.first?.id)
    }
    val activePair = openWithdrawals.firstOrNull { it.first.id == selectedWithdrawalId } ?: openWithdrawals.firstOrNull()

    var amountStr by remember(activePair?.first?.id) {
        mutableStateOf(activePair?.second?.toString() ?: "")
    }
    var paymentMode by remember { mutableStateOf(PaymentMode.UPI_UTR) }
    var utrRef by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Principal-Only Repayment (0% Interest)", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                Text(
                    "Repayments apply strictly to principal balance with zero interest charges.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (activePair != null) {
            item {
                Text("Select Open Loan / Emergency Withdrawal", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    openWithdrawals.forEach { (w, rem) ->
                        FilterChip(
                            selected = w.id == activePair.first.id,
                            onClick = {
                                selectedWithdrawalId = w.id
                                amountStr = rem.toString()
                            },
                            label = { Text("${w.memberName} (${CffgCalculations.formatRupees(rem)} left)") }
                        )
                    }
                }
            }
            item {
                val (w, rem) = activePair
                val enteredAmt = amountStr.toLongOrNull() ?: 0L
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "${w.memberName} • Remaining Principal: ${CffgCalculations.formatRupees(rem)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaymentMode.entries.forEach { m ->
                                FilterChip(
                                    selected = paymentMode == m,
                                    onClick = { paymentMode = m },
                                    label = { Text(m.label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Repayment Amount (max ₹$rem)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = enteredAmt > rem,
                            supportingText = if (enteredAmt > rem) {
                                { Text("Cannot exceed remaining principal balance (₹$rem)") }
                            } else null,
                            modifier = Modifier.fillMaxWidth().testTag("repayment_amount_input")
                        )
                        if (paymentMode == PaymentMode.UPI_UTR) {
                            OutlinedTextField(
                                value = utrRef,
                                onValueChange = { utrRef = it },
                                label = { Text("UPI UTR Reference *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("repayment_utr_input")
                            )
                        }
                        Button(
                            onClick = {
                                onSubmitRepayment(w, rem, enteredAmt, paymentMode, utrRef, isAdmin)
                                utrRef = ""
                            },
                            enabled = enteredAmt in 1L..rem &&
                                (paymentMode != PaymentMode.UPI_UTR || utrRef.trim().length >= 4),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_repayment_button")
                        ) {
                            Text(if (isAdmin) "Approve & Record Repayment" else "Submit Repayment for Approval")
                        }
                    }
                }
            }
        } else {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.CurrencyRupee,
                    title = "No Outstanding Principal",
                    message = "There are currently no approved withdrawals with a remaining principal balance."
                )
            }
        }

        item {
            Text("Repayment Ledger (${data.repayments.size})", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
        }
        items(data.repayments, key = { it.id }) { rep ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PineCard),
                border = BorderStroke(1.dp, EmeraldBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rep.memberName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${rep.groupName} • ${rep.paymentModeEnum.label}" +
                                    if (rep.utrReference.isNotBlank()) " • UTR: ${rep.utrReference}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                CffgCalculations.formatTimestamp(rep.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(CffgCalculations.formatRupees(rep.amount), style = MaterialTheme.typography.titleMedium, color = EmeraldSage, fontWeight = FontWeight.Bold)
                            ApprovalStatusBadge(rep.statusEnum)
                        }
                    }
                    if (isAdmin && rep.statusEnum == ApprovalStatus.PENDING) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onReviewRepayment(rep, true) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage, contentColor = EmeraldObsidian)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { onReviewRepayment(rep, false) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                border = BorderStroke(1.dp, CoralCrimson)
                            ) { Text("Reject", color = CoralCrimson) }
                        }
                    }
                }
            }
        }
    }
}
