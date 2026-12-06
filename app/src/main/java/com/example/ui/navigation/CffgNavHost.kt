package com.example.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.ui.components.CffgTopBar
import com.example.ui.screens.AddMemberScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.BcCollectionScreen
import com.example.ui.screens.BcPayoutHistoryScreen
import com.example.ui.screens.BcTurnManagementScreen
import com.example.ui.screens.FundWithdrawalScreen
import com.example.ui.screens.GroupManagementScreen
import com.example.ui.screens.MemberDashboardScreen
import com.example.ui.screens.MemberListScreen
import com.example.ui.screens.MonthlyContributionScreen
import com.example.ui.screens.MonthlyReportsScreen
import com.example.ui.screens.PaymentHistoryScreen
import com.example.ui.screens.RepaymentScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UnlinkedAccountScreen
import com.example.ui.screens.YearlyReportsScreen
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldObsidian
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.GoldContainer
import com.example.ui.viewmodel.CffgAppData
import com.example.ui.viewmodel.CffgViewModel
import kotlinx.coroutines.launch

private data class NavMenuItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun CffgAuthenticatedShell(
    viewModel: CffgViewModel,
    userEmail: String,
    onSignOut: () -> Unit
) {
    val appDataUi by viewModel.appDataState.collectAsStateWithLifecycle()
    val selectedGroupId by viewModel.selectedGroupId.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    when (val state = appDataUi) {
        UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = ChampagneGold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Loading CFFG Vault...", color = ChampagneGold)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Unable to load data", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.resolveRole() }) { Text("Retry") }
                }
            }
        }
        is UiState.Success -> {
            val data = state.data
            if (data.role == UserRole.UNLINKED) {
                UnlinkedAccountScreen(
                    userEmail = userEmail,
                    onRetryRoleCheck = { viewModel.resolveRole() },
                    onSignOut = onSignOut
                )
            } else {
                CffgMainNavigation(
                    data = data,
                    userEmail = userEmail,
                    selectedGroupId = selectedGroupId,
                    selectedMonth = selectedMonth,
                    selectedYear = selectedYear,
                    isBusy = isBusy,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
private fun CffgMainNavigation(
    data: CffgAppData,
    userEmail: String,
    selectedGroupId: String?,
    selectedMonth: Int,
    selectedYear: Int,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    viewModel: CffgViewModel,
    onSignOut: () -> Unit
) {
    val isAdmin = data.role == UserRole.ADMIN
    val startRoute = if (isAdmin) AppRoutes.ROUTE_ADMIN_DASHBOARD else AppRoutes.ROUTE_MEMBER_DASHBOARD
    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: startRoute
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val drawerItems = remember(isAdmin) {
        if (isAdmin) {
            listOf(
                NavMenuItem(AppRoutes.ROUTE_ADMIN_DASHBOARD, "Admin Dashboard", Icons.Filled.Dashboard),
                NavMenuItem(AppRoutes.ROUTE_GROUP_MANAGEMENT, "Group Management", Icons.Filled.AccountBalance),
                NavMenuItem(AppRoutes.ROUTE_MEMBER_LIST, "Member List", Icons.Filled.Groups),
                NavMenuItem(AppRoutes.ROUTE_ADD_MEMBER, "Add Member", Icons.Filled.PersonAdd),
                NavMenuItem(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION, "Monthly Contribution", Icons.Filled.CurrencyRupee),
                NavMenuItem(AppRoutes.ROUTE_BC_COLLECTION, "BC Collection", Icons.Filled.Savings),
                NavMenuItem(AppRoutes.ROUTE_PAYMENT_HISTORY, "Payment History", Icons.AutoMirrored.Filled.ReceiptLong),
                NavMenuItem(AppRoutes.ROUTE_BC_TURN_MANAGEMENT, "BC Turn Management", Icons.Filled.Autorenew),
                NavMenuItem(AppRoutes.ROUTE_BC_PAYOUT_HISTORY, "BC Payout History", Icons.Filled.Payments),
                NavMenuItem(AppRoutes.ROUTE_FUND_WITHDRAWAL, "Fund Withdrawal", Icons.Filled.AccountBalanceWallet),
                NavMenuItem(AppRoutes.ROUTE_REPAYMENT, "Repayment", Icons.Filled.CurrencyRupee),
                NavMenuItem(AppRoutes.ROUTE_MONTHLY_REPORTS, "Monthly Reports", Icons.Filled.Assessment),
                NavMenuItem(AppRoutes.ROUTE_YEARLY_REPORTS, "Yearly Reports", Icons.Filled.Description),
                NavMenuItem(AppRoutes.ROUTE_SETTINGS, "Settings", Icons.Filled.Settings)
            )
        } else {
            listOf(
                NavMenuItem(AppRoutes.ROUTE_MEMBER_DASHBOARD, "Member Dashboard", Icons.Filled.Dashboard),
                NavMenuItem(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION, "Monthly Contribution", Icons.Filled.CurrencyRupee),
                NavMenuItem(AppRoutes.ROUTE_PAYMENT_HISTORY, "Payment History", Icons.AutoMirrored.Filled.ReceiptLong),
                NavMenuItem(AppRoutes.ROUTE_BC_PAYOUT_HISTORY, "BC Payout History", Icons.Filled.Payments),
                NavMenuItem(AppRoutes.ROUTE_FUND_WITHDRAWAL, "Fund Withdrawal", Icons.Filled.AccountBalanceWallet),
                NavMenuItem(AppRoutes.ROUTE_REPAYMENT, "Repayment", Icons.Filled.CurrencyRupee),
                NavMenuItem(AppRoutes.ROUTE_SETTINGS, "Settings", Icons.Filled.Settings)
            )
        }
    }

    val bottomItems = remember(isAdmin) {
        if (isAdmin) {
            listOf(
                NavMenuItem(AppRoutes.ROUTE_ADMIN_DASHBOARD, "Dashboard", Icons.Filled.Dashboard),
                NavMenuItem(AppRoutes.ROUTE_BC_COLLECTION, "Collection", Icons.Filled.Savings),
                NavMenuItem(AppRoutes.ROUTE_BC_TURN_MANAGEMENT, "BC Turns", Icons.Filled.Autorenew),
                NavMenuItem(AppRoutes.ROUTE_MEMBER_LIST, "Members", Icons.Filled.Groups),
                NavMenuItem(AppRoutes.ROUTE_MONTHLY_REPORTS, "Reports", Icons.Filled.Assessment)
            )
        } else {
            listOf(
                NavMenuItem(AppRoutes.ROUTE_MEMBER_DASHBOARD, "Home", Icons.Filled.Dashboard),
                NavMenuItem(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION, "Pay", Icons.Filled.CurrencyRupee),
                NavMenuItem(AppRoutes.ROUTE_PAYMENT_HISTORY, "History", Icons.AutoMirrored.Filled.ReceiptLong),
                NavMenuItem(AppRoutes.ROUTE_FUND_WITHDRAWAL, "Withdraw", Icons.Filled.AccountBalanceWallet),
                NavMenuItem(AppRoutes.ROUTE_SETTINGS, "Settings", Icons.Filled.Settings)
            )
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(startRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currentTitle = drawerItems.firstOrNull { it.route == currentRoute }?.label ?: "CFFG"

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = ForestSurface
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cffg_logo),
                            contentDescription = "CFFG Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, BurnishedGold, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("CFFG", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                            Text(
                                stringResource(R.string.brand_tagline_hi),
                                style = MaterialTheme.typography.bodySmall,
                                color = BurnishedGold
                            )
                            Text(
                                if (isAdmin) "Super Admin" else "Member",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = EmeraldBorder, modifier = Modifier.padding(vertical = 8.dp))
                    drawerItems.forEach { item ->
                        NavigationDrawerItem(
                            label = { Text(item.label) },
                            selected = currentRoute == item.route,
                            icon = { Icon(item.icon, contentDescription = null) },
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTo(item.route)
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = GoldContainer,
                                selectedIconColor = ChampagneGold,
                                selectedTextColor = ChampagneGold
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = EmeraldObsidian,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        CffgTopBar(
                            title = currentTitle,
                            subtitle = if (isAdmin) "CFFG Super Admin" else "CFFG Member Portal",
                            showBack = currentRoute != startRoute && !useNavigationRail && bottomItems.none { it.route == currentRoute },
                            onBack = { navController.popBackStack() },
                            onOpenMenu = { scope.launch { drawerState.open() } }
                        )
                        if (isBusy) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = ChampagneGold
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = ForestSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            bottomItems.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = { navigateTo(item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag("bottom_nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = ForestSurface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            bottomItems.forEach { item ->
                                NavigationRailItem(
                                    selected = currentRoute == item.route,
                                    onClick = { navigateTo(item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = startRoute,
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxSize()
                        ) {
                            composable(AppRoutes.ROUTE_ADMIN_DASHBOARD) {
                                AdminDashboardScreen(
                                    data = data,
                                    selectedMonth = selectedMonth,
                                    selectedYear = selectedYear,
                                    onNavigate = { navigateTo(it) },
                                    onApproveContribution = { c, approve -> viewModel.reviewContribution(c, approve) },
                                    onApproveWithdrawal = { w, approve -> viewModel.reviewWithdrawal(w, approve) },
                                    onApproveRepayment = { r, approve -> viewModel.reviewRepayment(r, approve) },
                                    onSeedSampleData = { viewModel.seedSampleData() }
                                )
                            }
                            composable(AppRoutes.ROUTE_MEMBER_DASHBOARD) {
                                MemberDashboardScreen(
                                    data = data,
                                    onNavigate = { navigateTo(it) }
                                )
                            }
                            composable(AppRoutes.ROUTE_GROUP_MANAGEMENT) {
                                GroupManagementScreen(
                                    data = data,
                                    onCreateGroup = { name, desc, amt -> viewModel.createGroup(name, desc, amt) },
                                    onUpdateGroupRate = { gid, amt -> viewModel.updateGroupMonthlyRate(gid, amt) },
                                    onNavigate = { navigateTo(it) }
                                )
                            }
                            composable(AppRoutes.ROUTE_ADD_MEMBER) {
                                AddMemberScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onAddMember = { g, name, phone, email, notes, done ->
                                        viewModel.addMember(g, name, phone, email, notes, done)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(AppRoutes.ROUTE_MEMBER_LIST) {
                                MemberListScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onUpdateMember = { m, name, phone, email, notes, active ->
                                        viewModel.updateMember(m, name, phone, email, notes, active)
                                    },
                                    onNavigateAddMember = { navigateTo(AppRoutes.ROUTE_ADD_MEMBER) }
                                )
                            }
                            composable(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION) {
                                MonthlyContributionScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    selectedMonth = selectedMonth,
                                    selectedYear = selectedYear,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onSelectMonthYear = { m, y -> viewModel.selectMonthYear(m, y) },
                                    onUpdateGlobalRate = { amt, label -> viewModel.updateGlobalSettings(amt, label) },
                                    onRecordContribution = { g, mem, amt, m, y, mode, utr, rem, admin ->
                                        viewModel.recordContribution(g, mem, amt, m, y, mode, utr, rem, admin)
                                    }
                                )
                            }
                            composable(AppRoutes.ROUTE_PAYMENT_HISTORY) {
                                PaymentHistoryScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onReviewContribution = { c, approve -> viewModel.reviewContribution(c, approve) }
                                )
                            }
                            composable(AppRoutes.ROUTE_BC_TURN_MANAGEMENT) {
                                BcTurnManagementScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    selectedMonth = selectedMonth,
                                    selectedYear = selectedYear,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onSelectMonthYear = { m, y -> viewModel.selectMonthYear(m, y) },
                                    onScheduleTurn = { g, mem, ord, m, y, approve ->
                                        viewModel.scheduleBcTurn(g, mem, ord, m, y, approve)
                                    },
                                    onApproveTurn = { turn -> viewModel.approveBcTurn(turn) },
                                    onExecutePayout = { g, turn, amt, members ->
                                        viewModel.executeBcPayout(g, turn, amt, members)
                                    }
                                )
                            }
                            composable(AppRoutes.ROUTE_BC_COLLECTION) {
                                BcCollectionScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    selectedMonth = selectedMonth,
                                    selectedYear = selectedYear,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onSelectMonthYear = { m, y -> viewModel.selectMonthYear(m, y) },
                                    onReviewContribution = { c, approve -> viewModel.reviewContribution(c, approve) },
                                    onRecordForMember = { g, _ ->
                                        viewModel.selectGroup(g.id)
                                        navigateTo(AppRoutes.ROUTE_MONTHLY_CONTRIBUTION)
                                    }
                                )
                            }
                            composable(AppRoutes.ROUTE_BC_PAYOUT_HISTORY) {
                                BcPayoutHistoryScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    onSelectGroup = { viewModel.selectGroup(it) }
                                )
                            }
                            composable(AppRoutes.ROUTE_FUND_WITHDRAWAL) {
                                FundWithdrawalScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onSubmitWithdrawal = { g, mem, cat, amt, reason, admin ->
                                        viewModel.submitWithdrawal(g, mem, cat, amt, reason, admin)
                                    },
                                    onReviewWithdrawal = { w, approve -> viewModel.reviewWithdrawal(w, approve) }
                                )
                            }
                            composable(AppRoutes.ROUTE_REPAYMENT) {
                                RepaymentScreen(
                                    data = data,
                                    onSubmitRepayment = { w, rem, amt, mode, utr, admin ->
                                        viewModel.submitRepayment(w, rem, amt, mode, utr, admin)
                                    },
                                    onReviewRepayment = { r, approve -> viewModel.reviewRepayment(r, approve) }
                                )
                            }
                            composable(AppRoutes.ROUTE_MONTHLY_REPORTS) {
                                MonthlyReportsScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    selectedMonth = selectedMonth,
                                    selectedYear = selectedYear,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onSelectMonthYear = { m, y -> viewModel.selectMonthYear(m, y) },
                                    onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )
                            }
                            composable(AppRoutes.ROUTE_YEARLY_REPORTS) {
                                YearlyReportsScreen(
                                    data = data,
                                    selectedGroupId = selectedGroupId,
                                    selectedYear = selectedYear,
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onSelectYear = { y -> viewModel.selectMonthYear(selectedMonth, y) },
                                    onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )
                            }
                            composable(AppRoutes.ROUTE_SETTINGS) {
                                SettingsScreen(
                                    data = data,
                                    userEmail = userEmail,
                                    onUpdateGlobalSettings = { amt, label -> viewModel.updateGlobalSettings(amt, label) },
                                    onSeedSampleData = { viewModel.seedSampleData() },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
