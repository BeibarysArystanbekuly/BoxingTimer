package com.example.timerboxing

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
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
import com.example.timerboxing.presentation.notes.NotesRoute

@Composable
fun BoxingApp(authModel: AuthViewModel = koinViewModel()) {
    val userId by authModel.userId.collectAsStateWithLifecycle()
    val authState by authModel.uiState.collectAsStateWithLifecycle()
    if (userId == null) {
        TrackScreenView("auth")
        AuthScreen(authState, authModel::submit, authModel::clearError)
    } else {
        key(userId) { AuthenticatedApp(authModel::signOut) }
    }
}

@Composable
private fun AuthenticatedApp(onSignOut: () -> Unit) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "workouts") {
        composable("workouts") {
            WorkoutListRoute(onWorkoutClick = { workoutId ->
                navController.navigate("workout/$workoutId") { launchSingleTop = true }
            }, onBrowseExercises = {
                navController.navigate("exercises") { launchSingleTop = true }
            }, onFindGyms = {
                navController.navigate("gyms") { launchSingleTop = true }
            }, onNotes = {
                navController.navigate("notes") { launchSingleTop = true }
            }, onSignOut = onSignOut)
        }
        composable("notes") {
            NotesRoute(onBack = { navController.popBackStack() })
        }
        composable("gyms") {
            NearbyGymsRoute(onBack = { navController.popBackStack() })
        }
        composable("exercises") {
            ExerciseListRoute(onBack = { navController.popBackStack() })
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
