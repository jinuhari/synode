package com.synode.app.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.synode.app.ui.screens.AuthScreen
import com.synode.app.ui.screens.HomeScreen
import com.synode.app.ui.viewmodel.SynodeViewModel

object Routes {
    const val AUTH = "auth"
    const val HOME = "home"
}

@Composable
fun SynodeNavGraph(
    navController: NavHostController,
    viewModel: SynodeViewModel
) {
    val authState by viewModel.authState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val startDestination = if (authState != null) Routes.HOME else Routes.AUTH

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.AUTH) {
            AuthScreen(
                onLogin = { email, password -> viewModel.signIn(email, password) },
                onSignUp = { email, password -> viewModel.signUp(email, password) },
                isLoading = isLoading,
                errorMessage = errorMessage
            )
            LaunchedEffect(authState) {
                if (authState != null) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                }
            }
        }
        composable(Routes.HOME) {
            HomeScreen(viewModel = viewModel)
            LaunchedEffect(authState) {
                if (authState == null) {
                    navController.navigate(Routes.AUTH) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            }
        }
    }
}
