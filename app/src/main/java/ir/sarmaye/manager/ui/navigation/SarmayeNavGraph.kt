package ir.sarmaye.manager.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.sarmaye.manager.ui.screens.customers.CustomerDetailScreen
import ir.sarmaye.manager.ui.screens.customers.CustomerFormScreen
import ir.sarmaye.manager.ui.screens.customers.CustomersScreen
import ir.sarmaye.manager.ui.screens.decision.DecisionScreen
import ir.sarmaye.manager.ui.screens.home.DashboardScreen
import ir.sarmaye.manager.ui.screens.investments.InvestmentFormScreen
import ir.sarmaye.manager.ui.screens.investments.InvestmentsScreen
import ir.sarmaye.manager.ui.screens.report.ImageReportScreen
import ir.sarmaye.manager.ui.screens.reports.ReportsScreen
import ir.sarmaye.manager.ui.screens.settings.SettingsScreen

sealed class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    data object Home : BottomTab("home", "خانه", Icons.Default.Home)
    data object Customers : BottomTab("customers", "مشتریان", Icons.Default.Group)
    data object Investments : BottomTab("investments", "دوره‌ها", Icons.Default.CalendarMonth)
    data object Reports : BottomTab("reports", "گزارش‌ها", Icons.Default.Assessment)
    data object Settings : BottomTab("settings", "تنظیمات", Icons.Default.Settings)
}

private val bottomTabs = listOf(
    BottomTab.Home,
    BottomTab.Customers,
    BottomTab.Investments,
    BottomTab.Reports,
    BottomTab.Settings
)

@Composable
fun SarmayeAppScaffold(
    deepLinkInvestmentId: Long?,
    onDeepLinkHandled: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    LaunchedEffect(deepLinkInvestmentId) {
        if (deepLinkInvestmentId != null && deepLinkInvestmentId > 0L) {
            navController.navigate("decision/$deepLinkInvestmentId/0")
            onDeepLinkHandled()
        }
    }

    val showBottomBar = bottomTabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomTab.Home.route,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() }
        ) {
            composable(BottomTab.Home.route) {
                DashboardScreen(
                    onAddInvestment = { navController.navigate("investment_form/0/0") },
                    onOpenDecision = { invId -> navController.navigate("decision/$invId/0") }
                )
            }

            composable(BottomTab.Customers.route) {
                CustomersScreen(
                    onAddCustomer = { navController.navigate("customer_form/0") },
                    onCustomerClick = { customerId -> navController.navigate("customer_detail/$customerId") }
                )
            }

            composable(BottomTab.Investments.route) {
                InvestmentsScreen(
                    onAddInvestment = { navController.navigate("investment_form/0/0") },
                    onEditInvestment = { invId -> navController.navigate("investment_form/$invId/0") },
                    onOpenDecision = { invId -> navController.navigate("decision/$invId/0") },
                    onEditDecision = { invId, txId -> navController.navigate("decision/$invId/$txId") },
                    onOpenImageReport = { txId -> navController.navigate("image_report/$txId") },
                    onOpenCustomer = { customerId -> navController.navigate("customer_detail/$customerId") }
                )
            }

            composable(BottomTab.Reports.route) {
                ReportsScreen(
                    onOpenCustomer = { customerId -> navController.navigate("customer_detail/$customerId") }
                )
            }

            composable(BottomTab.Settings.route) {
                SettingsScreen()
            }

            composable(
                route = "customer_form/{customerId}",
                arguments = listOf(navArgument("customerId") { type = NavType.LongType })
            ) { entry ->
                val customerId = entry.arguments?.getLong("customerId") ?: 0L
                CustomerFormScreen(
                    customerId = customerId,
                    onBack = { navController.popBackStack() },
                    onSavedOnly = { navController.popBackStack() },
                    onSavedAndAddInvestment = { savedCustomerId ->
                        navController.popBackStack()
                        navController.navigate("investment_form/0/$savedCustomerId")
                    }
                )
            }

            composable(
                route = "customer_detail/{customerId}",
                arguments = listOf(navArgument("customerId") { type = NavType.LongType })
            ) { entry ->
                val customerId = entry.arguments?.getLong("customerId") ?: 0L
                CustomerDetailScreen(
                    customerId = customerId,
                    onBack = { navController.popBackStack() },
                    onEditCustomer = { id -> navController.navigate("customer_form/$id") },
                    onAddInvestment = { cId -> navController.navigate("investment_form/0/$cId") },
                    onEditInvestment = { invId -> navController.navigate("investment_form/$invId/0") },
                    onOpenDecision = { invId -> navController.navigate("decision/$invId/0") },
                    onEditDecision = { invId, txId -> navController.navigate("decision/$invId/$txId") },
                    onOpenImageReport = { txId -> navController.navigate("image_report/$txId") }
                )
            }

            composable(
                route = "investment_form/{investmentId}/{customerId}",
                arguments = listOf(
                    navArgument("investmentId") { type = NavType.LongType },
                    navArgument("customerId") { type = NavType.LongType }
                )
            ) { entry ->
                val investmentId = entry.arguments?.getLong("investmentId") ?: 0L
                val customerId = entry.arguments?.getLong("customerId") ?: 0L
                InvestmentFormScreen(
                    investmentId = investmentId,
                    preselectedCustomerId = customerId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = "decision/{investmentId}/{txId}",
                arguments = listOf(
                    navArgument("investmentId") { type = NavType.LongType },
                    navArgument("txId") { type = NavType.LongType }
                )
            ) { entry ->
                val investmentId = entry.arguments?.getLong("investmentId") ?: 0L
                val txId = entry.arguments?.getLong("txId") ?: 0L
                DecisionScreen(
                    investmentId = investmentId,
                    editTransactionId = txId,
                    onBack = { navController.popBackStack() },
                    onSubmitted = { newTxId ->
                        navController.popBackStack()
                        navController.navigate("image_report/$newTxId")
                    }
                )
            }

            composable(
                route = "image_report/{transactionId}",
                arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
            ) { entry ->
                val txId = entry.arguments?.getLong("transactionId") ?: 0L
                ImageReportScreen(
                    transactionId = txId,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
