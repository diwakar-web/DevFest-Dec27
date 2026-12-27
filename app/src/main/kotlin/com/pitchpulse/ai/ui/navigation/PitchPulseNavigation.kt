package com.pitchpulse.ai.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pitchpulse.ai.ui.analysis.AnalysisDashboardRoute
import com.pitchpulse.ai.ui.approval.HumanApprovalRoute
import com.pitchpulse.ai.ui.home.HomeRoute
import com.pitchpulse.ai.ui.matrix.AssumptionMatrixRoute
import com.pitchpulse.ai.ui.questions.InterviewQuestionsRoute
import kotlinx.serialization.Serializable

sealed interface PitchDestination {
    @Serializable
    data object Home : PitchDestination

    @Serializable
    data object Analysis : PitchDestination

    @Serializable
    data object Matrix : PitchDestination

    @Serializable
    data object Questions : PitchDestination

    @Serializable
    data object Approval : PitchDestination
}

private data class TopLevelDestination(
    val route: PitchDestination,
    val label: String,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(PitchDestination.Home, "Home", Icons.Rounded.Home),
    TopLevelDestination(PitchDestination.Analysis, "Analysis", Icons.Rounded.Analytics),
    TopLevelDestination(PitchDestination.Matrix, "Matrix", Icons.Rounded.GridView),
    TopLevelDestination(PitchDestination.Questions, "Questions", Icons.Rounded.Forum),
    TopLevelDestination(PitchDestination.Approval, "Approval", Icons.Rounded.FactCheck),
)

@Composable
fun PitchPulseApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun navigateTopLevel(route: PitchDestination) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            topLevelDestinations.forEach { destination ->
                val selected = currentDestination?.hasRoute(destination.route::class) == true
                item(
                    selected = selected,
                    onClick = { navigateTopLevel(destination.route) },
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = destination.label,
                        )
                    },
                    label = { Text(destination.label) },
                )
            }
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = PitchDestination.Home,
        ) {
            composable<PitchDestination.Home> {
                HomeRoute(
                    onNavigateToAnalysis = { navigateTopLevel(PitchDestination.Analysis) },
                )
            }
            composable<PitchDestination.Analysis> {
                AnalysisDashboardRoute(
                    onOpenMatrix = { navigateTopLevel(PitchDestination.Matrix) },
                    onOpenQuestions = { navigateTopLevel(PitchDestination.Questions) },
                )
            }
            composable<PitchDestination.Matrix> {
                AssumptionMatrixRoute()
            }
            composable<PitchDestination.Questions> {
                InterviewQuestionsRoute(
                    onNavigateToApproval = { navigateTopLevel(PitchDestination.Approval) },
                )
            }
            composable<PitchDestination.Approval> {
                HumanApprovalRoute()
            }
        }
    }
}
