package com.example.ping.presentation.navigation

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ping.R
import com.example.ping.ui.theme.PingTheme

sealed class BottomNavItem(
    val route: String,
    val label: String,
    val drawableRes: Int? = null,
    val icon: ImageVector? = null,
    val selectedIcon: ImageVector? = null
) {
    data object Home : BottomNavItem(
        route = PingRoutes.FEED,
        label = "Feed",
        drawableRes = R.drawable.outline_home
    )

    data object Friends : BottomNavItem(
        route = PingRoutes.FRIENDS,
        label = "Friends",
        icon = Icons.Outlined.People,
        selectedIcon = Icons.Filled.People
    )

    data object Update : BottomNavItem(
        route = PingRoutes.UPDATE,
        label = "Ping",
        drawableRes = R.drawable.outline_update
    )

    data object Alerts : BottomNavItem(
        route = PingRoutes.NOTIFICATIONS,
        label = "Alerts",
        icon = Icons.Outlined.Notifications,
        selectedIcon = Icons.Filled.Notifications
    )

    data object Profile : BottomNavItem(
        route = PingRoutes.PROFILE,
        label = "Profile",
        drawableRes = R.drawable.outline_person_24
    )
}

@Composable
fun BottomNavBar(
    currentRoute: String = PingRoutes.FEED,
    unreadNotifications: Int = 0,
    onNavigate: (String) -> Unit = {}
) {
    val navItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.Friends,
        BottomNavItem.Update,
        BottomNavItem.Alerts,
        BottomNavItem.Profile
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            navItems.forEach { item ->
                val isSelected = currentRoute.substringBefore("?") == item.route
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onNavigate(item.route) },
                    icon = {
                        val iconContent: @Composable () -> Unit = {
                            if (item.drawableRes != null) {
                                Icon(
                                    painter = painterResource(id = item.drawableRes),
                                    contentDescription = item.label,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else if (item.icon != null) {
                                Icon(
                                    imageVector = if (isSelected && item.selectedIcon != null) {
                                        item.selectedIcon
                                    } else {
                                        item.icon
                                    },
                                    contentDescription = item.label,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        if (item == BottomNavItem.Alerts && unreadNotifications > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ) {
                                        Text(
                                            text = if (unreadNotifications > 9) "9+" else unreadNotifications.toString()
                                        )
                                    }
                                }
                            ) {
                                iconContent()
                            }
                        } else {
                            iconContent()
                        }
                    },
                    label = {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BottomNavBarPreview() {
    PingTheme {
        BottomNavBar(currentRoute = PingRoutes.FEED, unreadNotifications = 3)
    }
}