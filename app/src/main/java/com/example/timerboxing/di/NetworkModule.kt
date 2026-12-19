package com.example.timerboxing.di

import com.example.timerboxing.BuildConfig
import com.example.timerboxing.data.remote.ExerciseApi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

val networkModule = module {
    single {
        OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                else HttpLoggingInterceptor.Level.NONE
            })
            .build()
    }
    single(named("exerciseRetrofit")) {
        Retrofit.Builder()
            .baseUrl(ExerciseApi.BASE_URL)
            .client(get())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    single { get<Retrofit>(named("exerciseRetrofit")).create(ExerciseApi::class.java) }
}
