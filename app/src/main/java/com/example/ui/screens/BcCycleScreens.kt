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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import com.example.data.model.BcGroup
import com.example.data.model.BcTurn
import com.example.data.model.MemberProfile
import com.example.data.model.TurnStatus
import com.example.domain.CffgCalculations
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GroupSelectorRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MonthYearSelectorRow
import com.example.ui.components.TurnStatusBadge
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldObsidian
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PineCard
import com.example.ui.viewmodel.CffgAppData

@Composable
fun BcTurnManagementScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    selectedMonth: Int,
    selectedYear: Int,
    onSelectGroup: (String?) -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onScheduleTurn: (BcGroup, MemberProfile, Long, Int, Int, Boolean) -> Unit,
    onApproveTurn: (BcTurn) -> Unit,
    onExecutePayout: (BcGroup, BcTurn, Long, List<MemberProfile>) -> Unit
) {
    val activeGroup = data.groups.firstOrNull { it.id == selectedGroupId } ?: data.groups.firstOrNull()
    var payoutTargetTurn by remember { mutableStateOf<BcTurn?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("BC Turn Management", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }
        if (activeGroup == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Autorenew,
                    title = "No BC Groups",
                    message = "Create a BC group and add members to manage cycle turns."
                )
            }
            return@LazyColumn
        }

        item {
            GroupSelectorRow(groups = data.groups, selectedGroupId = activeGroup.id, onSelect = onSelectGroup)
        }

        val groupMembers = data.members.filter { it.groupId == activeGroup.id && it.active }
        val groupTurns = data.turns.filter { it.groupId == activeGroup.id }
        val currentCycleTurns = groupTurns.filter { it.cycleNumber == activeGroup.currentCycle }
        val eligibleMembers = CffgCalculations.eligibleMembersForTurn(
            groupMembers = groupMembers,
            turnsInCycle = currentCycleTurns,
            currentCycle = activeGroup.currentCycle
        )

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Current Cycle",
                    value = "Cycle ${activeGroup.currentCycle}",
                    icon = Icons.Filled.Autorenew,
                    accentColor = ChampagneGold,
                    subtitle = "${eligibleMembers.size} eligible left",
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Remaining Fund",
                    value = CffgCalculations.formatRupees(activeGroup.remainingFund),
                    icon = Icons.Filled.Payments,
                    accentColor = EmeraldSage,
                    subtitle = "Distributed: ${CffgCalculations.formatRupees(activeGroup.totalDistributed)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            MonthYearSelectorRow(selectedMonth = selectedMonth, selectedYear = selectedYear, onSelectMonthYear = onSelectMonthYear)
        }

        // Assign Turn Card (strictly excludes members who already got a turn in currentCycle)
        item {
            var chosenMemberId by remember(activeGroup.id, eligibleMembers) {
                mutableStateOf(eligibleMembers.firstOrNull()?.id)
            }
            val chosenMember = eligibleMembers.firstOrNull { it.id == chosenMemberId } ?: eligibleMembers.firstOrNull()
            val nextOrder = (currentCycleTurns.maxOfOrNull { it.turnOrder } ?: 0L) + 1L

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PineCard),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Assign Cycle ${activeGroup.currentCycle} Turn (#$nextOrder)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Text(
                        "Fairness Lock: Only members who have NOT received a turn in Cycle ${activeGroup.currentCycle} are eligible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (eligibleMembers.isEmpty()) {
                        Text(
                            "All active members are already assigned or completed for Cycle ${activeGroup.currentCycle}. Execute pending payouts to advance to Cycle ${activeGroup.currentCycle + 1}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSage
                        )
                    } else if (chosenMember != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            eligibleMembers.forEach { m ->
                                FilterChip(
                                    selected = m.id == chosenMember.id,
                                    onClick = { chosenMemberId = m.id },
                                    label = { Text(m.name) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onScheduleTurn(activeGroup, chosenMember, nextOrder, selectedMonth, selectedYear, true)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("assign_turn_button")
                        ) {
                            Text("Approve & Assign Turn to ${chosenMember.name}")
                        }
                    }
                }
            }
        }

        item {
            Text(
                "BC Turn Schedule (${groupTurns.size})",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold
            )
        }

        if (groupTurns.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Autorenew,
                    title = "No Turns Scheduled",
                    message = "Assign an eligible member above to start Cycle ${activeGroup.currentCycle}."
                )
            }
        } else {
            items(groupTurns, key = { it.id }) { turn ->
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
                                Text(
                                    "Cycle ${turn.cycleNumber} • Order #${turn.turnOrder} — ${turn.memberName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Scheduled: ${CffgCalculations.monthYearLabel(turn.scheduledMonth, turn.scheduledYear)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TurnStatusBadge(turn.statusEnum)
                        }
                        if (turn.statusEnum != TurnStatus.COMPLETED) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (turn.statusEnum == TurnStatus.SCHEDULED) {
                                    OutlinedButton(
                                        onClick = { onApproveTurn(turn) },
                                        modifier = Modifier.weight(1f).height(46.dp),
                                        border = BorderStroke(1.dp, BurnishedGold)
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Approve Turn", color = ChampagneGold)
                                    }
                                }
                                Button(
                                    onClick = { payoutTargetTurn = turn },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage, contentColor = EmeraldObsidian)
                                ) {
                                    Text("Release BC Payout")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val currentGroup = activeGroup
    if (payoutTargetTurn != null && currentGroup != null) {
        val turn = payoutTargetTurn!!
        val defaultPool = (currentGroup.monthlyAmount * currentGroup.activeMemberCount.coerceAtLeast(1L))
        var amountStr by remember(turn.id) { mutableStateOf(defaultPool.toString()) }
        val groupMembers = data.members.filter { it.groupId == currentGroup.id && it.active }

        AlertDialog(
            onDismissRequest = { payoutTargetTurn = null },
            title = { Text("Confirm BC Payout", color = ChampagneGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Release Cycle ${turn.cycleNumber} BC payout to ${turn.memberName}. Once recorded, this payout is permanent.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Payout Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: defaultPool
                        onExecutePayout(currentGroup, turn, amt, groupMembers)
                        payoutTargetTurn = null
                    },
                    enabled = (amountStr.toLongOrNull() ?: 0L) >= 100L
                ) { Text("Confirm Payout") }
            },
            dismissButton = {
                TextButton(onClick = { payoutTargetTurn = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun BcPayoutHistoryScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    onSelectGroup: (String?) -> Unit
) {
    val filtered = data.payouts.filter { p ->
        selectedGroupId == null || p.groupId == selectedGroupId
    }
    val totalDistributed = filtered.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("BC Payout History", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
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
            KpiMetricCard(
                title = "Total Distributed Payouts (${filtered.size})",
                value = CffgCalculations.formatRupees(totalDistributed),
                icon = Icons.Filled.Payments,
                accentColor = BurnishedGold
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Payments,
                    title = "No BC Payouts Yet",
                    message = "Completed BC cycle payouts will be permanently logged here."
                )
            }
        } else {
            items(filtered, key = { it.id }) { payout ->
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
                            Text(payout.memberName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${payout.groupName} • Cycle ${payout.cycleNumber} • ${CffgCalculations.monthYearLabel(payout.payoutMonth, payout.payoutYear)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Paid: ${CffgCalculations.formatTimestamp(payout.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            CffgCalculations.formatRupees(payout.amount),
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
