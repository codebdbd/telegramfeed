package com.telegramfeed.feature.groups

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

const val GROUPS_LIST_ROUTE = "groups_list_route"
const val GROUP_CHAT_ROUTE = "group_chat_route/{chatId}"

fun NavGraphBuilder.groupsScreen(
    onNavigateToGroupChat: (chatId: Long) -> Unit,
    onBack: () -> Unit,
) {
    composable(route = GROUPS_LIST_ROUTE) {
        val viewModel: GroupsListViewModel = hiltViewModel()
        GroupsListScreen(
            viewModel = viewModel,
            onNavigateToGroupChat = onNavigateToGroupChat,
        )
    }

    composable(
        route = GROUP_CHAT_ROUTE,
        arguments = listOf(navArgument("chatId") { type = NavType.LongType })
    ) {
        val viewModel: GroupChatViewModel = hiltViewModel()
        GroupChatScreen(
            viewModel = viewModel,
            onBack = onBack,
        )
    }
}
