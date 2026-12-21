package com.example.ping.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.ThemeMode
import com.example.ping.domain.repository.PingRepository
import com.example.ping.presentation.auth.AuthScreen
import com.example.ping.presentation.auth.AuthViewModel
import com.example.ping.presentation.feed.FeedViewModel
import com.example.ping.presentation.feed.MainFeedScreen
import com.example.ping.presentation.friends.FriendsScreen
import com.example.ping.presentation.friends.FriendsViewModel
import com.example.ping.presentation.navigation.BottomNavBar
import com.example.ping.presentation.navigation.PingRoutes
import com.example.ping.presentation.notifications.NotificationsScreen
import com.example.ping.presentation.notifications.NotificationsViewModel
import com.example.ping.presentation.profile.ProfileScreen
import com.example.ping.presentation.profile.ProfileViewModel
import com.example.ping.presentation.settings.SettingsScreen
import com.example.ping.presentation.settings.SettingsViewModel
import com.example.ping.presentation.update.PostScreen
import com.example.ping.presentation.update.UpdatePostViewModel
import com.example.ping.ui.theme.PingTheme

@Composable
fun PingApp(repository: PingRepository) {
    val settings by repository.settings.collectAsStateWithLifecycle()
    val authState by repository.authState.collectAsStateWithLifecycle()
    val notifications by repository.notifications.collectAsStateWithLifecycle()

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    PingTheme(
        darkTheme = darkTheme,
        dynamicColor = settings.dynamicColor
    ) {
        when (authState) {
            is AuthState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is AuthState.Unauthenticated -> {
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(repository)
                )
                AuthScreen(viewModel = authViewModel)
            }

            is AuthState.Authenticated -> {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: PingRoutes.FEED
                val unreadCount = notifications.count { !it.isRead }

                val navigateTab: (String) -> Unit = { route ->
                    if (route == PingRoutes.UPDATE) {
                        navController.navigate(PingRoutes.UPDATE)
                    } else {
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                val bottomBar: @Composable () -> Unit = {
                    BottomNavBar(
                        currentRoute = currentRoute,
                        unreadNotifications = unreadCount,
                        onNavigate = navigateTab
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = PingRoutes.FEED
                ) {
                    composable(PingRoutes.FEED) {
                        val feedViewModel: FeedViewModel = viewModel(
                            factory = FeedViewModel.Factory(repository)
                        )
                        MainFeedScreen(
                            viewModel = feedViewModel,
                            onNavigateToUpdate = { emoji ->
                                navController.navigate(PingRoutes.updateWithMood(emoji))
                            },
                            onNavigateToFriends = { navigateTab(PingRoutes.FRIENDS) },
                            onNavigateToSettings = { navController.navigate(PingRoutes.SETTINGS) },
                            bottomBar = bottomBar
                        )
                    }

                    composable(PingRoutes.FRIENDS) {
                        val friendsViewModel: FriendsViewModel = viewModel(
                            factory = FriendsViewModel.Factory(repository)
                        )
                        FriendsScreen(
                            viewModel = friendsViewModel,
                            bottomBar = bottomBar
                        )
                    }

                    composable(
                        route = "${PingRoutes.UPDATE}?emoji={emoji}",
                        arguments = listOf(
                            navArgument("emoji") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { entry ->
                        val initialEmoji = entry.arguments?.getString("emoji")
                        val updateViewModel: UpdatePostViewModel = viewModel(
                            factory = UpdatePostViewModel.Factory(repository, initialEmoji)
                        )
                        PostScreen(
                            viewModel = updateViewModel,
                            onClose = { navController.popBackStack() },
                            onPosted = {
                                navController.navigate(PingRoutes.FEED) {
                                    popUpTo(PingRoutes.FEED) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(PingRoutes.NOTIFICATIONS) {
                        val notificationsViewModel: NotificationsViewModel = viewModel(
                            factory = NotificationsViewModel.Factory(repository)
                        )
                        NotificationsScreen(
                            viewModel = notificationsViewModel,
                            bottomBar = bottomBar
                        )
                    }

                    composable(PingRoutes.PROFILE) {
                        val profileViewModel: ProfileViewModel = viewModel(
                            factory = ProfileViewModel.Factory(repository)
                        )
                        ProfileScreen(
                            viewModel = profileViewModel,
                            onNavigateToSettings = { navController.navigate(PingRoutes.SETTINGS) },
                            onNavigateToUpdate = { navController.navigate(PingRoutes.UPDATE) },
                            bottomBar = bottomBar
                        )
                    }

                    composable(PingRoutes.SETTINGS) {
                        val settingsViewModel: SettingsViewModel = viewModel(
                            factory = SettingsViewModel.Factory(repository)
                        )
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
