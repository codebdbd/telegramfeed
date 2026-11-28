package com.telegramfeed.feature.auth

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val AUTH_ROUTE = "auth_route"

fun NavGraphBuilder.authScreen(
    onAuthorized: () -> Unit,
) {
    composable(route = AUTH_ROUTE) {
        val viewModel: AuthViewModel = hiltViewModel()
        AuthScreen(
            onAuthorized = onAuthorized,
            viewModel = viewModel,
        )
    }
}
