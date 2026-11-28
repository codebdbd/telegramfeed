package com.telegramfeed.feature.statistics

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val STATISTICS_ROUTE = "statistics_route"

fun NavGraphBuilder.statisticsScreen(
    onBack: () -> Unit,
) {
    composable(route = STATISTICS_ROUTE) {
        val viewModel: StatisticsViewModel = hiltViewModel()
        StatisticsScreen(
            viewModel = viewModel,
            onBack = onBack,
        )
    }
}
