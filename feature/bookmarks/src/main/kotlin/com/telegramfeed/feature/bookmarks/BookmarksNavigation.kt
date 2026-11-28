package com.telegramfeed.feature.bookmarks

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val BOOKMARKS_ROUTE = "bookmarks_route"

fun NavGraphBuilder.bookmarksScreen(
    onPostClick: (chatId: Long, messageId: Long) -> Unit,
) {
    composable(route = BOOKMARKS_ROUTE) {
        val viewModel: BookmarksViewModel = hiltViewModel()
        BookmarksScreen(
            viewModel = viewModel,
            onPostClick = onPostClick,
        )
    }
}
