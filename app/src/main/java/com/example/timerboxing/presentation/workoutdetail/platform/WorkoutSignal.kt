package com.example.timerboxing.presentation.workoutdetail.platform

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.timerboxing.presentation.workoutdetail.WorkoutSound

@Composable
internal fun rememberWorkoutSignal(): (WorkoutSound) -> Unit {
    if (LocalInspectionMode.current) return {}
    val signal = remember { WorkoutSignal() }
    DisposableEffect(signal) {
        signal.initialize()
        onDispose { signal.release() }
    }
    return remember(signal) { { sound -> signal.play(sound) } }
}

private class WorkoutSignal {
    private var tone: ToneGenerator? = null

    fun initialize() {
        tone = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        } catch (_: RuntimeException) {
            null
        }
    }

    fun play(sound: WorkoutSound) {
        when (sound) {
            WorkoutSound.ROUND_START -> tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
            WorkoutSound.ROUND_END -> tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
            WorkoutSound.ALERT -> tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
        }
    }

    fun release() {
        tone?.release()
        tone = null
    }
}
