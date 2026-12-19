package com.example.timerboxing

import com.example.timerboxing.data.repository.WorkoutRepositoryImpl
import com.example.timerboxing.domain.model.Workout
import com.example.timerboxing.domain.model.WorkoutSound
import com.example.timerboxing.domain.repository.WorkoutRepository
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.presentation.workoutdetail.WorkoutDetailViewModel
import com.example.timerboxing.presentation.workoutdetail.WorkoutPhase
import com.example.timerboxing.presentation.workoutdetail.platform.WorkoutLifecycleObserver
import com.example.timerboxing.presentation.workoutlist.WorkoutListViewModel
import com.example.timerboxing.presentation.workoutlist.WorkoutSortOrder
import com.example.timerboxing.presentation.workoutsettings.WorkoutSetting
import com.example.timerboxing.presentation.workoutsettings.WorkoutSettingsViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val workout = Workout(1, "Boxing", "Boxing", 2, 3, 2)

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun cleanup() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun <Model : ViewModel> retain(model: Model): Model {
        store.put(model.javaClass.name, model)
        return model
    }

    private fun repository(save: (Workout) -> Unit = {}): WorkoutRepository =
        WorkoutRepositoryImpl({ listOf(workout, workout.copy(id = 2, name = "Amateur")) }, save, 500L, dispatcher)

    private fun detail(repository: WorkoutRepository = repository()) =
        retain(WorkoutDetailViewModel(testStrings, repository, SavedStateHandle(mapOf("workoutId" to 1))) {
            dispatcher.scheduler.currentTime
        })

    @Test
    fun createWorkoutPersistsDefaultsAndIgnoresRepeatedSubmit() = runTest(dispatcher) {
        val saved = mutableListOf<Workout>()
        val repository = repository { saved.add(it) }
        val model = retain(WorkoutListViewModel(testStrings, repository))
        advanceUntilIdle()
        model.onSearchChange("missing")
        model.onOpenCreate()
        model.onNewWorkoutNameChange("  My workout  ")
        model.onCreateWorkout()
        model.onCreateWorkout()
        assertTrue(model.uiState.value.isCreating)
        advanceUntilIdle()
        val created = saved.single()
        assertEquals("My workout", created.name)
        assertEquals(4, created.rounds)
        assertEquals(180, created.workSeconds)
        assertEquals(60, created.restSeconds)
        assertEquals(900, created.totalSeconds)
        assertEquals(3, repository.workouts.value.size)
        assertFalse(model.uiState.value.isCreateDialogOpen)
        assertFalse(model.uiState.value.isCreating)
        assertTrue((model.uiState.value.content as UiState.Success<Workout>).items.contains(created))
    }

    @Test
    fun createWorkoutRejectsBlankNameAndRetainsDraftAfterSaveFailure() = runTest(dispatcher) {
        val model = retain(WorkoutListViewModel(testStrings, repository { error("Save failed") }))
        advanceUntilIdle()
        model.onOpenCreate()
        model.onNewWorkoutNameChange("  ")
        model.onCreateWorkout()
        assertFalse(model.uiState.value.isCreating)
        assertEquals("Enter a workout name.", model.uiState.value.createError)
        model.onNewWorkoutNameChange("My workout")
        model.onCreateWorkout()
        advanceUntilIdle()
        assertTrue(model.uiState.value.isCreateDialogOpen)
        assertFalse(model.uiState.value.isCreating)
        assertEquals("My workout", model.uiState.value.newWorkoutName)
        assertTrue(model.uiState.value.createError != null)
    }

    @Test
    fun timeSortUsesTotalDurationAndDefaultRestoresOriginalOrder() = runTest(dispatcher) {
        val longWorkout = workout.copy(id = 1, name = "Long Boxing", prepareSeconds = 20)
        val shortWorkout = workout.copy(id = 2, name = "Short Boxing", rounds = 1)
        val mediumWorkout = workout.copy(id = 3, name = "Medium Boxing", restSeconds = 10)
        val originalOrder = listOf(longWorkout, shortWorkout, mediumWorkout)
        val repository = WorkoutRepositoryImpl({ originalOrder }, {}, 0L, dispatcher)
        val model = retain(WorkoutListViewModel(testStrings, repository))
        advanceUntilIdle()

        model.onSortChange(WorkoutSortOrder.TIME)
        assertEquals(listOf(shortWorkout, mediumWorkout, longWorkout),
            (model.uiState.value.content as UiState.Success<Workout>).items)
        model.onSearchChange("short")
        assertEquals(UiState.Success(listOf(shortWorkout)), model.uiState.value.content)
        model.onSearchChange("")
        repository.save(shortWorkout.copy(prepareSeconds = 100))
        advanceUntilIdle()
        assertEquals(listOf(3, 1, 2),
            (model.uiState.value.content as UiState.Success<Workout>).items.map { it.id })

        model.onSortChange(WorkoutSortOrder.DEFAULT)
        assertEquals(listOf(1, 2, 3),
            (model.uiState.value.content as UiState.Success<Workout>).items.map { it.id })
    }

    @Test
    fun searchAndSortSurviveErrorAndRetry() = runTest(dispatcher) {
        val model = retain(WorkoutListViewModel(testStrings, repository()))
        assertEquals(UiState.Loading, model.uiState.value.content)
        runCurrent()
        assertEquals(UiState.Loading, model.uiState.value.content)
        advanceUntilIdle()
        model.onSortChange(WorkoutSortOrder.NAME)
        assertEquals(listOf("Amateur", "Boxing"), (model.uiState.value.content as UiState.Success<Workout>).items.map { it.name })
        model.onSearchChange("box")
        assertEquals(UiState.Success(listOf(workout)), model.uiState.value.content)
        model.onSimulateError()
        advanceUntilIdle()
        assertTrue(model.uiState.value.content is UiState.Error)
        model.onSearchChange("boxing")
        assertTrue(model.uiState.value.content is UiState.Error)
        model.onSearchChange("box")
        model.onRetry()
        runCurrent()
        assertEquals(UiState.Loading, model.uiState.value.content)
        advanceUntilIdle()
        assertTrue(model.uiState.value.content is UiState.Success)
        assertEquals("box", model.uiState.value.searchQuery)
        assertEquals(WorkoutSortOrder.NAME, model.uiState.value.sortOrder)
        assertEquals(UiState.Success(listOf(workout)), model.uiState.value.content)
        model.onSearchChange("missing")
        assertEquals(UiState.Success(emptyList<Workout>()), model.uiState.value.content)
    }

    @Test
    fun draftDoesNotPersistUntilSaveAndUpdatesExistingDetailOnce() = runTest(dispatcher) {
        var persisted: Workout? = null
        var saves = 0
        val repository = repository { persisted = it; saves++ }
        val list = retain(WorkoutListViewModel(testStrings, repository))
        val detail = detail(repository)
        val settings = retain(WorkoutSettingsViewModel(testStrings, repository, SavedStateHandle(mapOf("workoutId" to 1))))
        advanceUntilIdle()
        settings.onFieldChange(WorkoutSetting.ROUNDS, "5")
        assertNull(persisted)
        assertEquals(2, detail.uiState.value.workout?.rounds)
        settings.onSave()
        settings.onSave()
        assertTrue(settings.uiState.value.isSaving)
        advanceUntilIdle()
        assertEquals(1, saves)
        assertEquals(5, persisted?.rounds)
        assertEquals(5, (list.uiState.value.content as UiState.Success<Workout>).items.first().rounds)
        assertEquals(5, detail.uiState.value.workout?.rounds)
        assertSame(detail, store.get(WorkoutDetailViewModel::class.java.name))
        assertTrue(settings.consumeSavedEvent(1))
        assertFalse(settings.consumeSavedEvent(1))
    }

    @Test
    fun settingsRejectInvalidDraftAndKeepItAfterSaveFailure() = runTest(dispatcher) {
        var saves = 0
        val model = retain(WorkoutSettingsViewModel(testStrings, repository { saves++; error("Storage unavailable") },
            SavedStateHandle(mapOf("workoutId" to 1))))
        advanceUntilIdle()
        model.onFieldChange(WorkoutSetting.WARNING, "00:04")
        assertTrue(model.uiState.value.validationErrors.containsKey(WorkoutSetting.WARNING))
        model.onSave()
        advanceUntilIdle()
        assertEquals(0, saves)
        model.onFieldChange(WorkoutSetting.WORK, "00:05")
        assertTrue(model.uiState.value.validationErrors.isEmpty())
        model.onSave()
        advanceUntilIdle()
        assertEquals("Storage unavailable", model.uiState.value.error)
        assertFalse(model.uiState.value.isSaving)
        assertFalse(model.consumeSavedEvent(1))
        assertEquals("00:05", model.uiState.value.draft?.fields?.first { it.setting == WorkoutSetting.WORK }?.value)
    }

    @Test
    fun runningAndResumedSessionKeepSnapshotUntilReset() = runTest(dispatcher) {
        val repository = repository()
        val model = detail(repository)
        val settings = retain(WorkoutSettingsViewModel(testStrings, repository, SavedStateHandle(mapOf("workoutId" to 1))))
        advanceUntilIdle()
        model.onStart()
        advanceTimeBy(1000.milliseconds)
        settings.onFieldChange(WorkoutSetting.WORK, "00:10")
        settings.onSave()
        advanceTimeBy(500.milliseconds)
        runCurrent()
        assertEquals(10, repository.workouts.value.first().workSeconds)
        assertEquals(3, model.uiState.value.workout?.workSeconds)
        advanceTimeBy(1500.milliseconds)
        runCurrent()
        assertEquals(WorkoutPhase.REST, model.uiState.value.phase)
        model.onPause()
        model.onStart()
        advanceTimeBy(2000.milliseconds)
        runCurrent()
        assertEquals(WorkoutPhase.WORK, model.uiState.value.phase)
        assertEquals(2, model.uiState.value.currentRound)
        assertEquals(3, model.uiState.value.remainingSeconds)
        model.onStop()
        assertEquals(WorkoutPhase.READY, model.uiState.value.phase)
        assertEquals(10, model.uiState.value.remainingSeconds)
        model.onStart()
        assertEquals(10, model.uiState.value.workout?.workSeconds)
        model.onPause()
    }

    @Test
    fun returnFromSettingsKeepsPausedSnapshotAndNextSessionUsesLatest() = runTest(dispatcher) {
        val repository = repository()
        val model = detail(repository)
        advanceUntilIdle()
        model.onStart()
        advanceTimeBy(1250.milliseconds)
        model.onPause()
        repository.save(workout.copy(workSeconds = 10))
        runCurrent()
        assertEquals(3, model.uiState.value.workout?.workSeconds)
        assertEquals(2, model.uiState.value.remainingSeconds)
        assertFalse(model.uiState.value.isRunning)
        model.onStart()
        advanceTimeBy(6850.milliseconds)
        runCurrent()
        assertEquals(WorkoutPhase.FINISHED, model.uiState.value.phase)
        model.onStart()
        assertEquals(10, model.uiState.value.remainingSeconds)
        assertEquals(10, model.uiState.value.workout?.workSeconds)
        model.onPause()
    }

    @Test
    fun nextFromRunningOrPausedStartsEachPhaseAndSignalsOnce() = runTest(dispatcher) {
        for (pauseBeforeSkip in listOf(false, true)) {
            val model = detail()
            advanceUntilIdle()
            val sounds = mutableListOf<WorkoutSound>()
            val subscription = backgroundScope.launch {
                model.signals.collect { event ->
                    if (event != null && model.consumeSignal(event)) sounds.addAll(event.sounds)
                }
            }
            runCurrent()
            model.onStart()
            runCurrent()
            advanceTimeBy(1200.milliseconds)
            if (pauseBeforeSkip) model.onPause()
            model.onNext()
            runCurrent()
            assertEquals(WorkoutPhase.REST, model.uiState.value.phase)
            assertEquals(2, model.uiState.value.remainingSeconds)
            assertTrue(model.uiState.value.isRunning)
            advanceTimeBy(1000.milliseconds)
            runCurrent()
            assertEquals(1, model.uiState.value.remainingSeconds)

            if (pauseBeforeSkip) model.onPause()
            model.onNext()
            runCurrent()
            assertEquals(WorkoutPhase.WORK, model.uiState.value.phase)
            assertEquals(2, model.uiState.value.currentRound)
            assertEquals(3, model.uiState.value.remainingSeconds)
            assertTrue(model.uiState.value.isRunning)

            if (pauseBeforeSkip) model.onPause()
            model.onNext()
            runCurrent()
            assertEquals(WorkoutPhase.FINISHED, model.uiState.value.phase)
            assertFalse(model.uiState.value.isRunning)
            model.onNext()
            runCurrent()
            assertEquals(List(4) { WorkoutSound.BELL }, sounds)
            subscription.cancel()
        }
    }

    @Test
    fun nextSkipsPreparationAndZeroRestWithBell() = runTest(dispatcher) {
        val prepared = workout.copy(prepareSeconds = 5, restSeconds = 0)
        val repository = WorkoutRepositoryImpl({ listOf(prepared) }, {}, 0L, dispatcher)
        val model = detail(repository)
        advanceUntilIdle()
        assertEquals(WorkoutPhase.READY, model.uiState.value.phase)
        assertEquals(prepared.workSeconds, model.uiState.value.remainingSeconds)
        assertFalse(model.uiState.value.hasActiveSession)
        model.onStart()
        assertEquals(WorkoutPhase.PREPARATION, model.uiState.value.phase)
        assertEquals(prepared.prepareSeconds, model.uiState.value.remainingSeconds)
        assertTrue(model.signals.replayCache.none { it != null })
        model.onPause()
        assertTrue(model.uiState.value.hasActiveSession)
        model.onNext()
        assertEquals(WorkoutPhase.WORK, model.uiState.value.phase)
        assertEquals(1, model.uiState.value.currentRound)
        assertEquals(listOf(WorkoutSound.BELL), model.signals.replayCache.last()?.sounds)
        assertTrue(model.uiState.value.isRunning)
        model.onNext()
        assertEquals(WorkoutPhase.WORK, model.uiState.value.phase)
        assertEquals(2, model.uiState.value.currentRound)
        assertEquals(listOf(WorkoutSound.BELL), model.signals.replayCache.last()?.sounds)
        model.onStop()
        assertEquals(prepared.workSeconds, model.uiState.value.remainingSeconds)
        assertFalse(model.uiState.value.hasActiveSession)
    }

    @Test
    fun automaticTransitionsRingTheBell() = runTest(dispatcher) {
        val model = detail()
        advanceUntilIdle()
        val sounds = mutableListOf<WorkoutSound>()
        backgroundScope.launch {
            model.signals.collect { event ->
                if (event != null && model.consumeSignal(event)) sounds.addAll(event.sounds)
            }
        }
        runCurrent()
        model.onStart()
        advanceTimeBy(8000.milliseconds)
        runCurrent()
        assertEquals(List(4) { WorkoutSound.BELL }, sounds)
        assertEquals(WorkoutPhase.FINISHED, model.uiState.value.phase)
    }

    @Test
    fun timerPausesSkipsResumesFinishesAndRestarts() = runTest(dispatcher) {
        val model = detail()
        advanceUntilIdle()
        model.onStart()
        advanceTimeBy(1250.milliseconds)
        model.onPause()
        val paused = model.uiState.value
        advanceTimeBy(10000.milliseconds)
        assertEquals(paused, model.uiState.value)
        model.onNext()
        assertEquals(WorkoutPhase.REST, model.uiState.value.phase)
        assertEquals(2, model.uiState.value.remainingSeconds)
        assertTrue(model.uiState.value.isRunning)
        advanceTimeBy(5000.milliseconds)
        runCurrent()
        assertEquals(WorkoutPhase.FINISHED, model.uiState.value.phase)
        assertFalse(model.uiState.value.isRunning)
        model.onStart()
        assertEquals(3, model.uiState.value.remainingSeconds)
        assertTrue(model.uiState.value.isRunning)
        model.onStop()
        assertEquals(WorkoutPhase.READY, model.uiState.value.phase)
    }

    @Test
    fun configurationStopAndReattachmentKeepOneTickerAndBackgroundPauses() = runTest(dispatcher) {
        val model = detail()
        advanceUntilIdle()
        var changingConfigurations = true
        val observer = WorkoutLifecycleObserver({ changingConfigurations }, model::onPause)
        val owner = object : LifecycleOwner {
            override val lifecycle: Lifecycle
                get() = error("Lifecycle is not accessed by the observer")
        }
        var signalCount = 0
        var subscription = backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        model.onStart()
        runCurrent()
        advanceTimeBy(1000.milliseconds)
        observer.onStateChanged(owner, Lifecycle.Event.ON_STOP)
        subscription.cancel()
        runCurrent()
        assertTrue(model.uiState.value.isRunning)
        advanceTimeBy(500.milliseconds)
        subscription = backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        model.onStart()
        advanceTimeBy(1500.milliseconds)
        runCurrent()
        assertEquals(WorkoutPhase.REST, model.uiState.value.phase)
        assertEquals(2, signalCount)
        changingConfigurations = false
        observer.onStateChanged(owner, Lifecycle.Event.ON_STOP)
        val paused = model.uiState.value
        assertFalse(paused.isRunning)
        advanceTimeBy(10000.milliseconds)
        observer.onStateChanged(owner, Lifecycle.Event.ON_START)
        observer.onStateChanged(owner, Lifecycle.Event.ON_RESUME)
        assertEquals(paused, model.uiState.value)
        subscription.cancel()
    }

    @Test
    fun absentSubscriberReceivesFreshSignalOnceAndReconnectDoesNotReplayIt() = runTest(dispatcher) {
        val model = detail()
        advanceUntilIdle()
        model.onStart()
        advanceTimeBy(200.milliseconds)
        var signalCount = 0
        var subscription = backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        assertEquals(1, signalCount)
        subscription.cancel()
        runCurrent()
        advanceTimeBy(3000.milliseconds)
        runCurrent()
        subscription = backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        assertEquals(2, signalCount)
        subscription.cancel()
        runCurrent()
        backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        assertEquals(2, signalCount)
        model.onPause()
    }

    @Test
    fun staleAndBackgroundSignalsAreNotPlayed() = runTest(dispatcher) {
        val model = detail()
        advanceUntilIdle()
        model.onStart()
        advanceTimeBy(1600.milliseconds)
        var signalCount = 0
        val subscription = backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        assertEquals(0, signalCount)
        subscription.cancel()
        runCurrent()
        advanceTimeBy(1500.milliseconds)
        runCurrent()
        model.onPause()
        backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        assertEquals(0, signalCount)
        model.onStart()
        runCurrent()
        assertEquals(0, signalCount)
        model.onPause()
    }

    @Test
    fun delayedTickDoesNotPlayOldBoundarySound() = runTest(dispatcher) {
        var now = 0L
        val model = retain(WorkoutDetailViewModel(testStrings, repository(), SavedStateHandle(mapOf("workoutId" to 1))) { now })
        advanceUntilIdle()
        model.onStart()
        runCurrent()
        now = 20000L
        advanceTimeBy(100.milliseconds)
        runCurrent()
        var signalCount = 0
        backgroundScope.launch {
            model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
        }
        runCurrent()
        assertEquals(WorkoutPhase.FINISHED, model.uiState.value.phase)
        assertEquals(0, signalCount)
    }

    @Test
    fun signalCanOnlyBeConsumedOnceEvenWithTwoCollectors() = runTest(dispatcher) {
        val model = detail()
        advanceUntilIdle()
        var signalCount = 0
        repeat(2) {
            backgroundScope.launch {
                model.signals.collect { if (it != null && model.consumeSignal(it)) signalCount++ }
            }
        }
        runCurrent()
        model.onStart()
        runCurrent()
        assertEquals(1, signalCount)
        advanceTimeBy(3000.milliseconds)
        runCurrent()
        assertEquals(2, signalCount)
        model.onPause()
    }

    @Test
    fun retryDoesNotResetActiveSession() = runTest(dispatcher) {
        val model = detail()
        advanceUntilIdle()
        model.onStart()
        advanceTimeBy(1000.milliseconds)
        model.onRetry()
        advanceTimeBy(500.milliseconds)
        runCurrent()
        assertEquals(2, model.uiState.value.remainingSeconds)
        assertTrue(model.uiState.value.isRunning)
        assertFalse(model.uiState.value.isLoading)
        model.onPause()
    }

    @Test
    fun observesOnlySelectedWorkoutChanges() = runTest(dispatcher) {
        val repository = repository()
        val observed = mutableListOf<Workout?>()
        backgroundScope.launch { repository.observeWorkout(1).collect { observed.add(it) } }
        runCurrent()
        repository.getItems()
        runCurrent()
        repository.save(workout.copy(id = 2, name = "Changed other workout"))
        runCurrent()
        assertEquals(listOf(null, workout), observed)
        repository.save(workout.copy(workSeconds = 10))
        runCurrent()
        assertEquals(10, observed.last()?.workSeconds)
    }

    @Test
    fun missingWorkoutCannotStartTimer() = runTest(dispatcher) {
        val model = retain(WorkoutDetailViewModel(testStrings, repository(), SavedStateHandle(mapOf("workoutId" to 99))))
        advanceUntilIdle()
        assertFalse(model.uiState.value.isLoading)
        assertNull(model.uiState.value.workout)
        model.onStart()
        assertFalse(model.uiState.value.isRunning)
    }

    @Test
    fun detailLoadFailureCanBeRetried() = runTest(dispatcher) {
        var fail = true
        val repository = WorkoutRepositoryImpl(
            { if (fail) error("Loading failed") else listOf(workout) }, {}, 500L, dispatcher
        )
        val model = detail(repository)
        advanceUntilIdle()
        assertEquals("Loading failed", model.uiState.value.error)
        model.onStart()
        assertFalse(model.uiState.value.isRunning)
        fail = false
        model.onRetry()
        advanceUntilIdle()
        assertNull(model.uiState.value.error)
        assertEquals(workout, model.uiState.value.workout)
    }
}
