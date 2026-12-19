package com.example.timerboxing.data.repository

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import com.example.timerboxing.data.remote.WorkoutStore
import com.example.timerboxing.data.remote.workoutPresets
import com.example.timerboxing.domain.model.Workout
import com.example.timerboxing.domain.repository.WorkoutRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal class FirebaseWorkoutRepository(
    private val strings: AppStrings,
    private val store: WorkoutStore,
    private val userId: String,
    private val db: FirebaseFirestore,
) : WorkoutRepository {
    private val timers = db.collection("users").document(userId).collection("timers")
    private val mutex = Mutex()
    private val workoutPresets = workoutPresets(strings)
    private val items = MutableStateFlow(workoutPresets)
    override val workouts = items.asStateFlow()

    override fun observeWorkout(workoutId: Int) =
        workouts.map { list -> list.find { it.id == workoutId } }.distinctUntilChanged()

    override suspend fun getItems(): List<Workout> = mutex.withLock {
        val legacy = withContext(Dispatchers.IO) { store.legacyFor(userId) }
        for (workout in legacy) {
            val document = timers.document(workout.id.toString())
            db.runTransaction { transaction ->
                if (!transaction.get(document).exists()) {
                    transaction.set(document, workout.toFields())
                }
            }.await()
        }
        if (legacy.isNotEmpty()) {
            withContext(Dispatchers.IO) { store.finishImport() }
        }

        val documents = timers.get().await().documents
        val removedIds = documents.filter { it.data?.isEmpty() == true }.map { it.id }.toSet()
        val saved = documents.mapNotNull { it.toWorkout() }
        (workoutPresets.filterNot { it.id.toString() in removedIds } + saved)
            .associateBy { it.id }.values.sortedBy { it.id }
            .also { items.value = it }
    }

    override suspend fun create(name: String) {
        getItems()
        mutex.withLock {
            val firstId = (items.value.maxOfOrNull { it.id } ?: 0) + 1
            val workout = db.runTransaction { transaction ->
                var id = firstId
                var document = timers.document(id.toString())
                while (transaction.get(document).exists()) {
                    id++
                    document = timers.document(id.toString())
                }
                val created = Workout(id, name, "Custom", 4, 180, 60)
                transaction.set(document, created.toFields())
                created
            }.await()
            items.value = (items.value + workout).sortedBy { it.id }
        }
    }

    override suspend fun save(workout: Workout) = mutex.withLock {
        val document = timers.document(workout.id.toString())
        db.runTransaction { transaction ->
            check(transaction.get(document).data?.isEmpty() != true) { strings.get(R.string.this_workout_was_deleted) }
            transaction.set(document, workout.toFields())
        }.await()
        items.value = (items.value.filterNot { it.id == workout.id } + workout).sortedBy { it.id }
    }

    override suspend fun delete(workoutId: Int) = mutex.withLock {
        // Keep the ID reserved and suppress the built-in preset on future loads.
        timers.document(workoutId.toString()).set(emptyMap<String, Any>()).await()
        items.value = items.value.filterNot { it.id == workoutId }
    }

    private fun Workout.toFields() = mapOf(
        "name" to name,
        "category" to category,
        "rounds" to rounds,
        "workSeconds" to workSeconds,
        "restSeconds" to restSeconds,
        "prepareSeconds" to prepareSeconds,
        "roundWarningSeconds" to roundWarningSeconds,
        "periodicAlertSeconds" to periodicAlertSeconds,
        "restWarningEnabled" to restWarningEnabled,
    )

    private fun DocumentSnapshot.toWorkout(): Workout? {
        val workoutId = id.toIntOrNull() ?: return null
        fun seconds(field: String, range: LongRange, default: Int = 0): Int =
            getLong(field)?.coerceIn(range)?.toInt() ?: default

        return Workout(
            id = workoutId,
            name = getString("name") ?: return null,
            category = getString("category") ?: return null,
            rounds = seconds("rounds", 1L..99L, 4),
            workSeconds = seconds("workSeconds", 1L..3600L, 180),
            restSeconds = seconds("restSeconds", 0L..3600L),
            prepareSeconds = seconds("prepareSeconds", 0L..300L),
            roundWarningSeconds = seconds("roundWarningSeconds", 0L..3600L),
            periodicAlertSeconds = seconds("periodicAlertSeconds", 0L..3600L),
            restWarningEnabled = getBoolean("restWarningEnabled") ?: false,
        )
    }
}

