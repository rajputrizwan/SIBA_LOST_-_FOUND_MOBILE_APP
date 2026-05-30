package edu.sibau.lostandfound.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.screens.about.AboutAppScreen
import edu.sibau.lostandfound.ui.screens.admin.AdminDashboardScreen
import edu.sibau.lostandfound.ui.screens.admin.ReportedPostsScreen
import edu.sibau.lostandfound.ui.screens.auth.ForgotPasswordScreen
import edu.sibau.lostandfound.ui.screens.auth.LoginScreen
import edu.sibau.lostandfound.ui.screens.auth.RegisterScreen
import edu.sibau.lostandfound.ui.screens.home.HomeScreen
import edu.sibau.lostandfound.ui.screens.item.AddItemScreen
import edu.sibau.lostandfound.ui.screens.item.EditItemScreen
import edu.sibau.lostandfound.ui.screens.item.ItemDetailScreen
import edu.sibau.lostandfound.ui.screens.myposts.MyPostsScreen
import edu.sibau.lostandfound.ui.screens.profile.EditProfileScreen
import edu.sibau.lostandfound.ui.screens.profile.ProfileScreen
import edu.sibau.lostandfound.ui.screens.saved.SavedItemsScreen
import edu.sibau.lostandfound.ui.screens.search.SearchScreen
import edu.sibau.lostandfound.ui.screens.splash.SplashScreen
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.viewmodel.AuthViewModel

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = viewModel()
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val authUserId by authViewModel.currentUserIdState.collectAsState()
    val authReady by authViewModel.authReadyState.collectAsState()
    val currentUserId = currentUser?.userId?.takeIf { it.isNotBlank() } ?: authUserId
    var postsRefreshVersion by remember { mutableStateOf(0) }
    var registrationSuccessMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        authViewModel.checkAuth()
    }

    fun navigateBottom(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
            popUpTo(Routes.HOME) { saveState = true }
        }
    }

    fun navigateAfterAuth() {
        authViewModel.checkAuth()
        navController.navigate(Routes.HOME) {
            popUpTo(Routes.LOGIN) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun notifyPostsChanged() {
        postsRefreshVersion += 1
    }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                isLoggedIn = authViewModel::isLoggedIn,
                onFinished = { loggedIn ->
                    if (loggedIn) authViewModel.checkAuth()
                    navController.navigate(if (loggedIn) Routes.HOME else Routes.LOGIN) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                authViewModel = authViewModel,
                onLoginSuccess = ::navigateAfterAuth,
                onRegisterClick = { navController.navigate(Routes.REGISTER) },
                onForgotPasswordClick = { navController.navigate(Routes.FORGOT_PASSWORD) },
                registrationSuccessMessage = registrationSuccessMessage,
                onRegistrationSuccessMessageShown = { registrationSuccessMessage = null }
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                authViewModel = authViewModel,
                onRegisterSuccess = {
                    registrationSuccessMessage =
                        "A verification email has been sent. Please verify your email before logging in."
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.REGISTER) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onLoginClick = { navController.popBackStack() }
            )
        }
        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                authViewModel = authViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                currentUser = currentUser,
                currentUserId = currentUserId,
                isAuthReady = authReady,
                postsRefreshVersion = postsRefreshVersion,
                currentRoute = Routes.HOME,
                onNavigate = ::navigateBottom,
                onAddItem = { navController.navigate(Routes.ADD_ITEM) },
                onItemClick = { navController.navigate(Routes.itemDetail(it)) }
            )
        }
        composable(Routes.ADD_ITEM) {
            AddItemScreen(
                currentUser = currentUser,
                onBack = { navController.popBackStack() },
                onSaved = {
                    notifyPostsChanged()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME)
                        launchSingleTop = true
                        restoreState = false
                    }
                }
            )
        }
        composable(
            route = Routes.ITEM_DETAIL,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            ItemDetailScreen(
                itemId = itemId,
                currentUser = currentUser,
                currentUserId = currentUserId,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.editItem(it)) },
                onMatchClick = { navController.navigate(Routes.itemDetail(it)) },
                onPostChanged = ::notifyPostsChanged
            )
        }
        composable(
            route = Routes.EDIT_ITEM,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            EditItemScreen(
                itemId = itemId,
                currentUser = currentUser,
                onBack = { navController.popBackStack() },
                onSaved = {
                    notifyPostsChanged()
                    navController.popBackStack()
                }
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                currentUserId = currentUserId,
                isAuthReady = authReady,
                currentRoute = Routes.SEARCH,
                onNavigate = ::navigateBottom,
                onItemClick = { navController.navigate(Routes.itemDetail(it)) }
            )
        }
        composable(Routes.SAVED_ITEMS) {
            SavedItemsScreen(
                userId = currentUserId,
                currentRoute = Routes.SAVED_ITEMS,
                onNavigate = ::navigateBottom,
                onItemClick = { navController.navigate(Routes.itemDetail(it)) }
            )
        }
        composable(Routes.MY_POSTS) {
            MyPostsScreen(
                userId = currentUserId,
                currentRoute = Routes.MY_POSTS,
                onNavigate = ::navigateBottom,
                onItemClick = { navController.navigate(Routes.itemDetail(it)) },
                onEditClick = { navController.navigate(Routes.editItem(it)) }
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                authViewModel = authViewModel,
                currentRoute = Routes.PROFILE,
                onNavigate = { route ->
                    if (route == Routes.ABOUT) navController.navigate(Routes.ABOUT) else navigateBottom(route)
                },
                onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                onLoggedOut = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.EDIT_PROFILE) {
            EditProfileScreen(
                authViewModel = authViewModel,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
        composable(Routes.ADMIN) {
            if (currentUser?.role == Constants.ROLE_ADMIN) {
                AdminDashboardScreen(
                    onBack = { navController.popBackStack() },
                    onReportedPosts = { navController.navigate(Routes.REPORTED_POSTS) },
                    onItemClick = { navController.navigate(Routes.itemDetail(it)) }
                )
            } else {
                ErrorMessage("Only admin users can open this screen.")
            }
        }
        composable(Routes.REPORTED_POSTS) {
            if (currentUser?.role == Constants.ROLE_ADMIN) {
                ReportedPostsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenItem = { navController.navigate(Routes.itemDetail(it)) }
                )
            } else {
                ErrorMessage("Only admin users can open reported posts.")
            }
        }
        composable(Routes.ABOUT) {
            AboutAppScreen(onBack = { navController.popBackStack() })
        }
    }
}
