package com.telegramfeed.feature.sources

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

const val SOURCES_ROUTE = "sources_route"
const val CHANNEL_DETAIL_ROUTE = "channel_detail_route/{chatId}"

fun NavGraphBuilder.sourcesScreen(
    onNavigateToChannel: (chatId: Long) -> Unit,
    onBack: () -> Unit,
) {
    composable(route = SOURCES_ROUTE) {
        val viewModel: SourcesViewModel = hiltViewModel()
        SourcesScreen(
            viewModel = viewModel,
            onNavigateToChannel = onNavigateToChannel,
        )
    }

    composable(
        route = CHANNEL_DETAIL_ROUTE,
        arguments = listOf(navArgument("chatId") { type = NavType.LongType })
    ) { backStackEntry ->
        val chatId = backStackEntry.arguments?.getLong("chatId") ?: 0L
        val viewModel: SourcesViewModel = hiltViewModel()
        ChannelDetailScreen(
            chatId = chatId,
            viewModel = viewModel,
            onBack = onBack,
        )
    }
}
