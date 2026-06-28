// Screen.kt
package dev.samandar.propertymanager.ui.navigation

sealed class Screen(val route: String) {

    data object Dashboard : Screen("dashboard")
    data object Tenants   : Screen("tenants")
    data object Add       : Screen("add")

    data object RoomDetail : Screen("room_detail/{roomId}/{year}/{month}") {
        fun createRoute(roomId: Int, year: Int, month: Int) =
            "room_detail/$roomId/$year/$month"
    }

    data object TenantDetails : Screen("tenant_details/{tenantId}") {
        fun createRoute(tenantId: Int) = "tenant_details/$tenantId"
    }

    data object AddRoom    : Screen("add_room")
    data object AddTenant  : Screen("add_tenant")

    // AddContract — roomId majburiy
    data object AddContract : Screen("add_contract/{roomId}") {
        fun createRoute(roomId: Int) = "add_contract/$roomId"
    }

    data object AddPayment : Screen("add_payment?contractId={contractId}") {
        fun createRoute(contractId: Int?) =
            "add_payment?contractId=${contractId ?: -1}"
    }

    data object Settings : Screen("settings")

    data object Calendar : Screen("calendar")

    data object Month : Screen("monthly_calendar/{year}/{month}") {
        fun createRoute(year: Int, month: Int) = "monthly_calendar/$year/$month"
    }

}