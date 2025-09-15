package com.example.ping.presentation.navigation

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ping.R

sealed class BottomNav(val screens: String, val icons: Int, val descriptions: String) {
    sealed class BottomNavItems(route: String, icon: Int, descriptions: String) : BottomNav(
        screens = route,
        icons = icon,
        descriptions = descriptions
    ) {
        object Home : BottomNavItems(
            route = "home",
            icon = R.drawable.outline_home,
            descriptions = "Home"
        )

        object Update : BottomNavItems(
            route = "update",
            icon = R.drawable.outline_update,
            descriptions = "Update"
        )

        object Profile : BottomNavItems(
            route = "profile",
            icon = R.drawable.outline_person_24,
            descriptions = "Profile"
        )
    }
}

@Composable
fun BottomNavBar() {
    val navItems = listOf(
        BottomNav.BottomNavItems.Home,
        BottomNav.BottomNavItems.Update,
        BottomNav.BottomNavItems.Profile
    )
    var selectedItem by remember { mutableStateOf("home") }

    val blurModifier = Modifier
        .graphicsLayer(
            alpha = 0.99f
        )
        .drawBehind {
            drawRect(
                color = Color.Black.copy(alpha = 0.2f)
            )
        }

    NavigationBar(
        modifier = blurModifier
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
        containerColor = Color.Transparent
    ) {
        navItems.forEach { item ->
            val isSelected = selectedItem == item.screens
            NavigationBarItem(
                selected = isSelected,
                onClick = { selectedItem = item.screens },
                icon = {
                    Icon(
                        painter = painterResource(id = item.icons),
                        contentDescription = item.descriptions,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(
                            alpha = 0.7f
                        )
                    )
                },
                label = {
                    Text(
                        text = item.descriptions,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(
                            alpha = 0.7f
                        )
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.White.copy(alpha = 0.2f)
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BottomNavBarPreview() {
    BottomNavBar()
}