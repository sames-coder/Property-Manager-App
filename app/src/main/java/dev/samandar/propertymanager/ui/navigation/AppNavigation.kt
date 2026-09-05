// AppNavigation.kt
package dev.samandar.propertymanager.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import dev.samandar.propertymanager.ui.calendar.ui.screen.MonthlyCalendarScreen
import dev.samandar.propertymanager.ui.calendar.ui.viewmodel.MonthlyCalendarViewModel
import dev.samandar.propertymanager.ui.core.MainActivity
import dev.samandar.propertymanager.ui.propiska.ui.PropiskaScreen
import dev.samandar.propertymanager.ui.propiska.viewmodel.RegistrationViewModel
import dev.samandar.propertymanager.ui.screens.addScreen.AddScreen
import dev.samandar.propertymanager.ui.screens.addScreen.addPayment.AddPaymentScreen
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.AddRoomScreen
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.AddTenantScreen
import dev.samandar.propertymanager.ui.screens.dashboard.RoomDetail.RoomDetailScreen
import dev.samandar.propertymanager.ui.screens.dashboard.arxivScreen.ArxivScreen
import dev.samandar.propertymanager.ui.screens.dashboard.screen.DashboardScreen
import dev.samandar.propertymanager.ui.screens.houseDashboard.HouseScreen
import dev.samandar.propertymanager.ui.screens.tenant.TenantDetailsScreen
import dev.samandar.propertymanager.ui.screens.tenant.TenantListScreen
import dev.samandar.propertymanager.ui.screens.tetant.components.RegistrationEditDialog
import dev.samandar.propertymanager.ui.settings.screen.SettingsScreen
import dev.samandar.propertymanager.ui.settings.screen.SettingsViewModel
import dev.samandar.propertymanager.viewmodel.contract.PaymentViewModel
import dev.samandar.propertymanager.viewmodel.dashboard.DashboardViewModel
import dev.samandar.propertymanager.viewmodel.room.RoomListViewModel
import dev.samandar.propertymanager.viewmodel.tenant.TenantDetailsViewModel
import dev.samandar.propertymanager.viewmodel.tenant.TenantListViewModel
import java.util.Calendar

// ─────────────────────────────────────────────────────────────────────────────
//  ANIMATSIYA SOZLAMALARI — Material Motion uslubidagi silliq o'tishlar
// ─────────────────────────────────────────────────────────────────────────────

private const val NAV_DURATION = 380          // Standart sahifalar orasidagi o'tish
private const val ROOT_DURATION = 320         // House <-> Dashboard — enter davomiyligi
private const val ROOT_EXIT_DURATION = 220    // House <-> Dashboard — exit qisqaroq va tez tugaydi

// ── Enter uchun: sekinlashib joyiga o'tiradi (decelerate) ────────────────────
private val EnterEasing = FastOutSlowInEasing

// ── Exit uchun: tezlashib to'liq yo'qoladi (accelerate) — "osilib qolish"ni
//    oldini oladi. FAB, karta va boshqa elementlar tekis va tez g'oyib bo'ladi.
private val ExitEasing = FastOutLinearInEasing

// ── Standart (ichki) sahifalar uchun: yon tomondan siljib kirish ──────────────
private val defaultEnter: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
    fadeIn(tween(NAV_DURATION, easing = EnterEasing)) +
            slideInHorizontally(
                animationSpec = tween(NAV_DURATION, easing = EnterEasing),
                initialOffsetX = { it / 5 }
            )
}
private val defaultExit: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
    fadeOut(tween(ROOT_EXIT_DURATION, easing = ExitEasing)) +
            slideOutHorizontally(
                animationSpec = tween(NAV_DURATION, easing = ExitEasing),
                targetOffsetX = { -it / 6 }
            )
}
private val defaultPopEnter: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
    fadeIn(tween(NAV_DURATION, easing = EnterEasing)) +
            slideInHorizontally(
                animationSpec = tween(NAV_DURATION, easing = EnterEasing),
                initialOffsetX = { -it / 6 }
            )
}
private val defaultPopExit: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
    fadeOut(tween(ROOT_EXIT_DURATION, easing = ExitEasing)) +
            slideOutHorizontally(
                animationSpec = tween(NAV_DURATION, easing = ExitEasing),
                targetOffsetX = { it / 5 }
            )
}

// ── House <-> Dashboard: bottom bar paydo bo'lgani uchun faqat FADE ───────────
// ✅ TUZATISH: exit uchun ExitEasing (accelerate) — FAB va boshqa elementlar
// tekis tezlashib g'oyib bo'ladi, "sekin osilib qolish" effekti yo'qoladi.
// Enter esa EnterEasing (decelerate) bilan yumshoq paydo bo'ladi.
private val rootEnter: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
    fadeIn(tween(ROOT_DURATION, easing = EnterEasing))
}
private val rootExit: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
    fadeOut(tween(ROOT_EXIT_DURATION, easing = ExitEasing))
}


