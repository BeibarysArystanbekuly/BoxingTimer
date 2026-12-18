TimerBoxing

The app always uses the dark theme, regardless of the device appearance setting.

Use the purple **+** button above the Workouts navigation bar to create a named
workout. New workouts start with four 3-minute rounds, 1-minute rests between
rounds, and no preparation time (15 minutes total). Custom workouts and their
settings are saved locally and remain available after restarting the app.

## Firebase setup

### Exercise library

Browse > Exercises uses wger's `exerciseinfo/` endpoint for English exercise names,
instructions, muscle and equipment names, demonstration images, and technique notes.
Tap a card to open its guide; Back returns to the list. Entries without an English
name are omitted. Images and notes depend on contributor coverage, with explicit
empty and image-error states. Source and license links appear in each guide.
The exercise catalog does not supply workout-specific sets, reps, duration, or rest;
the guide explains that these must come from the user's workout plan.

### Profile editing

The Profile tab shows the photo, display name, and email, with settings and sign-out
below. The pencil-labeled **Edit profile** button opens a separate page for changing
the name, photo, email, and password. Back returns to the refreshed profile overview.
Names are saved to Firebase Authentication.
Photos are resized to at most 512 pixels and saved as JPEG in app-private,
backup-excluded device storage, separately for each account. They survive app
restarts and signing out, but do not sync to other devices and are removed when
the app is uninstalled or its data is cleared. No gallery permission, Firebase
Storage bucket, or billing upgrade is required for photos.
Email/password changes reauthenticate with the current password;
email changes only take effect after opening the verification link sent to the
new address. Passwords are kept only in the open dialog, never saved in navigation
state or written to Firestore. Returning to Profile refreshes the account.

Required console setup (not performed by building the app):

1. Enable Authentication > Sign-in method > Email/Password if not already enabled.
2. Review Authentication > Templates for verification emails. Firebase's default
   hosted email handler is sufficient; no custom deep link is required.

Live checks: save a name and photo, restart the app, and confirm both persist.
Sign in to another account and confirm the first account's photo is not shown.
Try a wrong current password and confirm updates fail. Change email,
open the link in the new mailbox, and sign in with the new address. Change the
password and confirm the old password no longer works. Automated tests do not
verify email delivery or the live Firebase project. No billing settings or
cloud resources were changed for device-only photos.

