// Screen.kt
package dev.samandar.propertymanager.ui.navigation

sealed class Screen(val route: String) {

    // ── 0. Xonadonlar ro'yxati — YANGI start destination ──────────
    data object House : Screen("houses")

    // ── 1. Dashboard — endi houseId ga bog'liq ─────────────────────

    data object Dashboard : Screen("dashboard/{houseId}") {
        fun createRoute(houseId: Int) = "dashboard/$houseId"
    }

    // ── 2. Tenants — houseId ga bog'liq ────────────────────────────
    data object Tenants : Screen("tenants/{houseId}") {
        fun createRoute(houseId: Int) = "tenants/$houseId"
    }

    // ── 3. Add hub — houseId ga bog'liq ────────────────────────────
    data object Add : Screen("add") {
        fun createRoute(houseId: Int?): String {
            return if (houseId != null && houseId > 0) {
                "add?houseId=$houseId"
            } else {
                "add"
            }
        }
    }


    // ── 4. Room Detail — houseId qo'shildi ─────────────────────────
    data object RoomDetail : Screen("room_detail/{houseId}/{roomId}/{year}/{month}") {
        fun createRoute(houseId: Int, roomId: Int, year: Int, month: Int) =
            "room_detail/$houseId/$roomId/$year/$month"
    }

    // ── 5. Tenant Details — o'zgarmadi ─────────────────────────────
    // Tenant tenantId orqali aniqlanadi, uning house'i DB dan (contract orqali)
    // allaqachon ma'lum, shu sabab bu yerga houseId qo'shish shart emas.
    data object TenantDetails : Screen("tenant_details/{houseId}/{tenantId}") {
        fun createRoute(houseId: Int, tenantId: Int) = "tenant_details/$houseId/$tenantId"
    }

    // ── 6. Add Room / Add Tenant — houseId ga bog'liq ───────────────
    data object AddRoom : Screen("add_room/{houseId}") {
        fun createRoute(houseId: Int) = "add_room/$houseId"
    }
    data object AddTenant : Screen("add_tenant/{houseId}") {
        fun createRoute(houseId: Int) = "add_tenant/$houseId"
    }

    // ── 8. AddPayment — o'zgarmadi ───────────────────────────────────
    // contractId orqali kontrakt aniqlanadi, uning house'i DB dan ma'lum.
    data object AddPayment : Screen("add_payment/{houseId}?contractId={contractId}") {
        fun createRoute(houseId: Int, contractId: Int?) =
            "add_payment/$houseId?contractId=${contractId ?: -1}"
    }

    // ── 9. Settings — house'dan mustaqil ─────────────────────────────
    data object Settings : Screen("settings")

    // ── 10. Calendar — eski/ishlatilmayotgan route, o'zgarishsiz qoldirildi ──
    data object Calendar : Screen("calendar")

    // ── 11. Monthly Calendar — houseId qo'shildi ──────────────────────
    data object Month : Screen("monthly_calendar/{houseId}/{year}/{month}") {
        fun createRoute(houseId: Int, year: Int, month: Int) =
            "monthly_calendar/$houseId/$year/$month"
    }



    object Propiska : Screen("propiska/{houseId}") {
        fun createRoute(houseId: Int) = "propiska/$houseId"
    }

    object Archive : Screen("archive/{houseId}") {
        fun createRoute(houseId: Int) = "archive/$houseId"
    }
}