@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    paddingValues: PaddingValues,
    settingsViewModel: SettingsViewModel,
) {

    val context = LocalContext.current

    NavHost(
        navController = navController,
        startDestination = Screen.House.route,
        modifier = modifier,
        enterTransition = defaultEnter,
        exitTransition = defaultExit,
        popEnterTransition = defaultPopEnter,
        popExitTransition = defaultPopExit,
    ) {

        // ── 0. House — xonadonlar ro'yxati ────────────────────────
        composable(
            route = Screen.House.route,
            enterTransition = rootEnter,
            exitTransition = rootExit,
            popEnterTransition = rootEnter,
            popExitTransition = rootExit,
        ) {
            HouseScreen(
                onHouseClick = { houseId ->
                    navController.navigate(Screen.Dashboard.createRoute(houseId))
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        // ── 1. Dashboard — houseId ga bog'liq ─────────────────────
        composable(
            route = Screen.Dashboard.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType }
            ),
            enterTransition = rootEnter,
            exitTransition = rootExit,
            popEnterTransition = rootEnter,
            popExitTransition = rootExit,
        ) { backStackEntry ->
            val houseId = backStackEntry.arguments?.getInt("houseId") ?: return@composable

            val dashboardViewModel: DashboardViewModel = hiltViewModel(backStackEntry)
            val roomListViewModel: RoomListViewModel = hiltViewModel(backStackEntry)

            val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

            DashboardScreen(
                houseId = houseId,
                dashboardViewModel = dashboardViewModel,
                roomListViewModel = roomListViewModel,
                onNavigateToRoomDetail = { roomId ->
                    navController.navigate(
                        Screen.RoomDetail.createRoute(
                            houseId = houseId,
                            roomId = roomId,
                            year = uiState.selectedYear,
                            month = uiState.selectedMonth
                        )
                    )
                },
                onNavigateToPropiska = {
                    navController.navigate(Screen.Propiska.createRoute(houseId))
                },
                onNavigateBackToHouses = {
                    navController.popBackStack(Screen.House.route, inclusive = false)
                },
                navController = navController
            )
        }

        // ── 2. Room Detail ───────────────────────────────────────
        composable(
            route = Screen.RoomDetail.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType },
                navArgument("roomId") { type = NavType.IntType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            val now = Calendar.getInstance()

            val houseId = args?.getInt("houseId") ?: return@composable
            val roomId = args?.getInt("roomId") ?: return@composable
            val year = args.getInt("year", now.get(Calendar.YEAR))
            val month = args.getInt("month", now.get(Calendar.MONTH) + 1)

            RoomDetailScreen(
                roomId = roomId,
                year = year,
                month = month,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToTenant = { tenantId ->
                    navController.navigate(Screen.TenantDetails.createRoute(houseId, tenantId))
                },
                onAddPayment = { contractId ->
                    navController.navigate(Screen.AddPayment.createRoute(houseId, contractId))
                },
                navController = navController
            )
        }

        // ── 3. Tenants List — houseId ga bog'liq ──────────────────
        composable(
            route = Screen.Tenants.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType }
            ),
            enterTransition = rootEnter,
            exitTransition = rootExit,
            popEnterTransition = rootEnter,
            popExitTransition = rootExit,
        ) { backStackEntry ->
            val houseId = backStackEntry.arguments?.getInt("houseId") ?: return@composable

            TenantListScreen(
                onTenantClick = { tenantId ->
                    navController.navigate(Screen.TenantDetails.createRoute(houseId, tenantId))
                },
                onArchiveClick = {
                    navController.navigate(Screen.Archive.createRoute(houseId))
                },
                navController = navController
            )
        }

        // ── 4. Tenant Details ────────────────────────────────────
        composable(
            route = Screen.TenantDetails.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType },
                navArgument("tenantId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val tenantId = backStackEntry.arguments?.getInt("tenantId") ?: return@composable

            val viewModel: TenantDetailsViewModel = hiltViewModel(backStackEntry)

            TenantDetailsScreen(
                tenantId = tenantId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                navController = navController
            )
        }

        // ── 5. Add hub — houseId ga bog'liq ───────────────────────
        composable(
            route = "${Screen.Add.route}?houseId={houseId}",
            arguments = listOf(
                navArgument("houseId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            ),
            enterTransition = rootEnter,
            exitTransition = rootExit,
            popEnterTransition = rootEnter,
            popExitTransition = rootExit,
        ) { backStackEntry ->
            val houseId = backStackEntry.arguments?.getInt("houseId") ?: -1

            AddScreen(
                onNavigateToAddRoom = {
                    if (houseId != -1) navController.navigate(Screen.AddRoom.createRoute(houseId))
                },
                onNavigateToAddTenant = {
                    if (houseId != -1) navController.navigate(Screen.AddTenant.createRoute(houseId))
                },
                onNavigateToAddPayment = {
                    navController.navigate(Screen.AddPayment.createRoute(houseId, null))
                },
            )
        }

        // ── 6. Add Room ───────────────
        composable(
            route = Screen.AddRoom.route,
            arguments = listOf(navArgument("houseId") { type = NavType.IntType })
        ) { backStackEntry ->
            AddRoomScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── 7. Add Tenant ─────────────
        composable(
            route = Screen.AddTenant.route,
            arguments = listOf(navArgument("houseId") { type = NavType.IntType })
        ) { backStackEntry ->
            AddTenantScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── 9. Add Payment ───────────────────────────────────────
        composable(
            route = Screen.AddPayment.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType },
                navArgument("contractId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val contractId = backStackEntry.arguments
                ?.getInt("contractId")
                ?.takeIf { it != -1 }

            val viewModel: PaymentViewModel = hiltViewModel(backStackEntry)

            AddPaymentScreen(
                initialContractId = contractId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── 10. Settings — house'dan mustaqil ─────────────────────
        composable(
            route = Screen.Settings.route,
            enterTransition = defaultEnter,
            exitTransition = defaultExit,
            popEnterTransition = defaultPopEnter,
            popExitTransition = defaultPopExit,
        ) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = settingsViewModel,
                onLoginClick = {
                    (context as? MainActivity)?.launchGoogleLogin()
                },
                onLogoutClick = {
                    (context as? MainActivity)?.logoutGoogle()
                },
            )
        }

        // ── 11. Oylik kalendar — houseId ga bog'liq ───────────────
        composable(
            route = Screen.Month.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val now = java.time.LocalDate.now()
            val houseId = backStackEntry.arguments?.getInt("houseId") ?: return@composable
            val year = backStackEntry.arguments?.getInt("year") ?: now.year
            val month = backStackEntry.arguments?.getInt("month") ?: now.monthValue

            val calendarViewModel: MonthlyCalendarViewModel = hiltViewModel(backStackEntry)

            LaunchedEffect(houseId) {
                calendarViewModel.setHouse(houseId)
            }

            MonthlyCalendarScreen(
                houseId = houseId,
                year = year,
                month = month,
                viewModel = calendarViewModel,
                onNavigateBack = { navController.popBackStack() },
                navController = navController
            )
        }






        composable(
            route = Screen.Propiska.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType }
            ),
            enterTransition = defaultEnter,
            exitTransition = defaultExit,
            popEnterTransition = defaultPopEnter,
            popExitTransition = defaultPopExit,
        ) { backStackEntry ->
            val registrationViewModel: RegistrationViewModel = hiltViewModel(backStackEntry)
            val tetantListViewModel: TenantListViewModel = hiltViewModel(backStackEntry)

            var showDialog by remember { mutableStateOf(false) }
            var selectedContractId by remember { mutableStateOf<Int?>(null) }
            var initialStart by remember { mutableStateOf<Long?>(null) }
            var initialEnd by remember { mutableStateOf<Long?>(null) }

            val isRegSaving by registrationViewModel.isProcessing.collectAsStateWithLifecycle()

            // houseId TenantListScreen'dagi kabi backStackEntry argumentidan olinadi —
            // PropiskaScreen'ga alohida parametr sifatida berish shart emas, chunki
            // RegistrationViewModel buni o'zi SavedStateHandle orqali biladi.
            val houseId = backStackEntry.arguments?.getInt("houseId") ?: return@composable

            PropiskaScreen(
                viewModel = registrationViewModel,
                tetantListViewModel =tetantListViewModel,
                onEditRegistration = { contractId, start, end ->
                    selectedContractId = contractId
                    initialStart = start
                    initialEnd = end
                    showDialog = true
                },
                onBackClick = {
                    navController.popBackStack()
                },
                onTenantClick = { tenantId ->
                    navController.navigate(Screen.TenantDetails.createRoute(houseId, tenantId))
                },
            )

            // Dialog
            if (showDialog) {
                RegistrationEditDialog(
                    initialStartDate = initialStart,
                    initialEndDate = initialEnd,
                    isSaving = isRegSaving,
                    onDismiss = { showDialog = false },
                    onConfirm = { start, end ->
                        selectedContractId?.let { id ->
                            registrationViewModel.updateRegistration(
                                contractId = id,
                                startDate = start,
                                endDate = end,
                                onSuccess = {
                                    showDialog = false
                                }
                            )
                        }
                    }
                )
            }
        }


        composable(
            route = Screen.Archive.route,
            arguments = listOf(
                navArgument("houseId") { type = NavType.IntType }
            ),
            enterTransition = defaultEnter,
            exitTransition = defaultExit,
            popEnterTransition = defaultPopEnter,
            popExitTransition = defaultPopExit,
        ) { backStackEntry ->
            val houseId = backStackEntry.arguments?.getInt("houseId") ?: return@composable

            ArxivScreen(
                onBackClick = { navController.popBackStack() },
                onTenantClick = { tenantId ->
                    navController.navigate(Screen.TenantDetails.createRoute(houseId, tenantId))
                }
            )
        }
    }
}