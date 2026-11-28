package com.telegramfeed.feature.search

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val SEARCH_ROUTE = "search_route"

fun NavGraphBuilder.searchScreen(
    onBack: () -> Unit,
    onPostClick: (chatId: Long, messageId: Long) -> Unit,
) {
    composable(route = SEARCH_ROUTE) {
        val viewModel: SearchViewModel = hiltViewModel()
        SearchScreen(
            viewModel = viewModel,
            onBack = onBack,
            onPostClick = onPostClick,
        )
    }
}
