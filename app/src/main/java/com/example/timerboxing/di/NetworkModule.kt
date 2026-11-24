package com.example.timerboxing.di

import com.example.timerboxing.BuildConfig
import com.example.timerboxing.data.remote.ExerciseApi
import com.example.timerboxing.data.remote.NearbyGymsApi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

val networkModule = module {
    single {
        OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                else HttpLoggingInterceptor.Level.NONE
            })
            .build()
    }
    single(named("nearbyGymsClient")) {
        get<OkHttpClient>().newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "TimerBoxingApp/1.0 (Android; com.example.timerboxing)")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .build()
    }
    single(named("exerciseRetrofit")) {
        Retrofit.Builder()
            .baseUrl(ExerciseApi.BASE_URL)
            .client(get())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    single(named("nearbyGymsRetrofit")) {
        Retrofit.Builder()
            .baseUrl("https://overpass-api.de/api/")
            .client(get(named("nearbyGymsClient")))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    single { get<Retrofit>(named("exerciseRetrofit")).create(ExerciseApi::class.java) }
    single { get<Retrofit>(named("nearbyGymsRetrofit")).create(NearbyGymsApi::class.java) }
}
