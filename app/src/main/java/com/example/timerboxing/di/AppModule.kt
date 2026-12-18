package com.example.timerboxing.di

import com.example.timerboxing.data.remote.WorkoutStore
import com.example.timerboxing.data.analytics.FirebaseAppAnalytics
import com.example.timerboxing.domain.analytics.AppAnalytics
import com.example.timerboxing.data.repository.ExerciseRepositoryImpl
import com.example.timerboxing.data.repository.FirebaseAuthRepository
import com.example.timerboxing.data.repository.FirebaseProfileRepository
import com.example.timerboxing.domain.repository.ProfileRepository
import com.example.timerboxing.presentation.profile.ProfileViewModel
import com.example.timerboxing.data.repository.NearbyGymsRepositoryImpl
import com.example.timerboxing.data.repository.WorkoutRepositoryImpl
import com.example.timerboxing.data.repository.NotesRepositoryImpl
import com.example.timerboxing.domain.repository.NotesRepository
import com.example.timerboxing.presentation.notes.NotesViewModel
import com.example.timerboxing.domain.repository.AuthRepository
import com.example.timerboxing.domain.repository.ExerciseRepository
import com.example.timerboxing.domain.repository.NearbyGymsRepository
import com.example.timerboxing.domain.repository.WorkoutRepository
import com.example.timerboxing.presentation.auth.AuthViewModel
import com.example.timerboxing.presentation.exerciselist.ExerciseListViewModel
import com.example.timerboxing.presentation.nearbygyms.ApproximateLocationProvider
import com.example.timerboxing.presentation.nearbygyms.NearbyGymsViewModel
import com.example.timerboxing.presentation.workoutdetail.WorkoutDetailViewModel
import com.example.timerboxing.presentation.workoutlist.WorkoutListViewModel
import com.example.timerboxing.presentation.workoutsettings.WorkoutSettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<AppAnalytics> { FirebaseAppAnalytics(get()) }
    single { WorkoutStore(androidContext()) }
    single { ApproximateLocationProvider(androidContext()) }

    single<AuthRepository> { FirebaseAuthRepository(get()) }
    single<ProfileRepository> { FirebaseProfileRepository(get(), androidContext()) }
    single<NotesRepository> { NotesRepositoryImpl(get(), get()) }
    single<ExerciseRepository> { ExerciseRepositoryImpl(get()) }
    single<NearbyGymsRepository> { NearbyGymsRepositoryImpl(get()) }
    single<WorkoutRepository> {
        val store = get<WorkoutStore>()
        WorkoutRepositoryImpl(store::load, store::save)
    }

    viewModel { AuthViewModel(get()) }
    viewModel { ProfileViewModel(get()) }
    viewModel { NotesViewModel(get(), get()) }
    viewModel { ExerciseListViewModel(get()) }
    viewModel { WorkoutListViewModel(get()) }
    viewModel { WorkoutDetailViewModel(get(), get()) }
    viewModel { WorkoutSettingsViewModel(get(), get()) }
    viewModel {
        NearbyGymsViewModel(
            get<ApproximateLocationProvider>()::currentLocation,
            get<NearbyGymsRepository>(),
        )
    }
}
