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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApprovalStatus
import com.example.data.model.UserRole
import com.example.domain.CffgCalculations
import com.example.export.ReportExporter
import com.example.export.ReportTable
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GroupSelectorRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MonthYearSelectorRow
import com.example.ui.components.TestModeBanner
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.PineCard
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.CffgAppData

@Composable
fun MonthlyReportsScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    selectedMonth: Int,
    selectedYear: Int,
    onSelectGroup: (String?) -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val monthContribs = data.contributions.filter { c ->
        (selectedGroupId == null || c.groupId == selectedGroupId) &&
            c.cycleMonth.toInt() == selectedMonth && c.cycleYear.toInt() == selectedYear
    }
    val monthPayouts = data.payouts.filter { p ->
        (selectedGroupId == null || p.groupId == selectedGroupId) &&
            p.payoutMonth.toInt() == selectedMonth && p.payoutYear.toInt() == selectedYear
    }
    val approvedCollected = monthContribs.filter { it.statusEnum == ApprovalStatus.APPROVED }.sumOf { it.amount }
    val pendingAmount = monthContribs.filter { it.statusEnum == ApprovalStatus.PENDING }.sumOf { it.amount }
    val payoutTotal = monthPayouts.sumOf { it.amount }

    val memberSummaries = data.members
        .filter { selectedGroupId == null || it.groupId == selectedGroupId }
        .map { m ->
            CffgCalculations.computeMemberSummary(m, data.contributions, data.payouts, data.withdrawals, data.repayments)
        }

    val reportTable = ReportTable(
        title = "Monthly Financial Statement — ${CffgCalculations.monthYearLabel(selectedMonth.toLong(), selectedYear.toLong())}",
        subtitle = data.groups.firstOrNull { it.id == selectedGroupId }?.name ?: "All BC Groups",
        summaryLines = listOf(
            "Approved Monthly Collection: ${CffgCalculations.formatRupees(approvedCollected)}",
            "Pending Collection: ${CffgCalculations.formatRupees(pendingAmount)}",
            "BC Payouts Distributed: ${CffgCalculations.formatRupees(payoutTotal)}"
        ),
        headers = listOf("Member", "Group", "Amount", "Mode/Ref", "Status"),
        rows = monthContribs.map { c ->
            listOf(
                c.memberName,
                c.groupName,
                CffgCalculations.formatRupees(c.amount),
                c.utrReference.ifBlank { c.paymentModeEnum.label },
                c.statusEnum.label
            )
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Monthly Financial Reports", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }
        item {
            GroupSelectorRow(groups = data.groups, selectedGroupId = selectedGroupId, includeAllOption = true, onSelect = onSelectGroup)
        }
        item {
            MonthYearSelectorRow(selectedMonth = selectedMonth, selectedYear = selectedYear, onSelectMonthYear = onSelectMonthYear)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Collected", CffgCalculations.formatRupees(approvedCollected), Icons.Filled.Assessment, EmeraldSage, modifier = Modifier.weight(1f))
                KpiMetricCard("BC Payouts", CffgCalculations.formatRupees(payoutTotal), Icons.Filled.Description, BurnishedGold, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        ReportExporter.exportPdfAndShare(context, "cffg_monthly_${selectedMonth}_${selectedYear}", reportTable)
                            .onFailure { onFeedback(it.localizedMessage ?: "PDF export failed") }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_monthly_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export PDF")
                }
                OutlinedButton(
                    onClick = {
                        ReportExporter.exportCsvAndShare(context, "cffg_monthly_${selectedMonth}_${selectedYear}", reportTable)
                            .onFailure { onFeedback(it.localizedMessage ?: "CSV export failed") }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_monthly_csv_btn"),
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV", color = ChampagneGold)
                }
            }
        }

        item {
            Text("Member-Wise Standing (${memberSummaries.size})", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
        }
        if (memberSummaries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Assessment,
                    title = "No Member Records",
                    message = "Member contribution, payout, and loan summaries will appear here."
                )
            }
        } else {
            items(memberSummaries, key = { it.member.id }) { s ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PineCard),
                    border = BorderStroke(1.dp, EmeraldBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${s.member.name} • ${s.member.groupName}", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                        Text(
                            "Contributed: ${CffgCalculations.formatRupees(s.totalContributed)}  |  BC Payouts: ${CffgCalculations.formatRupees(s.totalPayoutsReceived)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Withdrawn: ${CffgCalculations.formatRupees(s.totalApprovedWithdrawals)}  |  Repaid: ${CffgCalculations.formatRupees(s.totalApprovedRepayments)}  |  Due: ${CffgCalculations.formatRupees(s.remainingLoanBalance)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun YearlyReportsScreen(
    data: CffgAppData,
    selectedGroupId: String?,
    selectedYear: Int,
    onSelectGroup: (String?) -> Unit,
    onSelectYear: (Int) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val yearContribs = data.contributions.filter { c ->
        (selectedGroupId == null || c.groupId == selectedGroupId) && c.cycleYear.toInt() == selectedYear
    }
    val yearPayouts = data.payouts.filter { p ->
        (selectedGroupId == null || p.groupId == selectedGroupId) && p.payoutYear.toInt() == selectedYear
    }
    val yearTurns = data.turns.filter { t ->
        (selectedGroupId == null || t.groupId == selectedGroupId) && t.scheduledYear.toInt() == selectedYear
    }
    val yearWithdrawals = data.withdrawals.filter { w ->
        (selectedGroupId == null || w.groupId == selectedGroupId) && w.statusEnum == ApprovalStatus.APPROVED
    }
    val yearRepayments = data.repayments.filter { r ->
        (selectedGroupId == null || r.groupId == selectedGroupId) && r.statusEnum == ApprovalStatus.APPROVED
    }

    val totalCollected = yearContribs.filter { it.statusEnum == ApprovalStatus.APPROVED }.sumOf { it.amount }
    val totalDistributed = yearPayouts.sumOf { it.amount }
    val totalWithdrawn = yearWithdrawals.sumOf { it.amount }
    val totalRepaid = yearRepayments.sumOf { it.amount }

    val yearlyTable = ReportTable(
        title = "Yearly Financial & BC Turn Audit — $selectedYear",
        subtitle = data.groups.firstOrNull { it.id == selectedGroupId }?.name ?: "All BC Groups",
        summaryLines = listOf(
            "Total Collections ($selectedYear): ${CffgCalculations.formatRupees(totalCollected)}",
            "Total BC Payouts ($selectedYear): ${CffgCalculations.formatRupees(totalDistributed)}",
            "Total Approved Withdrawals: ${CffgCalculations.formatRupees(totalWithdrawn)}",
            "Total Principal Repaid: ${CffgCalculations.formatRupees(totalRepaid)}"
        ),
        headers = listOf("Month", "Collected", "BC Payouts", "Turns"),
        rows = (1..12).map { m ->
            val mCol = yearContribs.filter { it.cycleMonth.toInt() == m && it.statusEnum == ApprovalStatus.APPROVED }.sumOf { it.amount }
            val mPay = yearPayouts.filter { it.payoutMonth.toInt() == m }.sumOf { it.amount }
            val mTurns = yearTurns.filter { it.scheduledMonth.toInt() == m }.joinToString("/") { it.memberName }.ifBlank { "-" }
            listOf(
                CffgCalculations.monthName(m),
                CffgCalculations.formatRupees(mCol),
                CffgCalculations.formatRupees(mPay),
                mTurns
            )
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Yearly Financial Reports ($selectedYear)", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        }
        item {
            GroupSelectorRow(groups = data.groups, selectedGroupId = selectedGroupId, includeAllOption = true, onSelect = onSelectGroup)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = false, onClick = { onSelectYear(selectedYear - 1) }, label = { Text("${selectedYear - 1}") })
                FilterChip(selected = true, onClick = {}, label = { Text("Year $selectedYear") })
                FilterChip(selected = false, onClick = { onSelectYear(selectedYear + 1) }, label = { Text("${selectedYear + 1}") })
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard("Yearly Collection", CffgCalculations.formatRupees(totalCollected), Icons.Filled.Assessment, EmeraldSage, modifier = Modifier.weight(1f))
                    KpiMetricCard("Yearly Payouts", CffgCalculations.formatRupees(totalDistributed), Icons.Filled.Download, BurnishedGold, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard("Withdrawals", CffgCalculations.formatRupees(totalWithdrawn), Icons.Filled.Description, WarmAmber, modifier = Modifier.weight(1f))
                    KpiMetricCard("Repayments", CffgCalculations.formatRupees(totalRepaid), Icons.Filled.Description, EmeraldSage, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        ReportExporter.exportPdfAndShare(context, "cffg_yearly_$selectedYear", yearlyTable)
                            .onFailure { onFeedback(it.localizedMessage ?: "PDF export failed") }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_yearly_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export PDF")
                }
                OutlinedButton(
                    onClick = {
                        ReportExporter.exportCsvAndShare(context, "cffg_yearly_$selectedYear", yearlyTable)
                            .onFailure { onFeedback(it.localizedMessage ?: "CSV export failed") }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_yearly_csv_btn"),
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV", color = ChampagneGold)
                }
            }
        }

        item {
            Text("Month-by-Month Breakdown", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
        }
        items((1..12).toList()) { m ->
            val mCol = yearContribs.filter { it.cycleMonth.toInt() == m && it.statusEnum == ApprovalStatus.APPROVED }.sumOf { it.amount }
            val mPay = yearPayouts.filter { it.payoutMonth.toInt() == m }.sumOf { it.amount }
            val mTurns = yearTurns.filter { it.scheduledMonth.toInt() == m }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PineCard),
                border = BorderStroke(1.dp, EmeraldBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(CffgCalculations.monthName(m), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        if (mTurns.isNotEmpty()) {
                            Text(
                                "Turns: ${mTurns.joinToString(", ") { "${it.memberName} (${it.statusEnum.label})" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("In: ${CffgCalculations.formatRupees(mCol)}", style = MaterialTheme.typography.bodySmall, color = EmeraldSage, fontWeight = FontWeight.Bold)
                        Text("Out: ${CffgCalculations.formatRupees(mPay)}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    data: CffgAppData,
    userEmail: String,
    onUpdateGlobalSettings: (Long, String) -> Unit,
    onSeedSampleData: () -> Unit,
    onSignOut: () -> Unit
) {
    val isAdmin = data.role == UserRole.ADMIN
    var defaultRateStr by remember(data.settings.defaultMonthlyContribution) {
        mutableStateOf(data.settings.defaultMonthlyContribution.toString())
    }
    var upiLabel by remember(data.settings.upiMerchantLabel) {
        mutableStateOf(data.settings.upiMerchantLabel)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings & Security", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
        TestModeBanner()

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PineCard),
            border = BorderStroke(1.dp, EmeraldBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.brand_full_title), style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                Text(stringResource(R.string.brand_tagline_hi), style = MaterialTheme.typography.bodyMedium, color = BurnishedGold)
                HorizontalDivider(color = EmeraldBorder, modifier = Modifier.padding(vertical = 6.dp))
                Text("Signed in: $userEmail", style = MaterialTheme.typography.bodySmall)
                Text("Access Role: ${data.role.name}", style = MaterialTheme.typography.bodySmall, color = EmeraldSage, fontWeight = FontWeight.Bold)
            }
        }

        if (isAdmin) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PineCard),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Global Contribution Settings", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Text(
                        "Default monthly contribution is ₹1,000. Updating this applies only to future contributions; historical payment records remain unchanged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = defaultRateStr,
                        onValueChange = { defaultRateStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Global Default Monthly Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_global_amount_input")
                    )
                    OutlinedTextField(
                        value = upiLabel,
                        onValueChange = { upiLabel = it },
                        label = { Text("UPI Reference Instruction Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val amt = defaultRateStr.toLongOrNull() ?: 1000L
                            onUpdateGlobalSettings(amt, upiLabel)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_btn")
                    ) { Text("Save Global Settings") }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PineCard),
                border = BorderStroke(1.dp, EmeraldBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sample Testing Data", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Text(
                        "Populate sample BC groups, 6 members, contributions, turns, payout, and principal-only loan records for verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onSeedSampleData,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_seed_sample_btn"),
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load Sample Test Data", color = ChampagneGold)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_sign_out_btn"),
            border = BorderStroke(1.dp, CoralCrimson)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CoralCrimson)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.sign_out), color = CoralCrimson)
        }
    }
}