The app includes Authentication, Firestore, Cloud Messaging, Analytics, and
coroutines Play services support for `Task.await()`. The Google Services plugin
is applied, and `app/google-services.json` matches `com.example.timerboxing`.
Dependencies follow the [Firebase Android setup guide](https://firebase.google.com/docs/android/setup).

Complete or verify these steps in the Firebase Console for the configured project:

1. Enable Google Analytics under Project settings > Integrations.
2. Enable Authentication > Sign-in method > Email/Password.
3. Create a Firestore database in production mode, choosing a location near your
   users. Publish the per-user notes rules from `firestore.rules` in the Rules tab.
4. Sync Gradle and run the app on a device with Google Play services. Check
   Analytics for incoming events; reporting is not immediate.

Local timer presets are not uploaded to Firestore. Notes and push token storage
are described below. Console settings and Analytics event delivery must be
verified against the live Firebase project.

## SIS7 step 4: Firestore notes and live list

The Workout notes entry was removed from the workouts screen; the notes implementation
and existing stored notes remain. The following describes the earlier notes workflow.
Add a training
note, mark it done with the checkbox, or delete it. Notes are stored separately
for each account at `users/{uid}/notes/{documentId}`; timer presets remain local.
`NoteDto` holds the document ID and server-created timestamp. The repository
observes snapshots ordered by `createdAt` descending and awaits each write.
The domain `Note` stays independent of Firebase. The ViewModel uses `map`,
`catch`, and `stateIn` to expose Loading, Success, and Error, with Retry for
listener errors and a separate error for failed writes that preserves the draft.
The listener switches with authentication and stops when the screen is no longer
collected (after a five-second grace period).

Before the live check, create the default Firestore database and publish
`firestore.rules` in Firebase Console. These rules restrict notes to their owner;
the file is not deployed by building the app. If the project already has other
rules, merge this notes match into them instead of replacing unrelated rules.

1. Sign in, open Workout notes, and add a note.
2. In Firestore Console, inspect `users/{uid}/notes`: the document should contain
   `title`, `done`, and a server `createdAt` timestamp.
3. Edit `title` or `done` in the console while the screen stays open. The app
   should update without navigation or refresh. Test the checkbox and Delete too.
4. Sign out and use a second account; its notes should be separate.

Console-created notes must include `createdAt` as a timestamp to appear in the
ordered query. Cached notes can remain visible offline, and writes may stay
pending until reconnection. The saving indicator waits for server acknowledgement.
`NotesViewModelTest` checks live emissions, retry, draft preservation, duplicate
write prevention, and done/delete actions using a fake repository. The live
console/device check still needs to be performed; unit tests do not verify it.

Verification on 1 December 2026: `:app:assembleDebug`, all 51 tests through
`:app:testDebugUnitTest` (including three notes tests), and `:app:lintDebug` passed.

## SIS7 step 5: Security rules

`firestore.rules` now matches the assignment: authenticated users can read and
write only their own `users/{userId}` document and its nested documents, including
notes. Other users and signed-out requests are denied; paths outside `users`
remain denied. `firebase.json` points the CLI at this rules file.

On 1 December 2026, Codex deployed these rules to `timer-boxing` using
`firebase deploy --only firestore:rules --project timer-boxing --non-interactive`.
Firebase enabled the previously disabled Firestore API and created the default
database during deployment. The published rules were read back and matched the
local file. No Gradle changes were required.

Firebase's Rules test API passed all 12 simulations: get, create, update, and
delete at `users/sis7-owner/notes/x`, each tested as the owner (allowed), a
different UID (denied), and signed out (denied). These were simulated requests;
no note documents or authentication accounts were created by the tests.
The tests used the [Rules test API](https://firebase.google.com/docs/reference/rules/rest/v1/projects/test),
not clicks in the Console Rules Playground.

To reproduce the assignment's check in the Rules Playground, open Firestore >
Rules in the `timer-boxing` Firebase Console, choose **get**, and use location
`users/sis7-owner/notes/x`. With Authentication enabled and UID `sis7-owner`,
Run should allow the read. Change only the UID to `sis7-other`: Run should deny
it. Turn Authentication off and run again: access should also be denied.

## SIS7 step 6: Push notifications (FCM)

`notifications/PushService.kt` handles refreshed FCM tokens and foreground
messages, using the notification payload's title/body or the corresponding data
fields. It is registered as a non-exported `MESSAGING_EVENT` service. A shared
`training_updates` channel and monochrome icon are configured for both the app's
notification helper and FCM's background notification display. Tapping a
notification opens the app.

`BoxingApplication` starts an authentication listener that fetches the FCM token
with `await()` after sign-in, sign-up, or session restoration and merges
`fcmToken` into `users/{uid}`. `onNewToken` saves refreshed tokens too. Signed-out
users are skipped, and a user change during token retrieval prevents writing
to the previous account. Token failures are logged without blocking login;
signing in again or using the notification action retries synchronization.

On the workout list, choose **Enable notifications** to request permission on
Android 13+. The app does not show a permission prompt at launch or when starting
a timer. After permission is granted or repeatedly denied, **Notification
settings** opens system settings. Creating the channel at launch does not request
the Android 13+ permission. Denial is respected by the notification helper.

### Live delivery check

1. Run the debug app on a connected device or an emulator with Google Play
   services, sign in, and allow notifications using **Enable notifications**.
2. Filter Logcat by `PushTokens`. Copy the `FCM token:` value and check for
   `FCM token saved`. The token is logged only in debug builds. Verify that
   Firestore's `users/{uid}` document has `fcmToken` without losing other fields.
3. In Firebase Console for `timer-boxing`, open Messaging > New campaign >
   Notifications, enter a title/body, and choose **Send test message** with that
   token. Press Home first and verify a notification appears in the background.
4. Bring the app to the foreground and send another test. Verify the app's
   notification appears, then tap it to reopen Timer Boxing.
5. Deny notifications in system settings and repeat: no notification should be
   displayed. Re-enable permission to resume delivery display.

This follows the assignment's single `fcmToken` field: the last device registered
for an account replaces its previous token. Sign-out does not revoke an already
issued device token or remove it from the former user's document. Multi-device
token storage and sign-out token cleanup are not implemented here.

Verification on 1 December 2026: debug APK build, all 54 JVM tests (including
three token-sync tests), and Android lint passed. No ADB device was connected,
so foreground/background FCM delivery and the permission dialog remain untested
on a device. Unit tests cover signed-out behavior, token refresh, and an account
change while token retrieval is pending.

## SIS7 step 7: Analytics

`FirebaseAppAnalytics` implements the injected `AppAnalytics` interface using the
existing Firebase Analytics SDK. No new Gradle dependency is needed.

- After a note is successfully saved, `NotesViewModel` logs `note_created` with
  `length = "long"` for trimmed titles longer than 50 characters, otherwise
  `length = "short"`. It does not send the title, note ID, or account details.
- Failed writes, empty titles, repeated taps while saving, checkbox changes, and
  deletes do not emit a creation event.
- `TrackScreenView` uses `LaunchedEffect(Unit)` at the route boundary to log
  `screen_view` with `screen_name`: `auth`, `workouts`, `notes`, `workout_detail`,
  `workout_settings`, `exercises`, or `nearby_gyms`. Ordinary recomposition does
  not repeat it; a screen entering composition again logs a new view.
- Automatic Activity screen reporting is disabled in the manifest so these
  manually named Compose screens are not mixed with automatic Activity views.

### DebugView verification

Connect a device or start a Google Play emulator, install the debug build, then
run `adb shell setprop debug.firebase.analytics.app com.example.timerboxing`.
Open the app and Firebase Console > Analytics > DebugView for `timer-boxing`.
Check screen views while navigating, then add a short note and one longer than
50 characters and inspect the `length` parameter of each `note_created` event.
Ensure Google Analytics is enabled for the Firebase project. Normal reporting
is delayed; use DebugView for this check.

Disable debug mode afterward with
`adb shell setprop debug.firebase.analytics.app .none.`.
See Firebase's [screen-view documentation](https://firebase.google.com/docs/analytics/screenviews)
and [DebugView instructions](https://firebase.google.com/docs/analytics/debugview).

No ADB device was connected during implementation, so events have not yet been
observed in DebugView. JVM tests check creation-event timing, the 50-character
boundary, failed writes, and duplicate taps; they do not verify server delivery.
The debug APK build, all 55 JVM tests, and Android lint passed on 1 December 2026.

## Sign-up and login

In Firebase Console, open Authentication, select Sign-in method, enable the
Email/Password provider, and save. The Android configuration is in
`app/google-services.json`. No Firestore database is needed for authentication.
Firebase BoM 34.7.0 is used with this project's Kotlin 2.2 toolchain; the Auth
SDK in BoM 35.2.0 requires newer Kotlin metadata support.

Signed-out users see the login form and can switch to sign-up. Successful
authentication opens the workouts screen. Firebase persists the session across
app restarts; **Sign out** on the workout list returns to login and removes the
authenticated navigation stack. Passwords are masked and are not saved in UI
saved state. Workout data remains local to the device, not scoped to accounts.

Run `gradlew.bat :app:assembleDebug :app:testDebugUnitTest` for build and unit checks.
For a live check, create an account, sign out, log in again, and restart the app
to verify session restoration. Firebase Console's Authentication Users tab should
show the account. `AuthViewModelTest` uses a fake repository; it does not create
real Firebase accounts.

## Nearby boxing gyms

Choose **Find nearby boxing gyms** on the workout list, then **Allow location and search**.
The feature requests approximate foreground location only and sends that location to
the public Private.coffee Overpass API, with VK Maps Overpass as an independent
fallback, to find places tagged `sport=boxing` within 10 km. The old Kumi URL is
the same provider as Private.coffee, so it is not used as a separate backup.
Responses must be JSON and contain a complete result; HTML error pages, malformed
JSON, HTTP failures, and Overpass runtime errors trigger the fallback. If both
providers fail transiently (network errors, HTTP 408/5xx, or invalid/incomplete
service responses), each affected provider gets one automatic retry after a
1.5-second delay while the loading indicator remains visible. HTTP 4xx errors
other than 408 are not retried automatically. Malformed JSON falls back to the
other provider without retrying that response. If recovery fails, the app shows
a readable temporary-service error. Queries request
node coordinates and way/relation centers so gyms are not silently omitted.
No API key is required. Public-service availability and local map coverage vary;
an empty result is a successful search, not a network error. Results link to Maps,
and the screen includes OpenStreetMap attribution.

Permission denial has its own allow/settings flow. Once permission is granted,
searches use `Loading`, `Error` with **Retry**, or `Success`. Retry gets location again
and repeats the request. Enable device Location and an internet connection first.

`NearbyGymsViewModelTest` checks failure/retry recovery, cancellation on permission
loss.
`NearbyGymsRepositoryTest` checks HTTP and invalid-response fallback, incomplete
results, empty results, coordinates, safe errors, and cancellation using simulated
HTTP responses through Retrofit.

## MVVM architecture

[design/architecture.mmd](design/architecture.mmd) is the editable Mermaid diagram.
Routes connect Screens to ViewModels, which depend on domain repository interfaces.
Data implementations use either the local workout Store or the wger exercise API.
The original Timer / Profiles / Settings names correspond to WorkoutDetail /
WorkoutList / WorkoutSettings in this project.

Screens receive only immutable state and callbacks. Each feature's `*Route.kt`
creates navigation-entry ViewModels and collects their public `StateFlow` using `collectAsStateWithLifecycle()`.
Every ViewModel keeps its `MutableStateFlow` private and exposes read-only state.
All UiState properties use `val`; Android effects and navigation stay outside Screens.

| UiState | Fields |
| --- | --- |
| WorkoutListUiState | content: UiState<Workout>, searchQuery, sortOrder |
| UiState<Exercise> | Loading, Success(items), Error(message) |
| WorkoutDetailUiState | workout, phase, currentRound, remainingSeconds, isRunning, isLoading, error |
| WorkoutSettingsUiState | draft, isLoading, isSaving, validationErrors, error |

`WorkoutSortOrder` supports DEFAULT and NAME. `WorkoutPhase` distinguishes READY,
PREPARATION, WORK, REST, and FINISHED. Pausing retains the phase with `isRunning = false`.
Workout screens have loading/content/empty/error previews; absent workout IDs produce
an empty detail/settings screen, and an unmatched search produces an empty list.

### Project folders

Kotlin source root: `app/src/main/java/com/example/timerboxing/`.
The folder names match the Kotlin packages. This is one Android app module.

```text
com.example.timerboxing/
├── MainActivity.kt
├── BoxingApplication.kt
├── BoxingApp.kt
├── presentation/
│   ├── UiState.kt
│   ├── format/DurationFormatter.kt
│   ├── exerciselist/
│   │   ├── ExerciseListRoute.kt
│   │   ├── ExerciseListScreen.kt
│   │   └── ExerciseListViewModel.kt
│   ├── workoutlist/
│   │   ├── WorkoutListRoute.kt
│   │   ├── WorkoutListScreen.kt
│   │   ├── WorkoutListViewModel.kt
│   │   ├── WorkoutListUiState.kt
│   │   └── components/
│   │       └── WorkoutCard.kt
│   ├── workoutdetail/
│   │   ├── WorkoutDetailRoute.kt
│   │   ├── WorkoutDetailScreen.kt
│   │   ├── WorkoutDetailViewModel.kt
│   │   ├── WorkoutDetailUiState.kt
│   │   ├── components/
│   │   │   └── TimerControls.kt
│   │   └── platform/
│   │       ├── WorkoutSignal.kt
│   │       └── WorkoutLifecycleObserver.kt
│   └── workoutsettings/
│       ├── WorkoutSettingsRoute.kt
│       ├── WorkoutSettingsScreen.kt
│       ├── WorkoutSettingsViewModel.kt
│       ├── WorkoutSettingsUiState.kt
│       └── DurationInput.kt
├── domain/
│   ├── model/
│   │   ├── Workout.kt
│   │   ├── WorkoutTimer.kt
│   │   └── Exercise.kt
│   └── repository/
│       ├── WorkoutRepository.kt
│       └── ExerciseRepository.kt
├── data/
│   ├── remote/
│   │   ├── ExerciseApi.kt
│   │   ├── ExerciseApiClient.kt
│   │   ├── ExerciseDto.kt
│   │   ├── WorkoutPresets.kt
│   │   └── WorkoutStore.kt
│   └── repository/
│       ├── WorkoutRepositoryImpl.kt
│       └── ExerciseRepositoryImpl.kt
└── ui/
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        ├── Type.kt
        └── Spacing.kt
```

Each feature keeps its Screen, Route, ViewModel, and UiState together. The Screen
displays state and calls callbacks. The Route connects it to the ViewModel and
handles navigation and Android effects. The ViewModel owns state and actions.
UiState files hold the immutable display models, including list sorting, detail
phases, and the settings draft and field types.

The list card and timer buttons live in `components/`, with their own previews.
`domain/model/WorkoutTimer.kt` contains pure countdown calculations; detail's `platform/` contains
sound playback and the Activity lifecycle observer. Settings keeps duration input
parsing beside its ViewModel.

`domain/model/Workout.kt` defines the workout data shared by the workout features.
`data/` contains the repository that provides and updates that data and the
Store that persists it. They stay outside feature folders because List, Detail,
and Settings use the same workouts. `BoxingApplication` provides their shared
repository instances; `BoxingApp` connects the workout and exercise destinations.
`ui/theme/` supplies the shared appearance.

The former `WorkoutRoutes.kt` is split into the three feature Route files.
Tests remain under `app/src/test/java/com/example/timerboxing/` and import the
new packages. The existing ViewModel test spans multiple features.

### Repository, settings, and session parameters

`BoxingApplication.kt` owns a shared `WorkoutRepository`. The repository owns the
workout data, uses `WorkoutStore.kt` for SharedPreferences, simulates 500 ms request
latency. The list ViewModel can simulate a loading error. Retry performs a normal request.

### Exercise API

Choose **Browse exercises** from the workout list to load the wger exercise catalog.
Retrofit uses `https://wger.de/api/v2/` with Gson; `ExerciseRepositoryImpl` loads
pages and maps DTOs into domain `Exercise` models. These are separate from local
boxing workouts: the API does not supply timer rounds or durations. The current
screen displays exercise IDs and muscle/equipment counts, not exercise names.
`ExerciseListViewModel` exposes `UiState<Exercise>` with Loading, Success, and Error.
The screen displays a spinner, list, or error with Retry. Domain code has no
Android or Retrofit dependencies.

### API verification - 10 November 2026

The debug app was installed and tested on a Samsung SM-S936B. The exercise list
loaded online. With Wi-Fi disabled and mobile data already off, reopening the
screen and pressing Retry displayed a network error without crashing. Restoring
Wi-Fi and pressing Retry loaded the list again. Original network settings were
restored. App and test sources compile; the Gradle unit-test worker still fails
to launch with `GradleWorkerMain`, so the new repository tests have not executed.

`WorkoutSettingsViewModel.onFieldChange()` changes only its immutable
`WorkoutSettingsDraft`. Invalid and partial input remains in the draft and is
reported through `validationErrors`. `onSave()` validates again, creates a Workout,
and calls `WorkoutRepository.save()` only if valid. Duplicate saves are blocked.
A save failure keeps the draft and exposes an error; successful saving emits a
separate acknowledged `savedEvents` event for navigation.

`WorkoutRepository.observeWorkout(workoutId)` maps the repository StateFlow to the
selected workout and suppresses unchanged emissions. `WorkoutDetailViewModel`
observes it throughout its lifetime. `BoxingApp.kt` pops only the settings entry
after saving, retaining the existing detail ViewModel instead of recreating it.

Before a session starts, new parameters are displayed immediately. `onStart()`
captures an immutable `sessionWorkout` snapshot. The entire current session,
including paused/resumed rounds, uses this snapshot for durations, round counts,
and alerts. New repository values are kept as `latestWorkout` and apply after
`onStop()` resets the timer or after starting a new session from FINISHED.
Resume means continuing the current session, not applying new settings.
During a session, UiState.workout displays the snapshot so its totals match the clock.

### Lifecycle and one-shot sound events

The monotonic clock origin, elapsed milliseconds, snapshot, and single ticker Job
belong to `WorkoutDetailViewModel`. `onStart()` is idempotent while running.
Reconnecting a Route only collects existing state; it never starts a ticker.

`WorkoutDetailRoute` registers `WorkoutLifecycleObserver` on the host Activity.
ON_STOP pauses the timer unless `Activity.isChangingConfigurations` is true.
Removing the observer during Route disposal does not pause or restart the timer.
Back and Settings callbacks explicitly pause before navigation. Returning from the
background or settings stays paused until Resume. Activity recreation retains the
navigation entry's ViewModel; process-death restoration of a running session or
unsaved draft is not promised. Persisted workout settings survive process death.

Next is available while running or paused. It advances preparation to work, work
to rest, or rest to the next round, and immediately runs the new phase. With zero
rest it goes straight to the next round; skipping the final round finishes the
workout. Manual and automatic transitions share a single beep for round start and
a double beep for round end (including workout completion).

Sound is separate from UiState: `SharedFlow<WorkoutSoundEvent?>` retains at most
one pending command with an ID and monotonic timestamp. With no subscriber, the
latest command remains available for up to 1.5 seconds, allowing a short rotation
gap. A newer command supersedes an older one; missed boundaries are deliberately
coalesced into the latest beep rather than played as a burst. Boundary timestamps
reflect when they happened, so a delayed tick cannot make an old beep fresh.

The STARTED Route calls `consumeSignal(event)` and then `WorkoutSignal.play()`
synchronously on the main thread. Consumption clears the pending event before
playback, preventing replay after reconnection or duplicate handling by collectors.
Expired events are discarded. Pause, leaving the screen, and reset discard pending
sound, preventing delayed background beeps. This is one playback command per
accepted event, not a guarantee that muted or unavailable audio hardware plays it.
`WorkoutSignal.kt` owns ToneGenerator; the Route owns its lifecycle and keep-screen-on.

### Trace one click: search

1. The search field in `WorkoutListScreen.kt` invokes its `onSearchChange` callback.
2. `WorkoutListRoute` in `features/workoutlist/WorkoutListRoute.kt` wires that callback to
   `WorkoutListViewModel.onSearchChange()` in `WorkoutListViewModel.kt`.
3. `onSearchChange()` updates `searchQuery` through `copy()`, then
   `updateResults()` filters the repository list and applies `sortOrder`.
4. The ViewModel publishes the updated `WorkoutListUiState` through `uiState: StateFlow`.
5. `WorkoutListRoute` collects it with `collectAsStateWithLifecycle()` and supplies
   it to `WorkoutListScreen`.
6. The screen shows matching workout cards or "No workouts match your search."

### Verification

Run `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.
`WorkoutViewModelTest.kt` covers draft isolation, invalid saves, failure recovery,
updates to the existing detail ViewModel, active/paused session snapshots, reset
and next-session adoption, configuration-stop handling, background pause, subscriber
reconnection, signal expiry and duplicate consumption. JVM lifecycle tests simulate
callbacks; they are not device rotation or audible playback tests.

Codex ran the debug APK build, Android lint, and all 31 JVM tests successfully
(15 ViewModel/repository/lifecycle/event tests plus 16 existing tests).
The tests ran through JUnitCore with the freshly built Gradle runtime classpath
because the Gradle test worker had failed to launch on this computer.

### Folder refactor verification - 14 October 2026

After reorganizing the packages, Codex built the debug APK and ran Android lint
successfully. All 31 existing JVM tests passed through JUnitCore using the freshly
exported Gradle runtime classpath. The normal Gradle test task still failed to
launch its worker (`GradleWorkerMain`); it is not counted as a passing test run.
Phone interactions were not repeated for this folder refactor.

### My phone test - 13 October 2026

The emulator was stuck, so I connected my Samsung phone (SM-S936B).
Codex installed the latest debug build and checked that the app started.
I tested the app on my phone and confirmed these results in the chat:

- The timer keeps running when I rotate the phone.
- When I go Home and return, the timer is paused.
- Saving settings works. The paused session keeps its old settings, and the new
  settings apply after reset.
- The sound works without duplicate signals.

My replies were "yes" for rotation and background pause, then "yes it works" for
the settings/reset and sound checks. These are my manual test confirmations.
Codex did not independently observe those interactions or hear the sound.

### Why rotation keeps the timer

Android recreates the Activity when I rotate the phone.
The navigation entry keeps the same ViewModel, so the timer state stays there.
The new Route collects that state instead of starting another countdown.
The lifecycle observer skips the background pause when the Activity is changing
configuration.

Filter Logcat by `MainActivity`, `WorkoutDetailViewModel`, `WorkoutListViewModel`,
and `WorkoutSettingsVM`. These log lifecycle methods and instance identities.
Actual rotation Logcat output still needs to be added for SIS4. The phone test
confirms the visible behavior, but it does not replace logs showing the Activity
and ViewModel instance identities.

AI assistance is documented in [AI_USAGE.md](AI_USAGE.md).

TimerBoxing is a customizable boxing and interval training timer for Android. Users can create and save different training timers with their own round duration, rest duration, and number of rounds.

Functionality
Create a custom boxing timer.
Set the duration of each round.
Set the duration of each rest period.
Set the total number of rounds.
Save timer presets locally.
View saved timer presets.
Edit existing timer presets.
Delete timer presets.
Automatically switch between round and rest states.
Display the remaining time during a workout.

BUILD AND RUN
Clone the repository or download the project.
Open the project in Android Studio.
Wait for Gradle synchronization to finish.
Select an Android emulator or connect an Android device.
Click the Run button in Android Studio.
The application will build and launch on the selected device.
            gradle-wrapper.jar
            gradle-wrapper.properties
