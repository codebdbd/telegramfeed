package com.telegramfeed.feature.feed

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val FEED_ROUTE = "feed_route"

fun NavGraphBuilder.feedScreen(
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToComments: (chatId: Long, messageId: Long) -> Unit,
    onNavigateToSource: (chatId: Long) -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToSources: () -> Unit,
) {
    composable(route = FEED_ROUTE) {
        val viewModel: FeedViewModel = hiltViewModel()
        FeedScreen(
            viewModel = viewModel,
            onNavigateToSearch = onNavigateToSearch,
            onNavigateToSettings = onNavigateToSettings,
            onNavigateToComments = onNavigateToComments,
            onNavigateToSource = onNavigateToSource,
            onNavigateToAuth = onNavigateToAuth,
            onNavigateToSources = onNavigateToSources,
        )
    }
}
