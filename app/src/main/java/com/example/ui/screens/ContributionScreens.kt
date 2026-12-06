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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.ContributionRecord
import com.example.data.model.MemberProfile
import com.example.data.model.PaymentMode
import com.example.data.model.UserRole
import com.example.domain.CffgCalculations
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GroupSelectorRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MonthYearSelectorRow
import com.example.ui.components.TestModeBanner
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldObsidian
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PineCard
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.CffgAppData

@Composable
fun MonthlyContributionScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    selectedMonth: Int,
    selectedYear: Int,
    onSelectGroup: (String?) -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onUpdateGlobalRate: (Long, String) -> Unit,
    onRecordContribution: (BcGroup, MemberProfile, Long, Int, Int, PaymentMode, String, String, Boolean) -> Unit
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

    var amountStr by remember(activeGroup?.id) {
        mutableStateOf((activeGroup?.monthlyAmount ?: data.settings.defaultMonthlyContribution).toString())
    }
    LaunchedEffect(activeGroup?.monthlyAmount) {
        if (activeGroup != null) amountStr = activeGroup.monthlyAmount.toString()
    }

    var paymentMode by remember { mutableStateOf(PaymentMode.UPI_UTR) }
    var utrRef by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    var globalRateInput by remember(data.settings.defaultMonthlyContribution) {
        mutableStateOf(data.settings.defaultMonthlyContribution.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Monthly Contribution", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        TestModeBanner()

        if (isAdmin) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PineCard),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Global Monthly Rate (Future Payments Only)", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Text(
                        "Current global default: ${CffgCalculations.formatRupees(data.settings.defaultMonthlyContribution)}. Old payment records never change.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = globalRateInput,
                            onValueChange = { globalRateInput = it.filter { c -> c.isDigit() } },
                            label = { Text("Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("global_rate_input")
                        )
                        Button(
                            onClick = {
                                val nextAmt = globalRateInput.toLongOrNull() ?: 1000L
                                onUpdateGlobalRate(nextAmt, data.settings.upiMerchantLabel)
                            },
                            modifier = Modifier.height(52.dp).testTag("update_global_rate_btn")
                        ) { Text("Apply") }
                    }
                }
            }
        }

        if (activeGroup == null || selectedMember == null) {
            EmptyStateCard(
                icon = Icons.Filled.CurrencyRupee,
                title = "No Active Group or Member",
                message = "Ensure a BC group has at least one active member before recording contributions."
            )
            return
        }

        GroupSelectorRow(groups = data.groups, selectedGroupId = activeGroup.id, onSelect = onSelectGroup)
        MonthYearSelectorRow(selectedMonth = selectedMonth, selectedYear = selectedYear, onSelectMonthYear = onSelectMonthYear)

        if (isAdmin) {
            Text("Select Member", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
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

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PineCard),
            border = BorderStroke(1.dp, EmeraldBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Record Installment • ${selectedMember.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMode.entries.forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Contribution Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contribution_amount_input")
                )
                if (paymentMode == PaymentMode.UPI_UTR) {
                    OutlinedTextField(
                        value = utrRef,
                        onValueChange = { utrRef = it },
                        label = { Text("UPI UTR / Reference Number *") },
                        placeholder = { Text("e.g. UTR4291008812") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contribution_utr_input")
                    )
                }
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: activeGroup.monthlyAmount
                        onRecordContribution(
                            activeGroup,
                            selectedMember,
                            amt,
                            selectedMonth,
                            selectedYear,
                            paymentMode,
                            utrRef,
                            remarks,
                            isAdmin
                        )
                        utrRef = ""
                        remarks = ""
                    },
                    enabled = (amountStr.toLongOrNull() ?: 0L) >= 100L &&
                        (paymentMode != PaymentMode.UPI_UTR || utrRef.trim().length >= 4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_contribution_button")
                ) {
                    Text(if (isAdmin) "Record & Approve Contribution" else "Submit for Admin Approval")
                }
            }
        }
    }
}

