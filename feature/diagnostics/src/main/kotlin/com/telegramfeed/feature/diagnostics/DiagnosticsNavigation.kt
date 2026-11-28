package com.telegramfeed.feature.diagnostics

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val DIAGNOSTICS_ROUTE = "diagnostics_route"

fun NavGraphBuilder.diagnosticsScreen(
    onBack: () -> Unit,
) {
    composable(route = DIAGNOSTICS_ROUTE) {
        val viewModel: DiagnosticsViewModel = hiltViewModel()
        DiagnosticsScreen(
            viewModel = viewModel,
            onBack = onBack,
        )
    }
}
