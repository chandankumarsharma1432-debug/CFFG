package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApprovalStatus
import com.example.data.model.TurnStatus
import com.example.domain.CffgCalculations
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldHeroBanner
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.TestModeBanner
import com.example.ui.navigation.AppRoutes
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
fun AdminDashboardScreen(
    data: CffgAppData,
    selectedMonth: Int,
    selectedYear: Int,
    onNavigate: (String) -> Unit,
    onApproveContribution: (com.example.data.model.ContributionRecord, Boolean) -> Unit,
    onApproveWithdrawal: (com.example.data.model.WithdrawalRecord, Boolean) -> Unit,
    onApproveRepayment: (com.example.data.model.RepaymentRecord, Boolean) -> Unit,
    onSeedSampleData: () -> Unit
) {
    val metrics = CffgCalculations.computeDashboardMetrics(
        groups = data.groups,
        members = data.members,
        contributions = data.contributions,
        turns = data.turns,
        payouts = data.payouts,
        withdrawals = data.withdrawals,
        repayments = data.repayments,
        selectedMonth = selectedMonth,
        selectedYear = selectedYear
    )
    val pendingContribs = data.contributions.filter { it.statusEnum == ApprovalStatus.PENDING }
    val pendingWithdrawals = data.withdrawals.filter { it.statusEnum == ApprovalStatus.PENDING }
    val pendingRepayments = data.repayments.filter { it.statusEnum == ApprovalStatus.PENDING }
    val upcomingTurns = data.turns.filter { it.statusEnum != TurnStatus.COMPLETED }.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GoldHeroBanner(
                headline = "TOTAL GROUP BALANCE",
                amountText = CffgCalculations.formatRupees(metrics.totalGroupBalance),
                caption = "${stringResource(R.string.brand_tagline_hi)} • ${data.groups.size} Active BC Groups"
            )
        }

        item { TestModeBanner() }

        if (data.groups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Science,
                    title = "Ready to Test CFFG?",
                    message = "Load pre-configured sample BC groups, 6 members, contributions, turns, and loans to explore all workflows immediately.",
                    actionLabel = "Load Sample Test Data",
                    onAction = onSeedSampleData
                )
            }
        }

        // 7 Core Dashboard Metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Total Members",
                        value = "${metrics.totalMembers}",
                        icon = Icons.Filled.Groups,
                        accentColor = ChampagneGold,
                        onClick = { onNavigate(AppRoutes.ROUTE_MEMBER_LIST) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Monthly Collection",
                        value = CffgCalculations.formatRupees(metrics.totalMonthlyCollection),
                        icon = Icons.Filled.Savings,
                        accentColor = EmeraldSage,
                        subtitle = CffgCalculations.monthYearLabel(selectedMonth.toLong(), selectedYear.toLong()),
                        onClick = { onNavigate(AppRoutes.ROUTE_BC_COLLECTION) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Total BC Payouts",
                        value = CffgCalculations.formatRupees(metrics.totalBcPayouts),
                        icon = Icons.Filled.Payments,
                        accentColor = BurnishedGold,
                        onClick = { onNavigate(AppRoutes.ROUTE_BC_PAYOUT_HISTORY) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Pending Payments",
                        value = CffgCalculations.formatRupees(metrics.pendingPaymentsAmount),
                        icon = Icons.Filled.HourglassTop,
                        accentColor = WarmAmber,
                        subtitle = "${metrics.pendingPaymentsCount} awaiting approval",
                        onClick = { onNavigate(AppRoutes.ROUTE_BC_COLLECTION) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Upcoming BC Turns",
                        value = "${metrics.upcomingTurnsCount}",
                        icon = Icons.Filled.Autorenew,
                        accentColor = ChampagneGold,
                        onClick = { onNavigate(AppRoutes.ROUTE_BC_TURN_MANAGEMENT) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Pending Repayments",
                        value = CffgCalculations.formatRupees(metrics.pendingRepaymentsAmount),
                        icon = Icons.Filled.AccountBalanceWallet,
                        accentColor = CoralCrimson,
                        subtitle = "0% principal balance",
                        onClick = { onNavigate(AppRoutes.ROUTE_REPAYMENT) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Grid
        item {
            Text(
                text = "Quick Admin Controls",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Groups", Icons.Filled.AccountBalance, Modifier.weight(1f).testTag("qa_groups")) {
                        onNavigate(AppRoutes.ROUTE_GROUP_MANAGEMENT)
                    }
                    QuickActionTile("Add Member", Icons.Filled.PersonAdd, Modifier.weight(1f).testTag("qa_add_member")) {
                        onNavigate(AppRoutes.ROUTE_ADD_MEMBER)
                    }
                    QuickActionTile("Collect", Icons.Filled.CurrencyRupee, Modifier.weight(1f).testTag("qa_collect")) {
                        onNavigate(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("BC Turns", Icons.Filled.Autorenew, Modifier.weight(1f).testTag("qa_turns")) {
                        onNavigate(AppRoutes.ROUTE_BC_TURN_MANAGEMENT)
                    }
                    QuickActionTile("Withdrawals", Icons.Filled.AccountBalanceWallet, Modifier.weight(1f).testTag("qa_withdrawals")) {
                        onNavigate(AppRoutes.ROUTE_FUND_WITHDRAWAL)
                    }
                    QuickActionTile("Reports", Icons.Filled.Assessment, Modifier.weight(1f).testTag("qa_reports")) {
                        onNavigate(AppRoutes.ROUTE_MONTHLY_REPORTS)
                    }
                }
            }
        }

        // Upcoming Turns Preview
        if (upcomingTurns.isNotEmpty()) {
            item {
                Text(
                    text = "Upcoming BC Turns",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold
                )
            }
            items(upcomingTurns, key = { it.id }) { turn ->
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
                            Text(turn.memberName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${turn.groupName} • Cycle ${turn.cycleNumber} • Order #${turn.turnOrder}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onNavigate(AppRoutes.ROUTE_BC_TURN_MANAGEMENT) },
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text("Manage")
                        }
                    }
                }
            }
        }

        // Pending Approvals Queue
        if (pendingContribs.isNotEmpty() || pendingWithdrawals.isNotEmpty() || pendingRepayments.isNotEmpty()) {
            item {
                Text(
                    text = "Pending Transaction Approvals",
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmAmber
                )
            }
            items(pendingContribs, key = { "pc_${it.id}" }) { c ->
                PendingApprovalRow(
                    title = "Contribution • ${c.memberName}",
                    subtitle = "${c.groupName} • ${CffgCalculations.monthYearLabel(c.cycleMonth, c.cycleYear)} • ${c.paymentModeEnum.label}" +
                        if (c.utrReference.isNotBlank()) " • UTR: ${c.utrReference}" else "",
                    amount = CffgCalculations.formatRupees(c.amount),
                    onApprove = { onApproveContribution(c, true) },
                    onReject = { onApproveContribution(c, false) }
                )
            }
            items(pendingWithdrawals, key = { "pw_${it.id}" }) { w ->
                PendingApprovalRow(
                    title = "${w.categoryEnum.label} Request • ${w.memberName}",
                    subtitle = "${w.groupName} • ${w.reason}",
                    amount = CffgCalculations.formatRupees(w.amount),
                    onApprove = { onApproveWithdrawal(w, true) },
                    onReject = { onApproveWithdrawal(w, false) }
                )
            }
            items(pendingRepayments, key = { "pr_${it.id}" }) { r ->
                PendingApprovalRow(
                    title = "Principal Repayment • ${r.memberName}",
                    subtitle = "${r.groupName} • ${r.paymentModeEnum.label}" +
                        if (r.utrReference.isNotBlank()) " • UTR: ${r.utrReference}" else "",
                    amount = CffgCalculations.formatRupees(r.amount),
                    onApprove = { onApproveRepayment(r, true) },
                    onReject = { onApproveRepayment(r, false) }
                )
            }
        }
    }
}

@Composable
fun MemberDashboardScreen(
    data: CffgAppData,
    onNavigate: (String) -> Unit
) {
    val primaryMember = data.members.firstOrNull()
    val totalContributed = data.contributions
        .filter { it.statusEnum == ApprovalStatus.APPROVED }
        .sumOf { it.amount }
    val pendingContribs = data.contributions
        .filter { it.statusEnum == ApprovalStatus.PENDING }
        .sumOf { it.amount }
    val totalPayouts = data.payouts.sumOf { it.amount }
    val totalWithdrawn = data.withdrawals
        .filter { it.statusEnum == ApprovalStatus.APPROVED }
        .sumOf { it.amount }
    val totalRepaid = data.repayments
        .filter { it.statusEnum == ApprovalStatus.APPROVED }
        .sumOf { it.amount }
    val remainingLoan = (totalWithdrawn - totalRepaid).coerceAtLeast(0L)
    val nextTurn = data.turns.firstOrNull { it.statusEnum != TurnStatus.COMPLETED }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GoldHeroBanner(
                headline = "MY TOTAL CONTRIBUTIONS",
                amountText = CffgCalculations.formatRupees(totalContributed),
                caption = "${primaryMember?.name ?: "Member"} • ${data.groups.size} Group(s) • ${stringResource(R.string.brand_tagline_hi)}"
            )
        }

        item { TestModeBanner() }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "BC Payouts Received",
                    value = CffgCalculations.formatRupees(totalPayouts),
                    icon = Icons.Filled.Payments,
                    accentColor = BurnishedGold,
                    onClick = { onNavigate(AppRoutes.ROUTE_BC_PAYOUT_HISTORY) },
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Loan Balance (0%)",
                    value = CffgCalculations.formatRupees(remainingLoan),
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = if (remainingLoan > 0) CoralCrimson else EmeraldSage,
                    onClick = { onNavigate(AppRoutes.ROUTE_REPAYMENT) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Pending Approval",
                    value = CffgCalculations.formatRupees(pendingContribs),
                    icon = Icons.Filled.HourglassTop,
                    accentColor = WarmAmber,
                    onClick = { onNavigate(AppRoutes.ROUTE_PAYMENT_HISTORY) },
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Next BC Turn",
                    value = if (nextTurn != null) "Order #${nextTurn.turnOrder}" else "Not Queued",
                    icon = Icons.Filled.Schedule,
                    accentColor = ChampagneGold,
                    subtitle = nextTurn?.let {
                        "Cycle ${it.cycleNumber} • ${CffgCalculations.monthYearLabel(it.scheduledMonth, it.scheduledYear)}"
                    } ?: "Awaiting Admin schedule"
                )
            }
        }

        item {
            Text(
                text = "Member Actions",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionTile("Pay Monthly", Icons.Filled.AddCircle, Modifier.weight(1f).testTag("member_qa_pay")) {
                    onNavigate(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION)
                }
                QuickActionTile("Withdraw", Icons.Filled.AccountBalanceWallet, Modifier.weight(1f).testTag("member_qa_withdraw")) {
                    onNavigate(AppRoutes.ROUTE_FUND_WITHDRAWAL)
                }
                QuickActionTile("Repay Loan", Icons.Filled.CurrencyRupee, Modifier.weight(1f).testTag("member_qa_repay")) {
                    onNavigate(AppRoutes.ROUTE_REPAYMENT)
                }
            }
        }

        item {
            Text(
                text = "Recent Personal Payments",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold
            )
        }
        if (data.contributions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No Payments Yet",
                    message = "Submit your monthly contribution with manual cash or UPI UTR reference.",
                    actionLabel = "Record Payment",
                    onAction = { onNavigate(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION) }
                )
            }
        } else {
            items(data.contributions.take(5), key = { it.id }) { c ->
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
                            Text(
                                "${c.groupName} • ${CffgCalculations.monthYearLabel(c.cycleMonth, c.cycleYear)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${c.paymentModeEnum.label} • ${CffgCalculations.formatTimestamp(c.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                CffgCalculations.formatRupees(c.amount),
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            ApprovalStatusBadge(c.statusEnum)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = ChampagneGold, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun PendingApprovalRow(
    title: String,
    subtitle: String,
    amount: String,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PineCard),
        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(amount, style = MaterialTheme.typography.titleMedium, color = ChampagneGold, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSage, contentColor = EmeraldObsidian)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Approve", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Approve")
                }
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f).height(48.dp),
                    border = BorderStroke(1.dp, CoralCrimson)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Reject", tint = CoralCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reject", color = CoralCrimson)
                }
            }
        }
    }
}
