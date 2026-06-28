// AppNavigation.kt
package dev.samandar.propertymanager.ui.navigation

import android.app.Activity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import dev.samandar.propertymanager.ui.calendar.ui.screen.YearlyCalendarScreen
import dev.samandar.propertymanager.ui.core.MainActivity
import dev.samandar.propertymanager.ui.screens.addScreen.AddScreen
import dev.samandar.propertymanager.ui.screens.addScreen.addPayment.AddPaymentScreen
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.AddRoomScreen
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.AddTenantScreen
import dev.samandar.propertymanager.ui.screens.dashboard.RoomDetail.RoomDetailScreen
import dev.samandar.propertymanager.ui.screens.dashboard.screen.DashboardScreen
import dev.samandar.propertymanager.ui.screens.tenant.TenantDetailsScreen
import dev.samandar.propertymanager.ui.screens.tenant.TenantListScreen
import dev.samandar.propertymanager.ui.settings.screen.SettingsScreen
import dev.samandar.propertymanager.ui.settings.screen.SettingsViewModel
import dev.samandar.propertymanager.viewmodel.dashboard.DashboardViewModel
import dev.samandar.propertymanager.viewmodel.room.RoomListViewModel
import java.util.Calendar

private val ANIM_DURATION = 280

@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    paddingValues: PaddingValues,
    settingsViewModel: SettingsViewModel,
    dashboardViewModel: DashboardViewModel,   // ← qo'shildi
    roomListViewModel: RoomListViewModel,     // ← qo'shildi
) {

    val context = LocalContext.current // Buni qo'sh


    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier,
        enterTransition = {
            fadeIn(tween(ANIM_DURATION)) +
                    slideInHorizontally(tween(ANIM_DURATION)) { it / 6 }
        },
        exitTransition = {
            fadeOut(tween(ANIM_DURATION)) +
                    slideOutHorizontally(tween(ANIM_DURATION)) { -it / 6 }
        },
        popEnterTransition = {
            fadeIn(tween(ANIM_DURATION)) +
                    slideInHorizontally(tween(ANIM_DURATION)) { -it / 6 }
        },
        popExitTransition = {
            fadeOut(tween(ANIM_DURATION)) +
                    slideOutHorizontally(tween(ANIM_DURATION)) { it / 6 }
        }
    ) {

        // ── 1. Dashboard ─────────────────────────────────────────
        composable(
            route = Screen.Dashboard.route,
            enterTransition = { fadeIn(tween(ANIM_DURATION)) },
            exitTransition = { fadeOut(tween(ANIM_DURATION)) }
        ) {
            val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

            DashboardScreen(
                dashboardViewModel = dashboardViewModel,
                roomListViewModel = roomListViewModel,
                onNavigateToRoomDetail = { roomId ->
                    navController.navigate(
                        Screen.RoomDetail.createRoute(
                            roomId = roomId,
                            year = uiState.selectedYear,
                            month = uiState.selectedMonth
                        )
                    )
                },
                onNavigateToSetting = {
                    navController.navigate(Screen.Settings.route)
                },
                navController = navController
            )
        }

        // ── 2. Room Detail ───────────────────────────────────────
        composable(
            route = Screen.RoomDetail.route,
            arguments = listOf(
                navArgument("roomId") { type = NavType.IntType },
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            val now = Calendar.getInstance()

            val roomId = args?.getInt("roomId") ?: return@composable
            val year = args.getInt("year", now.get(Calendar.YEAR))
            val month = args.getInt("month", now.get(Calendar.MONTH) + 1)

            RoomDetailScreen(
                roomId = roomId,
                year = year,
                month = month,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToTenant = { tenantId ->
                    navController.navigate(Screen.TenantDetails.createRoute(tenantId))
                },
                onAddPayment = { contractId ->
                    navController.navigate(Screen.AddPayment.createRoute(contractId))
                },
                navController = navController
            )
        }

        // ── 3. Tenants List ──────────────────────────────────────
        composable(
            route = Screen.Tenants.route,
            enterTransition = { fadeIn(tween(ANIM_DURATION)) },
            exitTransition = { fadeOut(tween(ANIM_DURATION)) }
        ) {
            TenantListScreen(
                onTenantClick = { tenantId ->
                    navController.navigate(Screen.TenantDetails.createRoute(tenantId))
                },
                navController = navController
            )
        }

        // ── 4. Tenant Details ────────────────────────────────────
        composable(
            route = Screen.TenantDetails.route,
            arguments = listOf(
                navArgument("tenantId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val tenantId = backStackEntry.arguments?.getInt("tenantId") ?: return@composable

            TenantDetailsScreen(
                tenantId = tenantId,
                onNavigateBack = { navController.popBackStack() },
                navController = navController
            )
        }

        // ── 5. Add Screen ────────────────────────────────────────
        composable(
            route = Screen.Add.route,
            enterTransition = { fadeIn(tween(ANIM_DURATION)) },
            exitTransition = { fadeOut(tween(ANIM_DURATION)) }
        ) {
            AddScreen(
                onNavigateToAddRoom = { navController.navigate(Screen.AddRoom.route) },
                onNavigateToAddTenant = { navController.navigate(Screen.AddTenant.route) },
                onNavigateToAddPayment = {
                    navController.navigate(Screen.AddPayment.createRoute(null))
                },
            )
        }

        // ── 6. Add Room ──────────────────────────────────────────
        composable(Screen.AddRoom.route) {
            AddRoomScreen { navController.popBackStack() }
        }

        // ── 7. Add Tenant ────────────────────────────────────────
        composable(Screen.AddTenant.route) {
            AddTenantScreen { navController.popBackStack() }
        }

        // ── 8. Add Contract (roomId bilan) ───────────────────────
        composable(
            route = Screen.AddContract.route,
            arguments = listOf(
                navArgument("roomId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val roomId = backStackEntry.arguments?.getInt("roomId") ?: return@composable

            // AddContractScreen — sizda mavjud bo'lsa shu yerga qo'shing
            // Hozircha AddRoomScreen placeholder sifatida
            AddRoomScreen { navController.popBackStack() }
        }

        // ── 9. Add Payment ───────────────────────────────────────
        composable(
            route = Screen.AddPayment.route,
            arguments = listOf(
                navArgument("contractId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val contractId = backStackEntry.arguments?.getInt("contractId")
                ?.takeIf { it != -1 }

            AddPaymentScreen(
                initialContractId = contractId,
                onNavigateBack = { navController.popBackStack() }

            )
        }


        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = settingsViewModel,           // ← Activity scope VM
                onLoginClick = {
                    (context as? MainActivity)?.launchGoogleLogin()
                },
                onLogoutClick = {
                    (context as? MainActivity)?.logoutGoogle()
                    // clearAccount() bu yerda chaqirilmaydi —
                    // MainActivity.logoutGoogle() ichida allaqachon bor
                },
            )
        }



        composable(Screen.Calendar.route) {
            val currentYear = java.time.LocalDate.now().year

            YearlyCalendarScreen(
                onNavigateToMonth = { year, month ->
                    navController.navigate(Screen.Month.createRoute(year, month))
                },
                onNavigateBack = { navController.popBackStack() },
                currentYear = currentYear
            )
        }


        composable(
            route = Screen.Month.route,
            arguments = listOf(
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val now = java.time.LocalDate.now()
            val year = backStackEntry.arguments?.getInt("year") ?: now.year
            val month = backStackEntry.arguments?.getInt("month") ?: now.monthValue

            MonthlyCalendarScreen(
                year = year,
                month = month,
                onNavigateBack = { navController.popBackStack() },
                navController = navController
            )
        }
    }
}