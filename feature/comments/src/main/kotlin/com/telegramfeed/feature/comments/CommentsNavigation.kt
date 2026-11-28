package com.telegramfeed.feature.comments

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

const val COMMENTS_ROUTE = "comments_route/{chatId}/{messageId}"

fun NavGraphBuilder.commentsScreen(
    onBack: () -> Unit,
) {
    composable(
        route = COMMENTS_ROUTE,
        arguments = listOf(
            navArgument("chatId") { type = NavType.LongType },
            navArgument("messageId") { type = NavType.LongType },
        )
    ) {
        val viewModel: CommentsViewModel = hiltViewModel()
        CommentsScreen(
            viewModel = viewModel,
            onBack = onBack,
        )
    }
}
