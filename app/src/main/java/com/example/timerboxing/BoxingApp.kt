package com.example.timerboxing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.timerboxing.data.repository.SavedExercises
import com.example.timerboxing.presentation.exerciselist.SavedExercisesRoute
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.timerboxing.presentation.browse.BrowseScreen
import com.example.timerboxing.presentation.profile.ProfileRoute
import com.example.timerboxing.presentation.profile.EditProfileRoute
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import com.example.timerboxing.presentation.auth.AuthScreen
import com.example.timerboxing.presentation.auth.AuthViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.timerboxing.presentation.workoutdetail.WorkoutDetailRoute
import com.example.timerboxing.presentation.exerciselist.ExerciseListRoute
import com.example.timerboxing.presentation.workoutlist.WorkoutListRoute
import com.example.timerboxing.presentation.workoutsettings.WorkoutSettingsRoute
import com.example.timerboxing.presentation.nearbygyms.NearbyGymsRoute

@Composable
fun BoxingApp(authModel: AuthViewModel = koinViewModel()) {
    val userId by authModel.userId.collectAsStateWithLifecycle()
    val authState by authModel.uiState.collectAsStateWithLifecycle()
    val uid = userId
    if (uid == null) {
        TrackScreenView("auth")
        AuthScreen(authState, authModel::submit, authModel::clearError)
    } else {
        key(uid) { AuthenticatedApp(uid, authModel::signOut) }
    }
}

@Composable
private fun AuthenticatedApp(userId: String, onSignOut: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val savedExercises = remember(context, userId) { SavedExercises(context, userId) }
    val snackbarHost = remember { SnackbarHostState() }
    var retrySync by remember { mutableIntStateOf(0) }
    DisposableEffect(savedExercises, retrySync) {
        val listener = savedExercises.listen()
        onDispose { listener.remove() }
    }
    LaunchedEffect(savedExercises, retrySync) { savedExercises.migrateLegacy() }
    val syncError = savedExercises.error
    LaunchedEffect(syncError) {
        if (syncError != null) {
            val result = snackbarHost.showSnackbar(syncError, actionLabel = "Retry", withDismissAction = true)
            savedExercises.clearError()
            if (result == SnackbarResult.ActionPerformed) retrySync++
        }
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHost) },
        bottomBar = {
            if (mainTabs.any { it.route == currentRoute }) {
                NavigationBar {
                    mainTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        AuthenticatedNavHost(
            navController = navController,
            onSignOut = onSignOut,
            savedExercises = savedExercises,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }
}

private data class MainTab(val route: String, val label: String, val icon: Int)

private val mainTabs = listOf(
    MainTab("workouts", "Workouts", R.drawable.ic_workouts),
    MainTab("browse", "Browse", R.drawable.ic_browse),
    MainTab("profile", "Profile", R.drawable.ic_profile),
)

@Composable
private fun AuthenticatedNavHost(
    navController: NavHostController,
    onSignOut: () -> Unit,
    savedExercises: SavedExercises,
    modifier: Modifier = Modifier,
) {
    val openSaved = {
        navController.navigate("profile/saved-exercises") { launchSingleTop = true }
    }
    NavHost(navController = navController, startDestination = "workouts", modifier = modifier) {
        composable("workouts") {
            WorkoutListRoute(onWorkoutClick = { workoutId ->
                navController.navigate("workout/$workoutId") { launchSingleTop = true }
            })
        }
        composable("browse") {
            TrackScreenView("browse")
            BrowseScreen(
                onExercises = { navController.navigate("exercises") { launchSingleTop = true } },
                onNearbyGyms = { navController.navigate("gyms") { launchSingleTop = true } },
            )
        }
        composable("profile") {
            ProfileRoute(
                onEditProfile = { navController.navigate("profile/edit") { launchSingleTop = true } },
                onSignOut = onSignOut,
                onSavedExercises = openSaved,
            )
        }
        composable("profile/edit") {
            EditProfileRoute(onBack = { navController.popBackStack() })
        }
        composable("gyms") {
            NearbyGymsRoute(onBack = { navController.popBackStack() })
        }
        composable("exercises") {
            ExerciseListRoute(
                onBack = { navController.popBackStack() },
                onSavedExercises = openSaved,
                savedExercises = savedExercises,
            )
        }
        composable("profile/saved-exercises") {
            SavedExercisesRoute(savedExercises, onBack = { navController.popBackStack() })
        }
        composable(
            route = "workout/{workoutId}",
            arguments = listOf(navArgument("workoutId") { type = NavType.IntType })
        ) { entry ->
            WorkoutDetailRoute(
                onBack = { navController.popBackStack() },
                onSettings = {
                    navController.navigate("settings/${entry.arguments?.getInt("workoutId")}") { launchSingleTop = true }
                }
            )
        }
        composable(
            route = "settings/{workoutId}",
            arguments = listOf(navArgument("workoutId") { type = NavType.IntType })
        ) {
            WorkoutSettingsRoute(
                onBack = { navController.popBackStack() },
                onSaved = { workoutId ->
                    navController.popBackStack("workout/$workoutId", inclusive = false)
                }
            )
        }
    }
}
