package com.telegramfeed.feature.settings

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val SETTINGS_ROUTE = "settings_route"

fun NavGraphBuilder.settingsScreen(
    onBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
) {
    composable(route = SETTINGS_ROUTE) {
        val viewModel: SettingsViewModel = hiltViewModel()
        SettingsScreen(
            viewModel = viewModel,
            onBack = onBack,
            onNavigateToAuth = onNavigateToAuth,
            onNavigateToDiagnostics = onNavigateToDiagnostics,
        )
    }
}
