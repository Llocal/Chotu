package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ProductEntity
import com.example.ui.ShopViewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailBottomSheet
import com.example.ui.screens.RepairScreen
import com.example.ui.screens.RepairTabMode
import com.example.ui.theme.PhoneCareTheme

private object Routes {
    const val HOME = "home"
    const val CATALOG = "catalog"
    const val REPAIR = "repair"
    const val ADMIN = "admin"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TOP_DESTINATIONS = listOf(
    NavDestination(Routes.HOME, "होम", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(Routes.CATALOG, "कैटलॉग", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_catalog"),
    NavDestination(Routes.REPAIR, "रिपेयर", Icons.Filled.Build, Icons.Outlined.Build, "nav_repair"),
    NavDestination(Routes.ADMIN, "एडमिन", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhoneCareTheme {
                PhoneCareApp()
            }
        }
    }
}

@Composable
fun PhoneCareApp(
    viewModel: ShopViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val shopSettings by viewModel.shopSettings.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val catalogSearch by viewModel.catalogSearchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val allRepairs by viewModel.allRepairs.collectAsStateWithLifecycle()
    val jobSheetQuery by viewModel.jobSheetQuery.collectAsStateWithLifecycle()
    val trackedRepair by viewModel.trackedRepairOrder.collectAsStateWithLifecycle()
    val latestBookedOrder by viewModel.latestBookedOrder.collectAsStateWithLifecycle()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val allBills by viewModel.allBills.collectAsStateWithLifecycle()
    val latestGeneratedBill by viewModel.latestGeneratedBill.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var repairTabMode by remember { mutableStateOf(RepairTabMode.TRACKER) }
    var selectedProductForSheet by remember { mutableStateOf<ProductEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 900.dp),
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                shopSettings = shopSettings,
                                products = allProducts,
                                repairs = allRepairs,
                                onNavigateToCatalog = { category ->
                                    viewModel.selectCategory(category)
                                    navigateTopLevel(Routes.CATALOG)
                                },
                                onNavigateToRepairBooking = {
                                    repairTabMode = RepairTabMode.BOOKING
                                    navigateTopLevel(Routes.REPAIR)
                                },
                                onTrackJobSheet = { jobId ->
                                    viewModel.updateJobSheetQuery(jobId)
                                    repairTabMode = RepairTabMode.TRACKER
                                    navigateTopLevel(Routes.REPAIR)
                                },
                                onSelectProduct = { selectedProductForSheet = it },
                            )
                        }

                        composable(Routes.CATALOG) {
                            CatalogScreen(
                                products = filteredProducts,
                                searchQuery = catalogSearch,
                                selectedCategory = selectedCategory,
                                onSearchQueryChange = viewModel::updateCatalogSearch,
                                onCategorySelected = viewModel::selectCategory,
                                onProductClick = { selectedProductForSheet = it },
                            )
                        }

                        composable(Routes.REPAIR) {
                            RepairScreen(
                                activeMode = repairTabMode,
                                onModeChange = { repairTabMode = it },
                                jobSheetQuery = jobSheetQuery,
                                onJobSheetQueryChange = viewModel::updateJobSheetQuery,
                                trackedOrder = trackedRepair,
                                recentOrders = allRepairs,
                                latestBookedOrder = latestBookedOrder,
                                shopSettings = shopSettings,
                                onBookRepair = viewModel::bookRepair,
                                onClearBookedBanner = viewModel::clearLatestBookedOrder,
                            )
                        }

                        composable(Routes.ADMIN) {
                            AdminScreen(
                                products = allProducts,
                                repairs = allRepairs,
                                customers = allCustomers,
                                bills = allBills,
                                latestGeneratedBill = latestGeneratedBill,
                                shopSettings = shopSettings,
                                onSaveProduct = viewModel::saveProduct,
                                onAdjustStock = viewModel::adjustStock,
                                onDeleteProduct = viewModel::deleteProduct,
                                onUpdateRepairStatus = viewModel::updateRepairStatus,
                                onDeleteRepair = viewModel::deleteRepairOrder,
                                onSaveCustomer = viewModel::saveCustomer,
                                onDeleteCustomer = viewModel::deleteCustomer,
                                onCreateBill = viewModel::createBill,
                                onDeleteBill = viewModel::deleteBill,
                                onClearLatestBill = viewModel::clearLatestGeneratedBill,
                                onSaveShopSettings = viewModel::saveShopSettings,
                            )
                        }
                    }
                }
            }
        }
    }

    selectedProductForSheet?.let { product ->
        ProductDetailBottomSheet(
            product = product,
            shopSettings = shopSettings,
            onDismiss = { selectedProductForSheet = null },
        )
    }
}
