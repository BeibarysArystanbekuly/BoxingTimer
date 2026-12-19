package com.example.timerboxing.data.repository

import com.example.timerboxing.R
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.timerboxing.domain.model.Exercise
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

internal class SavedExercises(
    private val context: Context,
    private val userId: String,
    firestore: FirebaseFirestore,
) {
    private val preferences = context.getSharedPreferences("saved_exercises", Context.MODE_PRIVATE)
    private val bookmarks = firestore
        .collection("bookmarkAccounts").document(userId).collection("exercises")
    private val gson = Gson()
    private var legacy by mutableStateOf(loadLegacy())
    private var cloud by mutableStateOf<Map<Int, Exercise?>>(emptyMap())

    var hasSnapshot by mutableStateOf(false)
        private set

    var loadError by mutableStateOf<String?>(null)
        private set

    val items: List<Exercise>
        get() {
            val saved = cloud
            return saved.values.filterNotNull() + legacy.filterNot { it.id in saved }
        }

    var error by mutableStateOf<String?>(null)
        private set

    fun listen() = bookmarks.addSnapshotListener { snapshot, failure ->
        if (failure != null) {
            loadError = context.getString(R.string.could_not_load_saved_exercises)
        } else if (snapshot != null) {
            loadError = null
            cloud = snapshot.documents.mapNotNull { document ->
                val id = document.id.toIntOrNull() ?: return@mapNotNull null
                id to document.getString("exercise")?.let { json ->
                    try {
                        gson.fromJson(json, Exercise::class.java)?.takeIf { it.id == id }
                    } catch (_: JsonParseException) {
                        null
                    }
                }
            }.toMap()
            hasSnapshot = true
        }
    }

    fun retryLoad() {
        hasSnapshot = false
        loadError = null
    }

    fun toggle(exercise: Exercise) {
        val document = bookmarks.document(exercise.id.toString())
        val data = if (items.any { it.id == exercise.id }) emptyMap()
            else mapOf("exercise" to gson.toJson(exercise))
        // Keep a record of removals so an older device cannot re-import them.
        document.set(data).addOnFailureListener {
            error = context.getString(R.string.could_not_update_saved_exercises)
        }
    }

    suspend fun migrateLegacy() {
        for (exercise in legacy) {
            val document = bookmarks.document(exercise.id.toString())
            try {
                bookmarks.firestore.runTransaction { transaction ->
                    if (!transaction.get(document).exists()) {
                        transaction.set(document, mapOf("exercise" to gson.toJson(exercise)))
                    }
                }.await()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = context.getString(R.string.could_not_sync_bookmarks_saved_on_this)
                return
            }
        }
        legacy = emptyList()
        preferences.edit().remove(userId).apply()
    }

    fun clearError() {
        error = null
    }

    private fun loadLegacy(): List<Exercise> = try {
        gson.fromJson(preferences.getString(userId, null), Array<Exercise>::class.java)
            ?.toList().orEmpty()
    } catch (_: JsonParseException) {
        emptyList()
    }
}
