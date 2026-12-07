package com.telegramfeed

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.designsystem.TelegramFeedTheme
import com.telegramfeed.core.telegram.AuthorizationManager
import javax.inject.Inject
import com.telegramfeed.feature.auth.AUTH_ROUTE
import com.telegramfeed.feature.auth.authScreen
import com.telegramfeed.feature.bookmarks.BOOKMARKS_ROUTE
import com.telegramfeed.feature.bookmarks.bookmarksScreen
import com.telegramfeed.feature.comments.COMMENTS_ROUTE
import com.telegramfeed.feature.comments.commentsScreen
import com.telegramfeed.feature.diagnostics.DIAGNOSTICS_ROUTE
import com.telegramfeed.feature.diagnostics.diagnosticsScreen
import com.telegramfeed.feature.feed.FEED_ROUTE
import com.telegramfeed.feature.feed.feedScreen
import com.telegramfeed.feature.groups.GROUPS_LIST_ROUTE
import com.telegramfeed.feature.groups.groupsScreen
import com.telegramfeed.feature.search.SEARCH_ROUTE
import com.telegramfeed.feature.search.searchScreen
import com.telegramfeed.feature.settings.SETTINGS_ROUTE
import com.telegramfeed.feature.settings.settingsScreen
import com.telegramfeed.feature.sources.SOURCES_ROUTE
import com.telegramfeed.feature.sources.sourcesScreen
import dagger.hilt.android.AndroidEntryPoint

sealed class TopLevelDestination(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    data object Feed : TopLevelDestination(FEED_ROUTE, "Feed", Icons.Default.DynamicFeed)
    data object Groups : TopLevelDestination(GROUPS_LIST_ROUTE, "Groups", Icons.Default.Group)
    data object Bookmarks : TopLevelDestination(BOOKMARKS_ROUTE, "Bookmarks", Icons.Default.Bookmark)
    data object Sources : TopLevelDestination(SOURCES_ROUTE, "Sources", Icons.Default.List)
}

val topLevelDestinations = listOf(
    TopLevelDestination.Feed,
    TopLevelDestination.Groups,
    TopLevelDestination.Bookmarks,
    TopLevelDestination.Sources,
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var accountDao: AccountDao

    @Inject
    lateinit var authorizationManager: AuthorizationManager

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val accounts by accountDao.getAll().collectAsState(initial = null)
            val activeAccount = accounts?.firstOrNull { it.active } ?: accounts?.firstOrNull()

            LaunchedEffect(activeAccount?.localAccountId) {
                val accId = activeAccount?.localAccountId ?: "default_account"
                runCatching { authorizationManager.ensureClient(accId) }
            }

            if (accounts != null) {
                val startRoute = if (accounts!!.isNotEmpty()) FEED_ROUTE else AUTH_ROUTE

                TelegramFeedTheme {
                    MainApp(startDestination = startRoute)
                }
            }
        }
    }
}

@Composable
fun MainApp(startDestination: String = FEED_ROUTE) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600

    val isTopLevel = topLevelDestinations.any { it.route == currentRoute }

    if (isTablet && isTopLevel) {
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail {
                topLevelDestinations.forEach { dest ->
                    NavigationRailItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.title) },
                        label = { Text(dest.title) },
                    )
                }
            }

            AppNavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        var showBottomBar by remember { mutableStateOf(true) }
        LaunchedEffect(currentRoute) {
            showBottomBar = true
        }
        val bottomBarNestedScroll = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y < -12f) {
                        showBottomBar = false
                    } else if (available.y > 12f) {
                        showBottomBar = true
                    }
                    return Offset.Zero
                }
            }
        }

        Scaffold(
            modifier = Modifier.nestedScroll(bottomBarNestedScroll),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AnimatedVisibility(
                    visible = isTopLevel && showBottomBar,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    NavigationBar {
                        topLevelDestinations.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(dest.icon, contentDescription = dest.title) },
                                label = { Text(dest.title) },
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            )
        }
    }
}

@Composable
fun AppNavHost(
    navController: androidx.navigation.NavHostController,
    startDestination: String = FEED_ROUTE,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        authScreen(
            onAuthorized = {
                navController.navigate(FEED_ROUTE) {
                    popUpTo(AUTH_ROUTE) { inclusive = true }
                }
            }
        )

        feedScreen(
            onNavigateToSearch = { navController.navigate(SEARCH_ROUTE) },
            onNavigateToSettings = { navController.navigate(SETTINGS_ROUTE) },
            onNavigateToComments = { chatId, messageId ->
                navController.navigate("comments_route/$chatId/$messageId")
            },
            onNavigateToSource = { chatId ->
                navController.navigate("channel_detail_route/$chatId")
            },
            onNavigateToAuth = { navController.navigate(AUTH_ROUTE) },
            onNavigateToSources = { navController.navigate(SOURCES_ROUTE) },
        )

        sourcesScreen(
            onNavigateToChannel = { chatId ->
                navController.navigate("channel_detail_route/$chatId")
            },
            onBack = { navController.popBackStack() },
        )

        groupsScreen(
            onNavigateToGroupChat = { chatId ->
                navController.navigate("group_chat_route/$chatId")
            },
            onBack = { navController.popBackStack() },
        )

        bookmarksScreen(
            onPostClick = { chatId, messageId ->
                navController.navigate("comments_route/$chatId/$messageId")
            }
        )

        searchScreen(
            onBack = { navController.popBackStack() },
            onPostClick = { chatId, messageId ->
                navController.navigate("comments_route/$chatId/$messageId")
            }
        )

        commentsScreen(
            onBack = { navController.popBackStack() }
        )

        settingsScreen(
            onBack = { navController.popBackStack() },
            onNavigateToAuth = { navController.navigate(AUTH_ROUTE) },
            onNavigateToDiagnostics = { navController.navigate(DIAGNOSTICS_ROUTE) },
        )

        diagnosticsScreen(
            onBack = { navController.popBackStack() }
        )
    }
}
