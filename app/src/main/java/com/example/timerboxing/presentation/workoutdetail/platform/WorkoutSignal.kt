package com.example.timerboxing.presentation.workoutdetail.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.timerboxing.R
import com.example.timerboxing.domain.model.WorkoutSound

@Composable
internal fun rememberWorkoutSignal(): WorkoutSignal? {
    if (LocalInspectionMode.current) return null
    val context = LocalContext.current.applicationContext
    val signal = remember(context) { WorkoutSignal(context) }
    DisposableEffect(signal) {
        onDispose { signal.stopAll() }
    }
    return signal
}

internal class WorkoutSignal(private val context: Context) {
    private val players = mutableMapOf<WorkoutSound, MediaPlayer>()
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun play(sound: WorkoutSound) {
        players.remove(sound)?.release()
        val resourceId = when (sound) {
            WorkoutSound.BELL -> R.raw.bell_ring
            WorkoutSound.ROUND_WARNING -> R.raw.last_seconds_ring
            WorkoutSound.REST_WARNING -> R.raw.hammer_ring
            WorkoutSound.PERIODIC_ALERT -> R.raw.period_alert_ring
        }
        val player = MediaPlayer()
        players[sound] = player
        try {
            player.setAudioAttributes(audioAttributes)
            context.resources.openRawResourceFd(resourceId).use { source ->
                player.setDataSource(source.fileDescriptor, source.startOffset, source.length)
            }
            player.setOnPreparedListener {
                if (players[sound] === it) it.start()
            }
            player.setOnCompletionListener { release(sound, it) }
            player.setOnErrorListener { failedPlayer, what, extra ->
                Log.w("WorkoutSignal", "Playback failed for $sound ($what, $extra)")
                release(sound, failedPlayer)
                true
            }
            player.prepareAsync()
        } catch (exception: Exception) {
            Log.w("WorkoutSignal", "Could not prepare $sound", exception)
            release(sound, player)
        }
    }

    fun stopAll() {
        players.values.forEach { it.release() }
        players.clear()
    }

    private fun release(sound: WorkoutSound, player: MediaPlayer) {
        if (players[sound] === player) {
            players.remove(sound)
            player.release()
        }
    }
}
