package com.example.timerboxing

import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.remember
import com.example.timerboxing.presentation.exerciselist.SavedExercisesRoute
import com.example.timerboxing.presentation.exerciselist.SavedExercisesViewModel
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
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.example.timerboxing.domain.repository.WorkoutRepository
import com.example.timerboxing.presentation.auth.AuthScreen
import com.example.timerboxing.presentation.auth.AuthViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.timerboxing.presentation.workoutdetail.WorkoutDetailRoute
import com.example.timerboxing.presentation.exerciselist.ExerciseListRoute
import com.example.timerboxing.presentation.workoutlist.ProfileTimersViewModel
import com.example.timerboxing.presentation.workoutlist.WorkoutListRoute
import com.example.timerboxing.presentation.workoutsettings.WorkoutSettingsRoute

@Composable
fun BoxingApp(authModel: AuthViewModel = koinViewModel()) {
    val authState by authModel.uiState.collectAsStateWithLifecycle()
    val uid = authState.userId
    if (uid == null) {
        TrackScreenView("auth")
        AuthScreen(authState, authModel::submit, authModel::clearError)
    } else {
        key(uid) { AuthenticatedApp(uid, authModel::signOut) }
    }
}

@Composable
private fun AuthenticatedApp(userId: String, onSignOut: () -> Unit) {
    val model = koinViewModel<SavedExercisesViewModel>(key = "saved-exercises/$userId") {
        parametersOf(userId)
    }
    val workoutModel = koinViewModel<ProfileTimersViewModel>(key = "profile-timers/$userId") {
        parametersOf(userId)
    }
    val state by model.uiState.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(model) { model.sync() }
    val retryLabel = stringResource(R.string.retry)
    val syncError = state.syncError
    LaunchedEffect(model, syncError) {
        if (syncError != null) {
            val result = snackbarHost.showSnackbar(syncError, actionLabel = retryLabel, withDismissAction = true)
            model.onSyncErrorDismissed(retry = result == SnackbarResult.ActionPerformed)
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
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        AuthenticatedNavHost(
            navController = navController,
            onSignOut = onSignOut,
            savedExercises = model,
            workoutRepository = workoutModel.repository,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }
}

private data class MainTab(val route: String, @param:androidx.annotation.StringRes val label: Int, val icon: Int)

private val mainTabs = listOf(
    MainTab("workouts", R.string.workouts, R.drawable.ic_workouts),
    MainTab("browse", R.string.browse, R.drawable.ic_browse),
    MainTab("profile", R.string.profile, R.drawable.ic_profile),
)

@Composable
private fun AuthenticatedNavHost(
    navController: NavHostController,
    onSignOut: () -> Unit,
    savedExercises: SavedExercisesViewModel,
    workoutRepository: WorkoutRepository,
    modifier: Modifier = Modifier,
) {
    val openSaved = {
        navController.navigate("profile/saved-exercises") { launchSingleTop = true }
    }
    NavHost(navController = navController, startDestination = "workouts", modifier = modifier) {
        composable("workouts") {
            WorkoutListRoute(
                onWorkoutClick = { workoutId ->
                    navController.navigate("workout/$workoutId") { launchSingleTop = true }
                },
                model = koinViewModel { parametersOf(workoutRepository) },
            )
        }
        composable("browse") {
            TrackScreenView("browse")
            BrowseScreen(
                onExercises = { navController.navigate("exercises") { launchSingleTop = true } },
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
                model = koinViewModel { parametersOf(workoutRepository) },
                onBack = { navController.popBackStack() },
                onWorkoutSelected = { workoutId ->
                    navController.navigate("workout/$workoutId") {
                        popUpTo(entry.destination.id) { inclusive = true }
                    }
                },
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
                model = koinViewModel { parametersOf(workoutRepository) },
                onBack = { navController.popBackStack() },
                onSaved = { workoutId ->
                    navController.popBackStack("workout/$workoutId", inclusive = false)
                }
            )
        }
    }
}
