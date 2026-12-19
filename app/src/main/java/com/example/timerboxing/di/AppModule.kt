package com.example.timerboxing.di

import com.example.timerboxing.AppStrings
import android.content.Context
import androidx.room.Room
import com.example.timerboxing.data.local.BoxingDatabase
import com.example.timerboxing.data.repository.CachedExerciseRepository
import com.example.timerboxing.data.remote.WorkoutStore
import com.example.timerboxing.data.repository.FirebaseWorkoutRepository
import com.example.timerboxing.data.repository.SavedExercises
import com.example.timerboxing.presentation.exerciselist.SavedExercisesViewModel
import com.example.timerboxing.data.analytics.FirebaseAppAnalytics
import com.example.timerboxing.domain.analytics.AppAnalytics
import com.example.timerboxing.data.repository.ExerciseRepositoryImpl
import com.example.timerboxing.data.repository.FirebaseAuthRepository
import com.example.timerboxing.data.repository.FirebaseProfileRepository
import com.example.timerboxing.domain.repository.ProfileRepository
import com.example.timerboxing.presentation.profile.ProfileViewModel
import com.example.timerboxing.data.repository.NotesRepositoryImpl
import com.example.timerboxing.domain.repository.NotesRepository
import com.example.timerboxing.presentation.notes.NotesViewModel
import com.example.timerboxing.domain.repository.AuthRepository
import com.example.timerboxing.domain.repository.ExerciseRepository
import com.example.timerboxing.domain.repository.WorkoutRepository
import com.example.timerboxing.presentation.auth.AuthViewModel
import com.example.timerboxing.presentation.exerciselist.ExerciseListViewModel
import com.example.timerboxing.presentation.workoutdetail.WorkoutDetailViewModel
import com.example.timerboxing.presentation.workoutlist.ProfileTimersViewModel
import com.example.timerboxing.presentation.workoutlist.WorkoutListViewModel
import com.example.timerboxing.presentation.workoutsettings.WorkoutSettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.core.parameter.parametersOf

val appModule = module {
    single {
        val context = androidContext()
        AppStrings { id, args -> context.getString(id, *args) }
    }
    single<AppAnalytics> { FirebaseAppAnalytics(get()) }

    single<AuthRepository> { FirebaseAuthRepository(get()) }
    single<ProfileRepository> { FirebaseProfileRepository(get(), androidContext()) }
    single<NotesRepository> { NotesRepositoryImpl(get(), get(), get()) }
    single { Room.databaseBuilder(androidContext(), BoxingDatabase::class.java, "boxing.db").build() }
    single<ExerciseRepository> {
        CachedExerciseRepository(ExerciseRepositoryImpl(get(), get()), get<BoxingDatabase>().exerciseCatalog())
    }

    single { WorkoutStore(androidContext()) }
    factory<WorkoutRepository> { (userId: String) -> FirebaseWorkoutRepository(get(), get(), userId, get()) }
    factory { (userId: String) -> SavedExercises(androidContext(), userId, get()) }

    viewModel { (userId: String) ->
        SavedExercisesViewModel(get { parametersOf(userId) })
    }
    viewModel { (userId: String) ->
        ProfileTimersViewModel(get { parametersOf(userId) })
    }
    viewModel { AuthViewModel(get(), get()) }
    viewModel { ProfileViewModel(get(), get()) }
    viewModel { NotesViewModel(get(), get(), get()) }
    viewModel { ExerciseListViewModel(get(), get()) }
    viewModel { (repository: WorkoutRepository) ->
        WorkoutListViewModel(
            get(),
            repository,
            androidContext().getSharedPreferences("workout_list", Context.MODE_PRIVATE),
        )
    }
    viewModel { (repository: WorkoutRepository) -> WorkoutDetailViewModel(get(), repository, get()) }
    viewModel { (repository: WorkoutRepository) -> WorkoutSettingsViewModel(get(), repository, get()) }
}