@Composable
fun PaymentHistoryScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    onSelectGroup: (String?) -> Unit,
    onReviewContribution: (ContributionRecord, Boolean) -> Unit
) {
    val isAdmin = data.role == UserRole.ADMIN
    var statusFilter by remember { mutableStateOf<ApprovalStatus?>(null) }

    val filtered = data.contributions.filter { c ->
        (selectedGroupId == null || c.groupId == selectedGroupId) &&
            (statusFilter == null || c.statusEnum == statusFilter)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Payment History (Immutable Ledger)", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }
        item {
            GroupSelectorRow(
                groups = data.groups,
                selectedGroupId = selectedGroupId,
                includeAllOption = true,
                onSelect = onSelectGroup
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${data.contributions.size})") })
                ApprovalStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No Payment Records",
                    message = "Recorded monthly contributions and UTR references will appear permanently here."
                )
            }
        } else {
            items(filtered, key = { it.id }) { c ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, EmeraldBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.memberName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "${c.groupName} • ${CffgCalculations.monthYearLabel(c.cycleMonth, c.cycleYear)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    CffgCalculations.formatRupees(c.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )
                                ApprovalStatusBadge(c.statusEnum)
                            }
                        }
                        Text(
                            "Mode: ${c.paymentModeEnum.label}" +
                                (if (c.utrReference.isNotBlank()) " • Ref: ${c.utrReference}" else "") +
                                "\nRecorded: ${CffgCalculations.formatTimestamp(c.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isAdmin && c.statusEnum == ApprovalStatus.PENDING) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onReviewContribution(c, true) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage, contentColor = EmeraldObsidian)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { onReviewContribution(c, false) },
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
fun BcCollectionScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    selectedMonth: Int,
    selectedYear: Int,
    onSelectGroup: (String?) -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onReviewContribution: (ContributionRecord, Boolean) -> Unit,
    onRecordForMember: (BcGroup, MemberProfile) -> Unit
) {
    val activeGroup = data.groups.firstOrNull { it.id == selectedGroupId } ?: data.groups.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("BC Collection Tracker", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }
        if (activeGroup == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Savings,
                    title = "No BC Groups Found",
                    message = "Create a BC group and add members to track monthly Paid and Unpaid statuses."
                )
            }
            return@LazyColumn
        }

        item {
            GroupSelectorRow(groups = data.groups, selectedGroupId = activeGroup.id, onSelect = onSelectGroup)
        }
        item {
            MonthYearSelectorRow(selectedMonth = selectedMonth, selectedYear = selectedYear, onSelectMonthYear = onSelectMonthYear)
        }

        val matrix = CffgCalculations.computePaidUnpaidForMonth(
            groupMembers = data.members,
            contributions = data.contributions,
            groupId = activeGroup.id,
            month = selectedMonth,
            year = selectedYear
        )
        val collectedThisMonth = matrix.paidMembers.sumOf { it.second.amount }
        val pendingThisMonth = matrix.pendingMembers.sumOf { it.second.amount }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Paid (${matrix.paidMembers.size})",
                    value = CffgCalculations.formatRupees(collectedThisMonth),
                    icon = Icons.Filled.CheckCircle,
                    accentColor = EmeraldSage,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Pending (${matrix.pendingMembers.size})",
                    value = CffgCalculations.formatRupees(pendingThisMonth),
                    icon = Icons.Filled.HourglassTop,
                    accentColor = WarmAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text("Unpaid Members (${matrix.unpaidMembers.size})", style = MaterialTheme.typography.titleMedium, color = CoralCrimson)
        }
        if (matrix.unpaidMembers.isEmpty()) {
            item {
                Text("All active members have paid or submitted for this month.", style = MaterialTheme.typography.bodySmall, color = EmeraldSage)
            }
        } else {
            items(matrix.unpaidMembers, key = { "unpaid_${it.id}" }) { m ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, CoralCrimson.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = CoralCrimson)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(m.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("Due: ${CffgCalculations.formatRupees(activeGroup.monthlyAmount)}", style = MaterialTheme.typography.bodySmall, color = CoralCrimson)
                            }
                        }
                        Button(
                            onClick = { onRecordForMember(activeGroup, m) },
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("Collect")
                        }
                    }
                }
            }
        }

        if (matrix.pendingMembers.isNotEmpty()) {
            item {
                Text("Awaiting Admin Approval (${matrix.pendingMembers.size})", style = MaterialTheme.typography.titleMedium, color = WarmAmber)
            }
            items(matrix.pendingMembers, key = { "pend_${it.second.id}" }) { (m, c) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.name, style = MaterialTheme.typography.titleSmall)
                            Text("${CffgCalculations.formatRupees(c.amount)} • ${c.utrReference.ifBlank { c.paymentModeEnum.label }}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onReviewContribution(c, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage, contentColor = EmeraldObsidian),
                                modifier = Modifier.height(44.dp)
                            ) { Text("Approve") }
                        }
                    }
                }
            }
        }

        item {
            Text("Paid Members (${matrix.paidMembers.size})", style = MaterialTheme.typography.titleMedium, color = EmeraldSage)
        }
        items(matrix.paidMembers, key = { "paid_${it.second.id}" }) { (m, c) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PineCard),
                border = BorderStroke(1.dp, EmeraldBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${c.paymentModeEnum.label} • ${CffgCalculations.formatTimestamp(c.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(CffgCalculations.formatRupees(c.amount), style = MaterialTheme.typography.titleSmall, color = EmeraldSage, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
