package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.example.data.model.MemberProfile
import com.example.domain.CffgCalculations
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GroupSelectorRow
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrimsonBadgeBg
import com.example.ui.theme.EmeraldBadgeBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PineCard
import com.example.ui.viewmodel.CffgAppData

@Composable
fun GroupManagementScreen(
    data: CffgAppData,
    onCreateGroup: (String, String, Long) -> Unit,
    onUpdateGroupRate: (String, Long) -> Unit,
    onNavigate: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var rateTargetGroup by remember { mutableStateOf<BcGroup?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BC Groups (${data.groups.size})", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                    Text(
                        "Create unlimited BC groups with independent cycles and monthly amounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.height(48.dp).testTag("create_group_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Group")
                }
            }
        }

        if (data.groups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.AccountBalance,
                    title = "No BC Groups Created",
                    message = "Create your first CFFG savings group to start onboarding members and monthly contributions.",
                    actionLabel = "Create BC Group",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(data.groups, key = { it.id }) { group ->
                val groupMemberCount = data.members.count { it.groupId == group.id && it.active }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, EmeraldBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(group.name, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                                if (group.description.isNotBlank()) {
                                    Text(group.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            StatusPill(group.statusEnum.label, EmeraldBadgeBg, EmeraldSage)
                        }
                        HorizontalDivider(color = EmeraldBorder)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricMini("Monthly Rate", CffgCalculations.formatRupees(group.monthlyAmount))
                            MetricMini("Cycle", "#${group.currentCycle}")
                            MetricMini("Members", "$groupMemberCount")
                            MetricMini("Remaining", CffgCalculations.formatRupees(group.remainingFund))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { rateTargetGroup = group },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
                            ) {
                                Text("Change Rate", color = ChampagneGold)
                            }
                            Button(
                                onClick = { onNavigate(AppRoutes.ROUTE_ADD_MEMBER) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Add Member")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf(data.settings.defaultMonthlyContribution.toString()) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create BC Group", color = ChampagneGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Group Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("group_name_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Monthly Contribution (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: data.settings.defaultMonthlyContribution
                        onCreateGroup(name, desc, amt)
                        showCreateDialog = false
                    },
                    enabled = name.trim().length >= 2
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    rateTargetGroup?.let { target ->
        var amountStr by remember(target.id) { mutableStateOf(target.monthlyAmount.toString()) }
        AlertDialog(
            onDismissRequest = { rateTargetGroup = null },
            title = { Text("Future Monthly Rate", color = ChampagneGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "New amount applies ONLY to future contributions for ${target.name}. Old payment records remain untouched.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Monthly Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: target.monthlyAmount
                        onUpdateGroupRate(target.id, amt)
                        rateTargetGroup = null
                    }
                ) { Text("Save Rate") }
            },
            dismissButton = {
                TextButton(onClick = { rateTargetGroup = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AddMemberScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    onSelectGroup: (String?) -> Unit,
    onAddMember: (BcGroup, String, String, String, String, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val activeGroup = data.groups.firstOrNull { it.id == selectedGroupId } ?: data.groups.firstOrNull()
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Onboard Member", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        if (activeGroup == null) {
            EmptyStateCard(
                icon = Icons.Filled.AccountBalance,
                title = "Create a BC Group First",
                message = "Members belong to a BC group. Create a group in Group Management before adding members."
            )
            return
        }

        GroupSelectorRow(groups = data.groups, selectedGroupId = activeGroup.id, onSelect = onSelectGroup)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PineCard),
            border = BorderStroke(1.dp, EmeraldBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' } },
                    label = { Text("Mobile Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_phone_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email (for member self-login)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_email_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Profile Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAddMember(activeGroup, name, phone, email, notes) {
                            name = ""
                            phone = ""
                            email = ""
                            notes = ""
                            onBack()
                        }
                    },
                    enabled = name.trim().length >= 2 && phone.trim().length >= 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_member_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Member to ${activeGroup.name}")
                }
            }
        }
    }
}

@Composable
fun MemberListScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    onSelectGroup: (String?) -> Unit,
    onUpdateMember: (MemberProfile, String, String, String, String, Boolean) -> Unit,
    onNavigateAddMember: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var inspectMember by remember { mutableStateOf<MemberProfile?>(null) }
    var editMember by remember { mutableStateOf<MemberProfile?>(null) }

    val filtered = data.members.filter { m ->
        (selectedGroupId == null || m.groupId == selectedGroupId) &&
            (search.isBlank() || m.name.contains(search, ignoreCase = true) || m.mobileNumber.contains(search))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Members (${filtered.size})", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                Button(
                    onClick = onNavigateAddMember,
                    modifier = Modifier.height(48.dp).testTag("member_list_add_btn")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add")
                }
            }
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
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Search by name or mobile") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("member_search_input")
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Group,
                    title = "No Members Found",
                    message = "Add members to your BC group or clear your search filter.",
                    actionLabel = "Add Member",
                    onAction = onNavigateAddMember
                )
            }
        } else {
            items(filtered, key = { it.id }) { member ->
                val summary = CffgCalculations.computeMemberSummary(
                    member = member,
                    contributions = data.contributions,
                    payouts = data.payouts,
                    withdrawals = data.withdrawals,
                    repayments = data.repayments
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectMember = member },
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, EmeraldBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(member.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${member.mobileNumber} • ${member.groupName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    label = if (member.active) "Active" else "Removed",
                                    background = if (member.active) EmeraldBadgeBg else CrimsonBadgeBg,
                                    foreground = if (member.active) EmeraldSage else CoralCrimson
                                )
                                IconButton(onClick = { editMember = member }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Member", tint = ChampagneGold)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricMini("Contributed", CffgCalculations.formatRupees(summary.totalContributed))
                            MetricMini("BC Payouts", CffgCalculations.formatRupees(summary.totalPayoutsReceived))
                            MetricMini("Loan Due", CffgCalculations.formatRupees(summary.remainingLoanBalance))
                        }
                    }
                }
            }
        }
    }

    inspectMember?.let { member ->
        val summary = CffgCalculations.computeMemberSummary(member, data.contributions, data.payouts, data.withdrawals, data.repayments)
        val memberContribs = data.contributions.filter { it.memberId == member.id }
        val memberPayouts = data.payouts.filter { it.memberId == member.id }
        val memberWithdrawals = data.withdrawals.filter { it.memberId == member.id }

        AlertDialog(
            onDismissRequest = { inspectMember = null },
            title = { Text("${member.name} — Profile & Ledger", color = ChampagneGold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Group: ${member.groupName} • Phone: ${member.mobileNumber}", style = MaterialTheme.typography.bodySmall)
                    if (member.memberEmail.isNotBlank()) {
                        Text("Email: ${member.memberEmail}", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(color = EmeraldBorder)
                    Text("Total Contributed: ${CffgCalculations.formatRupees(summary.totalContributed)}", fontWeight = FontWeight.Bold)
                    Text("BC Payouts Received: ${CffgCalculations.formatRupees(summary.totalPayoutsReceived)}")
                    Text("Approved Withdrawals: ${CffgCalculations.formatRupees(summary.totalApprovedWithdrawals)}")
                    Text("Principal Repaid: ${CffgCalculations.formatRupees(summary.totalApprovedRepayments)}")
                    Text("Remaining Loan Balance: ${CffgCalculations.formatRupees(summary.remainingLoanBalance)}", color = BurnishedGold)
                    Text("Net Member Standing: ${CffgCalculations.formatRupees(summary.netStanding)}", color = EmeraldSage)
                    HorizontalDivider(color = EmeraldBorder)
                    Text("Contribution History (${memberContribs.size})", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    memberContribs.take(5).forEach { c ->
                        Text(
                            "• ${CffgCalculations.monthYearLabel(c.cycleMonth, c.cycleYear)}: ${CffgCalculations.formatRupees(c.amount)} (${c.statusEnum.label})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("BC Payout & Withdrawal History (${memberPayouts.size + memberWithdrawals.size})", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    memberPayouts.take(3).forEach { p ->
                        Text("• BC Cycle ${p.cycleNumber} Payout: ${CffgCalculations.formatRupees(p.amount)}", style = MaterialTheme.typography.bodySmall)
                    }
                    memberWithdrawals.take(3).forEach { w ->
                        Text("• ${w.categoryEnum.label}: ${CffgCalculations.formatRupees(w.amount)} (${w.statusEnum.label})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectMember = null }) { Text("Close") }
            }
        )
    }

    editMember?.let { member ->
        var name by remember(member.id) { mutableStateOf(member.name) }
        var phone by remember(member.id) { mutableStateOf(member.mobileNumber) }
        var email by remember(member.id) { mutableStateOf(member.memberEmail) }
        var notes by remember(member.id) { mutableStateOf(member.notes) }
        var active by remember(member.id) { mutableStateOf(member.active) }

        AlertDialog(
            onDismissRequest = { editMember = null },
            title = { Text("Edit Member", color = ChampagneGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Active in Group (preserve history if off)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateMember(member, name, phone, email, notes, active)
                    editMember = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editMember = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricMini(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
    }
}
