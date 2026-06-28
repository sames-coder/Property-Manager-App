package dev.samandar.propertymanager.ui.screens.navBar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomDestination(
    val route: String,
    val title: String,
    val icon: ImageVector
) {

    data object Home : BottomDestination(
        route = "home",
        title = "Home",
        icon = Icons.Rounded.Home
    )

    data object Tenants : BottomDestination(
        route = "tenants",
        title = "Tenants",
        icon = Icons.Rounded.People
    )

    data object Add : BottomDestination(
        route = "add",
        title = "Add",
        icon = Icons.Rounded.Add
    )
}