package com.finsmart.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.getValue
import com.finsmart.app.core.AppContainer
import com.finsmart.app.ui.screens.articles.ArticleDetailScreen
import com.finsmart.app.ui.screens.articles.ArticlesScreen
import com.finsmart.app.ui.screens.advice.AdviceScreen
import com.finsmart.app.ui.screens.auth.LoginScreen
import com.finsmart.app.ui.screens.auth.RegisterScreen
import com.finsmart.app.ui.screens.dashboard.HomeScreen
import com.finsmart.app.ui.screens.goals.GoalCreateScreen
import com.finsmart.app.ui.screens.goals.GoalTopUpScreen
import com.finsmart.app.ui.screens.goals.GoalsScreen
import com.finsmart.app.ui.screens.import.HistoryScreen
import com.finsmart.app.ui.screens.import.ImportGuideScreen
import com.finsmart.app.ui.screens.import.ImportScreen
import com.finsmart.app.ui.screens.import.StatementPreviewScreen
import com.finsmart.app.ui.screens.profile.ProfileScreen
import com.finsmart.app.ui.screens.transactions.TransactionCreateScreen
import com.finsmart.app.ui.screens.transactions.TransactionsScreen
import com.finsmart.app.ui.screens.welcome.WelcomeScreen

@Composable
fun FinSmartNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val startRoute = if (container.authRepository.isSignedIn()) Routes.HOME else Routes.WELCOME
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val selectTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            NavHost(navController = navController, startDestination = startRoute) {
                composable(Routes.WELCOME) {
                    WelcomeScreen(
                        onRegister = { navController.navigate(Routes.REGISTER) },
                        onLogin = { navController.navigate(Routes.LOGIN) },
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onSuccess = {
                            navController.navigate(Routes.HOME) {

                                popUpTo(Routes.WELCOME) { inclusive = true }
                            }
                        },
                        onBackToLogin = { navController.navigate(Routes.LOGIN) },
                        container = container,
                    )
                }
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onSuccess = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.WELCOME) { inclusive = true }
                            }
                        },
                        onBackToRegister = { navController.navigate(Routes.REGISTER) },
                        container = container,
                    )
                }

                composable(Routes.HOME) {
                    HomeScreen(
                        onUploadStatement = { selectTab(Routes.IMPORT) },
                        container = container,
                    )
                }
                composable(Routes.IMPORT) {
                    ImportScreen(
                        onBack = { selectTab(Routes.HOME) },
                        onGuide = { navController.navigate(Routes.GUIDE) },
                        onParsed = { navController.navigate(Routes.PREVIEW) },
                        container = container,
                    )
                }
                composable(Routes.GOALS) {
                    GoalsScreen(
                        onCreateGoal = { navController.navigate(Routes.GOAL_CREATE) },
                        onTopUp = { goalId -> navController.navigate("goal_top_up/$goalId") },
                        container = container,
                    )
                }
                composable(Routes.ARTICLES) {
                    ArticlesScreen(
                        onOpenArticle = { id -> navController.navigate("article_detail/$id") },
                        container = container,
                    )
                }
                composable(Routes.ADVICE) {
                    AdviceScreen(container = container)
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onHistory = { navController.navigate(Routes.HISTORY) },
                        onTransactions = { navController.navigate(Routes.TRANSACTIONS) },
                        onLogout = {
                            navController.navigate(Routes.WELCOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        container = container,
                    )
                }

                composable(Routes.GUIDE) {
                    ImportGuideScreen(onClose = { navController.popBackStack() })
                }
                composable(Routes.PREVIEW) {
                    StatementPreviewScreen(
                        onConfirmed = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        container = container,
                    )
                }
                composable(Routes.HISTORY) {
                    HistoryScreen(onBack = { navController.popBackStack() }, container = container)
                }
                composable(Routes.TRANSACTIONS) {
                    TransactionsScreen(
                        onBack = { navController.popBackStack() },
                        onAddTransaction = { navController.navigate(Routes.TRANSACTION_CREATE) },
                        container = container,
                    )
                }
                composable(Routes.TRANSACTION_CREATE) {
                    TransactionCreateScreen(onBack = { navController.popBackStack() }, container = container)
                }
                composable(Routes.GOAL_CREATE) {
                    GoalCreateScreen(onBack = { navController.popBackStack() }, container = container)
                }
                composable("goal_top_up/{goalId}") { entry ->
                    val goalId = entry.arguments?.getString("goalId") ?: return@composable
                    GoalTopUpScreen(
                        goalId = goalId,
                        onBack = { navController.popBackStack() },
                        container = container,
                    )
                }
                composable("article_detail/{articleId}") { entry ->
                    val articleId = entry.arguments?.getString("articleId") ?: return@composable
                    ArticleDetailScreen(
                        articleId = articleId,
                        onBack = { navController.popBackStack() },
                        container = container,
                    )
                }
            }
        }

        if (currentRoute in TAB_ROUTES) {
            BottomNavBar(
                currentRoute = currentRoute ?: Routes.HOME,
                onTabSelected = selectTab,
                modifier = Modifier.navigationBarsPadding(),
            )
        }
    }
}
