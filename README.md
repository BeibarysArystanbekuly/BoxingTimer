# TimerBoxing

TimerBoxing is an Android interval timer for boxing training. Create, rename,
edit, or delete timers from **Workouts**. New custom timers start with four
3-minute rounds, 1-minute rests between rounds, and zero preparation time
(15 minutes total). **Browse > Exercises** opens the exercise catalog, and
**Browse > Nearby gyms** opens a search in Google Maps or a browser. The app uses
a dark theme.

## Screenshots

| Workouts (dark mode) | Round timer | Browse | Exercise catalog |
| --- | --- | --- | --- |
| <img src="design/screenshots/workouts-dark.png" alt="Workout presets in dark mode" width="200"> | <img src="design/screenshots/workout-timer.png" alt="Amateur Boxing timer ready for round one" width="200"> | <img src="design/screenshots/browse.png" alt="Browse options for exercises and nearby gyms" width="200"> | <img src="design/screenshots/exercises.png" alt="Exercise catalog with muscle and equipment tags" width="200"> |

## Demo

[Watch the TimerBoxing demo on YouTube](https://youtu.be/S5Efv5a8m58?si=kHDkC7fnhwza7Y0N).

## Build and run

1. Open the repository in Android Studio with Android SDK 37 installed. Use an
   emulator or device running Android 7.0 (API 24) or later. Use a Google Play
   emulator image or a device with Google Play services when testing FCM.
2. Set up Firebase as described below. Gradle already applies the Google Services
   plugin and declares the Firebase dependencies.
3. Sync Gradle, select the `app` run configuration and a device, then click **Run**.

Run `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` for
local checks. On Windows, use `.\gradlew.bat` in place of `./gradlew`.

## Firebase setup

1. Use the Firebase project associated with `app/google-services.json` if you
   have access, or register an Android app with package name
   `com.example.timerboxing` in your own Firebase project. Download its config
   as `app/google-services.json`. Use the project ID in that file for the steps
   below. [Firebase Android setup](https://firebase.google.com/docs/android/setup)
2. Enable **Authentication > Sign-in method > Email/Password**. The default
   hosted handler supports profile email-change verification. Review the email
   templates under **Authentication > Templates** if you customize the emails.
3. Create the default Cloud Firestore database in production mode. Publish
   [firestore.rules](firestore.rules) via the Console's Rules tab or run
   `firebase deploy --only firestore:rules --project YOUR_PROJECT_ID` from
   the repository root using an authenticated Firebase CLI. The rules cover
   account timers, legacy notes, the FCM token field, and exercise bookmarks.
   If the database also serves other apps, preserve their rules when merging.
4. Enable Google Analytics for the project to receive app events. For push
   delivery, use **Enable notifications** in Workouts on Android 13 and later,
   then send a test notification from Firebase Console to the debug device token.

### Timer sync

`FirebaseWorkoutRepository` reads and writes timer definitions under
`users/{uid}/timers/{workoutId}`. The workout list, detail, and settings share
the signed-in account's repository. Loads merge Firebase documents with bundled
presets. A saved document overrides its preset, and an empty document records a
deletion and keeps that ID reserved. Create and save use Firestore transactions.
The repository publishes the loaded list and acknowledged local changes through
`StateFlow`. Changes made on another device appear on the next successful fetch,
such as after reopening the app or retrying a load.

On upgrade, custom timers and edited presets from the old SharedPreferences store
are assigned to the first account that begins an import. The app only creates
documents for missing IDs and marks the import complete after the writes succeed.
An interrupted import can resume for that account without overwriting existing
Firestore documents.

Only timer definitions sync. Playback position, pause state, and the active
session's settings snapshot live in the detail ViewModel. A preset edit applies
to a running or paused session after reset or when starting a new session.

To check sync, create and edit a timer on one device, then open Workouts on
another device signed in to the same account. Delete the timer and reload the
list on the other device. Sign in with a second account to check isolation.
Inspect the timer document under the original UID in Firestore Console.

## Exercise API setup

**Browse > Exercises** fetches paginated exercise guides from wger using Retrofit
and Gson at `https://wger.de/api/v2/exerciseinfo/`. The public catalog needs an
internet connection and no wger account, API key, or local configuration.
The app ships with the Android internet permission. Room caches the catalog after
a successful load and provides it if a subsequent API request fails. To check
this, load Exercises online, disconnect, then reopen the catalog. With a fresh
install and no cached catalog, a failed request displays an error with Retry.
[Public exercise endpoint](https://wger.de/api/v2/exerciseinfo/?limit=1)

Guides show English names, instructions, muscles, equipment, and contributor
images or notes when available. Source and license links appear in each guide.
Exercise bookmarks are stored per account in
`bookmarkAccounts/{uid}/exercises/{exerciseId}`. Nearby gym search uses an
external map or browser and needs no Maps SDK key or location permission.

## Must requirements

The links point to the source or documentation used to review each requirement. The [project checklist](android-final-project-checklist.md) tracks outstanding release and device checks.

| ID | Requirement | Implementation or evidence |
| --- | --- | --- |
| AR-1 | Package layering | [presentation](app/src/main/java/com/example/timerboxing/presentation), [domain](app/src/main/java/com/example/timerboxing/domain), [data](app/src/main/java/com/example/timerboxing/data), [di](app/src/main/java/com/example/timerboxing/di) |
| AR-2 | Domain dependency boundaries | [domain](app/src/main/java/com/example/timerboxing/domain) |
| AR-3 | Repository interfaces and implementations | [WorkoutRepository.kt](app/src/main/java/com/example/timerboxing/domain/repository/WorkoutRepository.kt), [FirebaseWorkoutRepository.kt](app/src/main/java/com/example/timerboxing/data/repository/FirebaseWorkoutRepository.kt) |
| AR-5 | Read-only ViewModel state | [AuthViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/auth/AuthViewModel.kt), [WorkoutListViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/workoutlist/WorkoutListViewModel.kt) |
| AR-6 | Unidirectional data flow | [ExerciseListRoute.kt](app/src/main/java/com/example/timerboxing/presentation/exerciselist/ExerciseListRoute.kt), [ExerciseListScreen.kt](app/src/main/java/com/example/timerboxing/presentation/exerciselist/ExerciseListScreen.kt) |
| AR-7 | Koin dependency injection | [AppModule.kt](app/src/main/java/com/example/timerboxing/di/AppModule.kt), [FirebaseModule.kt](app/src/main/java/com/example/timerboxing/di/FirebaseModule.kt), [NetworkModule.kt](app/src/main/java/com/example/timerboxing/di/NetworkModule.kt), [BoxingApplication.kt](app/src/main/java/com/example/timerboxing/BoxingApplication.kt) |
| AR-9 | Single Activity and navigation host | [MainActivity.kt](app/src/main/java/com/example/timerboxing/MainActivity.kt), [BoxingApp.kt](app/src/main/java/com/example/timerboxing/BoxingApp.kt) |
| FN-1 | Clean APK install and main flow | [build.gradle.kts](app/build.gradle.kts), [MainActivity.kt](app/src/main/java/com/example/timerboxing/MainActivity.kt) |
| FN-2 | Workout CRUD | [WorkoutListViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/workoutlist/WorkoutListViewModel.kt), [WorkoutSettingsViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/workoutsettings/WorkoutSettingsViewModel.kt), [FirebaseWorkoutRepository.kt](app/src/main/java/com/example/timerboxing/data/repository/FirebaseWorkoutRepository.kt) |
| FN-3 | Navigation and workout ID argument | [BoxingApp.kt](app/src/main/java/com/example/timerboxing/BoxingApp.kt) |
| FN-4 | Retrofit and Gson | [ExerciseApi.kt](app/src/main/java/com/example/timerboxing/data/remote/ExerciseApi.kt), [NetworkModule.kt](app/src/main/java/com/example/timerboxing/di/NetworkModule.kt) |
| FN-5 | Loading, empty, error and retry | [WorkoutListScreen.kt](app/src/main/java/com/example/timerboxing/presentation/workoutlist/WorkoutListScreen.kt), [ExerciseListScreen.kt](app/src/main/java/com/example/timerboxing/presentation/exerciselist/ExerciseListScreen.kt), [SavedExercisesRoute.kt](app/src/main/java/com/example/timerboxing/presentation/exerciselist/SavedExercisesRoute.kt) |
| FN-6 | Room entity, DAO and Flow | [BoxingDatabase.kt](app/src/main/java/com/example/timerboxing/data/local/BoxingDatabase.kt), [CachedExerciseRepository.kt](app/src/main/java/com/example/timerboxing/data/repository/CachedExerciseRepository.kt) |
| FN-7 | Persisted workout sort order | [WorkoutListViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/workoutlist/WorkoutListViewModel.kt), [WorkoutStore.kt](app/src/main/java/com/example/timerboxing/data/remote/WorkoutStore.kt) |
| FN-9 | Rotation and lifecycle state | [WorkoutDetailViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/workoutdetail/WorkoutDetailViewModel.kt), [WorkoutSettingsScreen.kt](app/src/main/java/com/example/timerboxing/presentation/workoutsettings/WorkoutSettingsScreen.kt) |
| FN-10 | Coroutine scopes and I/O | [ExerciseListViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/exerciselist/ExerciseListViewModel.kt), [CachedExerciseRepository.kt](app/src/main/java/com/example/timerboxing/data/repository/CachedExerciseRepository.kt) |
| FN-11 | Flow to StateFlow and error handling | [NotesViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/notes/NotesViewModel.kt), [NotesRepositoryImpl.kt](app/src/main/java/com/example/timerboxing/data/repository/NotesRepositoryImpl.kt) |
| FN-12 | Notification permission and delivery | [NotificationPermission.kt](app/src/main/java/com/example/timerboxing/presentation/permission/NotificationPermission.kt), [PushService.kt](app/src/main/java/com/example/timerboxing/notifications/PushService.kt), [AndroidManifest.xml](app/src/main/AndroidManifest.xml) |
| FN-13 | Firebase Auth and session restoration | [FirebaseAuthRepository.kt](app/src/main/java/com/example/timerboxing/data/repository/FirebaseAuthRepository.kt), [AuthViewModel.kt](app/src/main/java/com/example/timerboxing/presentation/auth/AuthViewModel.kt), [BoxingApp.kt](app/src/main/java/com/example/timerboxing/BoxingApp.kt) |
| FN-14 | Firestore owner-only access | [FirebaseWorkoutRepository.kt](app/src/main/java/com/example/timerboxing/data/repository/FirebaseWorkoutRepository.kt), [firestore.rules](firestore.rules) |
| UI-1 | Compose UI | [WorkoutDetailScreen.kt](app/src/main/java/com/example/timerboxing/presentation/workoutdetail/WorkoutDetailScreen.kt), [ExerciseDetailScreen.kt](app/src/main/java/com/example/timerboxing/presentation/exerciselist/ExerciseDetailScreen.kt) |
| UI-2 | Stable list keys and screen chrome | [WorkoutListScreen.kt](app/src/main/java/com/example/timerboxing/presentation/workoutlist/WorkoutListScreen.kt), [ExerciseListScreen.kt](app/src/main/java/com/example/timerboxing/presentation/exerciselist/ExerciseListScreen.kt) |
| UI-3 | Custom Material 3 theme | [Theme.kt](app/src/main/java/com/example/timerboxing/ui/theme/Theme.kt), [Color.kt](app/src/main/java/com/example/timerboxing/ui/theme/Color.kt), [Type.kt](app/src/main/java/com/example/timerboxing/ui/theme/Type.kt) |
| UI-10 | State hoisting | [WorkoutSettingsRoute.kt](app/src/main/java/com/example/timerboxing/presentation/workoutsettings/WorkoutSettingsRoute.kt), [WorkoutSettingsScreen.kt](app/src/main/java/com/example/timerboxing/presentation/workoutsettings/WorkoutSettingsScreen.kt) |
| CQ-1 | Idiomatic Kotlin models and UI state | [Workout.kt](app/src/main/java/com/example/timerboxing/domain/model/Workout.kt), [UiState.kt](app/src/main/java/com/example/timerboxing/presentation/UiState.kt) |
| CQ-2 | Null-safe data handling | [ExerciseDto.kt](app/src/main/java/com/example/timerboxing/data/remote/ExerciseDto.kt), [FirebaseWorkoutRepository.kt](app/src/main/java/com/example/timerboxing/data/repository/FirebaseWorkoutRepository.kt) |
| DD-1 | Meaningful commit history | [Commit history](#commit-history) |
| DD-2 | README setup and libraries | [build and run](#build-and-run), [firebase setup](#firebase-setup), [exercise api setup](#exercise-api-setup), [build.gradle.kts](app/build.gradle.kts) |
| DD-3 | Architecture diagram and package tree | [architecture.mmd](design/architecture.mmd), [package tree](#package-tree) |
| DD-6 | Debug APK in GitHub Release | [build.gradle.kts](app/build.gradle.kts), [build and run](#build-and-run) |

### Commit history

Run `git log --oneline` from the repository root to review the commit history.

## Architecture

[Open the editable Mermaid diagram](design/architecture.mmd).

Compose routes collect ViewModel state with lifecycle awareness and pass state
and callbacks to screens. Koin wires ViewModels, repositories, Firebase clients,
Room, and Retrofit. `BoxingApp` selects the authenticated graph by UID and
shares the workout repository through `ProfileTimersViewModel`.
`WorkoutDetailViewModel` owns the countdown and session snapshot, and
`WorkoutDetailRoute` handles lifecycle and audio effects.

### Package tree

Production Kotlin source lives under `app/src/main/java/com/example/timerboxing/`.

```text
com.example.timerboxing/
├── data/
│   ├── analytics/
│   │   └── FirebaseAppAnalytics.kt
│   ├── local/
│   │   └── BoxingDatabase.kt
│   ├── remote/
│   │   ├── ExerciseApi.kt
│   │   ├── ExerciseDto.kt
│   │   ├── NoteDto.kt
│   │   ├── WorkoutPresets.kt
│   │   └── WorkoutStore.kt
│   └── repository/
│       ├── CachedExerciseRepository.kt
│       ├── ExerciseRepositoryImpl.kt
│       ├── FirebaseAuthRepository.kt
│       ├── FirebaseProfileRepository.kt
│       ├── FirebaseWorkoutRepository.kt
│       ├── NotesRepositoryImpl.kt
│       ├── SavedExercises.kt
│       └── WorkoutRepositoryImpl.kt
├── di/
│   ├── AppModule.kt
│   ├── FirebaseModule.kt
│   └── NetworkModule.kt
├── domain/
│   ├── analytics/
│   │   └── AppAnalytics.kt
│   ├── model/
│   │   ├── Exercise.kt
│   │   ├── Note.kt
│   │   ├── Workout.kt
│   │   └── WorkoutTimer.kt
│   ├── repository/
│   │   ├── AuthRepository.kt
│   │   ├── ExerciseRepository.kt
│   │   ├── NotesRepository.kt
│   │   ├── ProfileRepository.kt
│   │   └── WorkoutRepository.kt
│   └── usecase/
│       ├── FindLatestWorkoutCueUseCase.kt
│       └── RenameWorkoutUseCase.kt
├── notifications/
│   ├── PushNotifications.kt
│   ├── PushService.kt
│   ├── PushTokens.kt
│   └── PushTokenSync.kt
├── presentation/
│   ├── analytics/
│   │   └── TrackScreenView.kt
│   ├── auth/
│   │   ├── AuthErrorMessage.kt
│   │   ├── AuthScreen.kt
│   │   └── AuthViewModel.kt
│   ├── browse/
│   │   └── BrowseScreen.kt
│   ├── components/
│   │   ├── ConfirmationDialog.kt
│   │   ├── DesignComponents.kt
│   │   ├── DesignPreviews.kt
│   │   └── PreviewWorkouts.kt
│   ├── exerciselist/
│   │   ├── ExerciseDetailScreen.kt
│   │   ├── ExerciseListRoute.kt
│   │   ├── ExerciseListScreen.kt
│   │   ├── ExerciseListViewModel.kt
│   │   ├── SavedExercisesRoute.kt
│   │   └── SavedExercisesViewModel.kt
│   ├── format/
│   │   └── DurationFormatter.kt
│   ├── notes/
│   │   ├── NotesRoute.kt
│   │   ├── NotesScreen.kt
│   │   ├── NotesUiState.kt
│   │   └── NotesViewModel.kt
│   ├── permission/
│   │   └── NotificationPermission.kt
│   ├── profile/
│   │   ├── EditProfileRoute.kt
│   │   ├── EditProfileScreen.kt
│   │   ├── ProfileRoute.kt
│   │   ├── ProfileScreen.kt
│   │   └── ProfileViewModel.kt
│   ├── workoutdetail/
│   │   ├── components/
│   │   │   └── TimerControls.kt
│   │   ├── platform/
│   │   │   ├── WorkoutLifecycleObserver.kt
│   │   │   └── WorkoutSignal.kt
│   │   ├── WorkoutDetailRoute.kt
│   │   ├── WorkoutDetailScreen.kt
│   │   ├── WorkoutDetailUiState.kt
│   │   └── WorkoutDetailViewModel.kt
│   ├── workoutlist/
│   │   ├── components/
│   │   │   └── WorkoutCard.kt
│   │   ├── ProfileTimersViewModel.kt
│   │   ├── WorkoutListRoute.kt
│   │   ├── WorkoutListScreen.kt
│   │   ├── WorkoutListUiState.kt
│   │   └── WorkoutListViewModel.kt
│   ├── workoutsettings/
│   │   ├── DurationInput.kt
│   │   ├── DurationPickerDialog.kt
│   │   ├── WorkoutSettingsRoute.kt
│   │   ├── WorkoutSettingsScreen.kt
│   │   ├── WorkoutSettingsUiState.kt
│   │   └── WorkoutSettingsViewModel.kt
│   └── UiState.kt
├── ui/
│   └── theme/
│       ├── Color.kt
│       ├── Spacing.kt
│       ├── Theme.kt
│       └── Type.kt
├── AppStrings.kt
├── BoxingApp.kt
├── BoxingApplication.kt
└── MainActivity.kt
```

## Profile editing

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

## Lifecycle and one-shot sound events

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

## SIS7 step 4: Historical Firestore notes workflow

The Workout notes entry was removed from the workouts screen; the notes implementation
and existing stored notes remain. The following describes the earlier notes workflow.
Add a training
note, mark it done with the checkbox, or delete it. Notes are stored separately
for each account at `users/{uid}/notes/{documentId}`.
`NoteDto` holds the document ID and server-created timestamp. The repository
observes snapshots ordered by `createdAt` descending and awaits each write.
The domain `Note` stays independent of Firebase. The ViewModel uses `map`,
`catch`, and `stateIn` to expose Loading, Success, and Error, with Retry for
listener errors and a separate error for failed writes that preserves the draft.
The listener switches with authentication and stops when the screen is no longer
collected (after a five-second grace period).

For the historical workflow, create the default Firestore database and publish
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
  `workout_settings` or `exercises`. Ordinary recomposition does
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

AI assistance is documented in [AI_USAGE.md](AI_USAGE.md).
