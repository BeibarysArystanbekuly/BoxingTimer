package com.example.timerboxing.data.remote

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import com.example.timerboxing.domain.model.Workout

internal fun workoutPresets(strings: AppStrings) = listOf(
    Workout(1, strings.get(R.string.preset_classic_boxing), "Boxing", 10, 180, 60),
    Workout(2, strings.get(R.string.preset_amateur_boxing), "Boxing", 3, 120, 60),
    Workout(3, strings.get(R.string.preset_mma), "MMA", 5, 300, 60),
    Workout(4, strings.get(R.string.preset_beginner_boxing), "Boxing", 3, 120, 90),
    Workout(5, strings.get(R.string.preset_speed_boxing), "Boxing", 8, 60, 30),
    Workout(6, strings.get(R.string.preset_heavy_bag), "Bag Work", 6, 180, 60),
    Workout(7, strings.get(R.string.preset_shadow_boxing), "Boxing", 5, 120, 30),
    Workout(8, strings.get(R.string.preset_kickboxing), "Kickboxing", 5, 180, 60),
    Workout(9, strings.get(R.string.preset_endurance_boxing), "Boxing", 12, 180, 30),
    Workout(10, strings.get(R.string.preset_custom_training), "Custom", 5, 180, 60)
)
