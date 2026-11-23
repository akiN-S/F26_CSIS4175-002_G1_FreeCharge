# AGENT.md — FreeCharge

Guidance for AI coding agents working in this repository. Read this file before making changes.

## Project overview

FreeCharge is an Android app for finding free public electrical outlets. Users sign in and switch between two modes:

- **Contributor Mode:** add, edit, and delete outlet locations they created; upload one photo per location; review feedback on their locations.
- **Finder Mode:** browse locations on a Google Map and in a list, search and filter, save favourites, and submit availability feedback.

When a Finder submits feedback, a notification is sent to the owner of that location. There is no new-location notification.

Course project for CSIS 4175 (Mobile Application Development II), Fall 2026. Team: Akito Nakajima and Alex Kim.

## Tech stack

- **Language:** Java (not Kotlin). Layouts in XML with ViewBinding.
- **UI:** single `MainActivity` + Fragments, Jetpack Navigation (`nav_graph.xml`), RecyclerView.
- **Backend:** Firebase Authentication (email/password), Cloud Firestore, Firebase Storage, Firebase Cloud Messaging, one Cloud Function (`functions/index.js`).
- **Maps:** Google Maps SDK for Android (basic dynamic maps only).
- **Local database:** none. Do not add Room or SQLite.

## Hard rules

1. **Firestore is the only database.** Offline support comes from Firestore's built-in persistence. Do not add Room, SQLite, or a custom cache layer.
2. **Do not use paid Google Maps features:** no Map IDs, Street View, Places API/SDK, Geocoding API, or Directions API. Map styling, if needed, uses JSON styles.
3. **Never commit secrets.** The Maps API key lives in `local.properties` and is loaded with the Secrets Gradle Plugin. Do not hard-code keys in `AndroidManifest.xml`, Gradle files, or source.
4. **Search is client-side.** Firestore has no `LIKE` queries. Do not add Algolia, Typesense, or Firestore full-text search.
5. **Use server timestamps** (`FieldValue.serverTimestamp()`) for `createdAt`, `updatedAt`, `submittedAt`, and `addedAt`. Do not store client-generated `long` times.
6. **Never send `createdByUid` on update.** It is set once on create and is immutable.
7. **Remove Firestore listeners** (`ListenerRegistration.remove()`) in `onDestroyView()`.
8. **All fragments extend `BaseFragment<BindingT extends ViewBinding>`.** Do not create bindings or NavControllers manually in child fragments.
9. **Do not hard-code user-facing strings, colors, or dimensions.** Use resource files.
10. **Firestore field names and paths must match the data model below exactly.** Changing them requires updating this file, the model classes, the rules, and the indexes together.

## Data model (Cloud Firestore)

```
locations/{locationId}
└── feedback/{feedbackId}

users/{uid}                     (document need not exist)
├── favorites/{locationId}
└── fcmTokens/{token}

Storage: locations/{locationId}/photo1.jpg
```

### `locations/{locationId}` — `model/ChargingLocation.java`

| Field | Type | Required | Notes |
|---|---|---|---|
| (doc ID) | string | ✓ | Created with `collection("locations").document()` before the photo upload |
| `createdByUid` | string | ✓ | Owner UID. Immutable |
| `placeName` | string | ✓ | |
| `address` | string | ✓ | |
| `neighbourhood` | string | | |
| `latitude` | number | ✓ | |
| `longitude` | number | ✓ | |
| `description` | string | | |
| `hasSeat` | boolean | ✓ | Seat beside the socket |
| `isAvailable` | boolean | ✓ | Set by owner |
| `photoUrl` | string | | Storage download URL |
| `photoPath` | string | | `locations/{id}/photo1.jpg` |
| `createdAt` | timestamp | ✓ | Server timestamp |
| `updatedAt` | timestamp | ✓ | Server timestamp |

There is no favourite field on a location.

### `locations/{locationId}/feedback/{feedbackId}` — `model/OutletFeedback.java`

| Field | Type | Required | Notes |
|---|---|---|---|
| `submittedByUid` | string | ✓ | |
| `locationOwnerUid` | string | ✓ | Denormalized copy of the location's `createdByUid` |
| `locationName` | string | ✓ | Denormalized copy of `placeName` |
| `feedbackType` | string | ✓ | `WORKING` \| `NOT_WORKING` \| `OUTLET_REMOVED` \| `WRONG_INFORMATION` |
| `comment` | string | | |
| `reviewStatus` | string | ✓ | `PENDING` \| `RESOLVED` \| `DISMISSED`. Always `PENDING` on create |
| `submittedAt` | timestamp | ✓ | Server timestamp |

No `locationId` field; it is the parent document ID.

### `users/{uid}/favorites/{locationId}`

| Field | Type | Required | Notes |
|---|---|---|---|
| (doc ID) | string | ✓ | The favourite's `locationId` |
| `addedAt` | timestamp | ✓ | Server timestamp |

### `users/{uid}/fcmTokens/{token}`

| Field | Type | Required | Notes |
|---|---|---|---|
| (doc ID) | string | ✓ | The device's FCM registration token. One document per signed-in device |
| `updatedAt` | timestamp | ✓ | Server timestamp. Refreshed each time the token is saved |

No model class; written with a `Map`.

## Queries and indexes

| Screen | Query | Index |
|---|---|---|
| MapFragment, FindLocationsFragment | Snapshot listener on all `locations`; filter on client | none |
| Favourites (list, details) | Snapshot listener on `users/{uid}/favorites`, held as `Set<String>` | none |
| MyLocationsFragment | `locations` where `createdByUid == uid` order by `createdAt` desc | `createdByUid` ASC, `createdAt` DESC |
| LocationDetailFragment | get `locations/{locationId}` | none |
| FeedbackManagementFragment, pending count | collection group `feedback` where `locationOwnerUid == uid` and `reviewStatus == "PENDING"` order by `submittedAt` desc | collection group: `locationOwnerUid` ASC, `reviewStatus` ASC, `submittedAt` DESC |
| Cloud Function (feedback notification) | get all documents in `users/{locationOwnerUid}/fcmTokens` (Admin SDK) | none |

Keep `firestore.indexes.json` in sync with this table.

## Required write sequences

**Add location**
1. Generate the document ID.
2. Upload the photo to `locations/{id}/photo1.jpg`.
3. Write the location document with `photoUrl` and `photoPath`.
4. If step 3 fails, delete the uploaded photo.

**Replace photo:** upload to the same path, then update `photoUrl` and `updatedAt`.

**Delete location** (Firestore has no cascading deletes)
1. Delete all `feedback` documents with a `WriteBatch`.
2. Delete the location document.
3. Delete the Storage photo.

**Submit feedback:** copy `locationOwnerUid` and `locationName` from the location; set `reviewStatus` to `PENDING`. The client does not send the notification; the Cloud Function does.

**Register FCM token:** set `users/{uid}/fcmTokens/{token}` with `updatedAt` (`FcmTokenRepository`). Skip if no user is signed in. Called from two places only:
- `MainActivity`: a `FirebaseAuth.AuthStateListener` (added in `onStart()`, removed in `onStop()`) calls `registerCurrentToken()` whenever a user is signed in. This covers app start, sign-in, and registration. Do not also call it from `AuthRepository`, `LoginFragment`, or `RegisterFragment`.
- `FreeChargeMessagingService.onNewToken()`: calls `saveToken(token)`.

**Sign out:** `AuthRepository.signOut(Context, Runnable onComplete)`
1. Delete `users/{uid}/fcmTokens/{token}` for this device with `FcmTokenRepository.removeCurrentToken()` (must run while still authenticated; finishes within about 3 seconds, including offline).
2. Cancel shown notifications (`NotificationHelper.cancelAll()`).
3. Call `FirebaseAuth.signOut()`, even if step 1 failed. The client-side owner check in `FreeChargeMessagingService` prevents the next user from seeing the previous user's notifications.
4. Run `onComplete`. Callers navigate only inside `onComplete`; navigating earlier sends a still-signed-in user to `WelcomeFragment`.

**Stale favourites:** when building the favourites list, hide favourites whose location is missing. Delete the stale favourite document only if the `locations` snapshot came from the server (`!snapshot.getMetadata().isFromCache()`); never delete based on a cache-only snapshot.

## Search

Client-side, case-insensitive contains-match on `placeName`, `address`, and `neighbourhood`, using `toLowerCase(Locale.ROOT)`. Filters: `hasSeat`, `isAvailable`, favourites only. Implemented in `util/LocationFilter.java`. Address geocoding is out of scope.

## Security rules

**`firestore.rules`**

- `locations/{id}`: read if signed in. Create if `createdByUid == request.auth.uid` and required fields are valid. Update/delete by owner only; `createdByUid` must not change.
- `locations/{id}/feedback/{fid}`: read if signed in. Create if `submittedByUid == request.auth.uid`, `locationOwnerUid` equals the parent's `createdByUid`, and `reviewStatus == "PENDING"`. Update by location owner only, and only `reviewStatus` may change. Delete by location owner only.
- `users/{uid}/favorites/{locationId}`: read/write only if `request.auth.uid == uid`.
- `users/{uid}/fcmTokens/{token}`: read/write only if `request.auth.uid == uid`. The Cloud Function reads tokens with the Admin SDK, which bypasses rules.

**`storage.rules`**

- `locations/{locationId}/photo1.jpg`: read if signed in. Write/delete only image MIME types under ~5 MB, by the location owner (checked through Firestore). On first upload the location document does not exist yet, so allow signed-in users to create in that case.

## Notifications

Only one notification exists: **feedback submitted**, sent to the location owner. Do not add FCM topics or a new-location notification.

- `functions/index.js` triggers on create of `locations/{locationId}/feedback/{feedbackId}`.
    - Skip if `submittedByUid == locationOwnerUid` (owner gave feedback on their own location).
    - Read all tokens in `users/{locationOwnerUid}/fcmTokens` and send a **data message** to each token.
    - Payload: `locationId`, `feedbackId`, `locationOwnerUid`, `locationName`, `feedbackType`.
    - Delete token documents for which FCM returns `messaging/registration-token-not-registered` or `messaging/invalid-registration-token`.
- `FreeChargeMessagingService`
    - `onMessageReceived()`: show the notification only if `locationOwnerUid` equals the current user's UID; otherwise ignore it.
    - `onNewToken()`: save the token as described in **Register FCM token**.
- Notification channel: `feedback` (one channel only). Text is built from `locationName` and `feedbackType` using string resources.
- Tapping the notification starts `MainActivity` with the extra `open_feedback_management` (`onCreate()` or `onNewIntent()`). `MainActivity` clears the back stack and opens `modeSelectionFragment` → `contributorDashboardFragment` → `feedbackManagementFragment`. If the user is not signed in, it opens `welcomeFragment` → `loginFragment` instead.
- Request `POST_NOTIFICATIONS` at runtime on Android 13+. `MainActivity` asks once per activity instance, from the `AuthStateListener`, when a user is signed in.

## Project structure

```
MainActivity.java
model/          ChargingLocation, OutletFeedback
ui/             BaseFragment, ModeSelectionFragment
ui/auth/        WelcomeFragment, LoginFragment, RegisterFragment
ui/contributor/ ContributorDashboardFragment, MyLocationsFragment, MyLocationsAdapter,
                ContributorLocationDetailFragment, AddEditLocationFragment
ui/finder/      FindLocationsFragment, LocationAdapter, LocationDetailFragment
ui/map/         MapFragment, MapPickerFragment
ui/feedback/    SubmitFeedbackFragment, FeedbackManagementFragment
data/firebase/  AuthRepository, LocationRepository, FeedbackRepository,
                FavoriteRepository, PhotoStorageRepository, FcmTokenRepository
notification/   FreeChargeMessagingService, NotificationHelper
util/           LocationFilter, PhotoValidator, PhotoLoader
functions/index.js
firestore.rules, firestore.indexes.json, storage.rules
```

Extend existing files (`MainActivity.java`, `BaseFragment.java`, `nav_graph.xml`) rather than duplicating them. Create new files under the existing application package.

## Code conventions

- Navigation arguments for a location use the name `locationId` (String).
- Finder list uses `LocationAdapter`; contributor list uses `MyLocationsAdapter`. Keep them separate.
- Use `@NonNull` / `@Nullable` on public methods; use `@CallSuper` on overridable `BaseFragment` lifecycle methods.
- Handle every Firebase `Task` failure and show a user-facing message via `BaseFragment` helpers (`showToast`, loading indicator).
- Call `requireLogin()` before protected actions.
- In `strings.xml` and other shared resource files, add entries at the end of the matching feature section (`<!-- Auth -->`, `<!-- Contributor -->`, `<!-- Finder -->`, `<!-- Feedback -->`, `<!-- Photo -->`, `<!-- Notification -->`).

## Ownership

| Area | Owner |
|---|---|
| `MainActivity`, `BaseFragment`, `activity_main.xml`, `nav_graph.xml`, resource files, `AndroidManifest.xml`, Gradle files, model classes, `firestore.rules`, `firestore.indexes.json` | Shared |
| Contributor screens, `AddEditLocationFragment`, `MapPickerFragment`, `LocationRepository` | Akito |
| Photos: `PhotoStorageRepository`, `PhotoValidator`, `PhotoLoader`, `storage.rules` | Akito |
| Notifications: `FreeChargeMessagingService`, `NotificationHelper`, `FcmTokenRepository`, `functions/index.js` | Akito |
| Auth screens, `AuthRepository`, `ModeSelectionFragment` | Alex |
| Finder screens, `MapFragment`, `LocationAdapter`, `LocationFilter` | Alex |
| Favourites: `FavoriteRepository` | Alex |
| Feedback: `SubmitFeedbackFragment`, `FeedbackManagementFragment`, `FeedbackRepository` | Alex |

When a change touches a shared file, keep the diff minimal and limited to the task.

Cross-owner touch points for notifications: `AuthRepository.signOut()` (Alex) calls `FcmTokenRepository` (Akito) before sign-out, and `ModeSelectionFragment` (Alex) navigates in its callback. Token registration on sign-in is in `MainActivity` (shared), not in `AuthRepository`. `FeedbackRepository` (Alex) is unchanged; its feedback documents are the Cloud Function's trigger, so their field names must not change without telling Akito.

## Git workflow

- Follow `CONTRIBUTING.md` when recommending or creating branch names and commit messages.
- Branch names use lowercase and hyphens with a work-type prefix: `feature/`, `fix/`, `refactor/`, `docs/`, or `chore/`.
- Commit messages use `<type>: <short description>` in present tense, under approximately 50 characters. Types: `feat`, `fix`, `refactor`, `style`, `docs`, or `chore`.
- Branches: `main` (release), `dev` (integration), `feature/*` (work).
- Branch from `dev`; open PRs into `dev`. Never commit directly to `main` or `dev`.
- Keep PRs small. Every PR is reviewed by the other team member.

## Build and run

Building, running, and testing the app are done by the developers in **Android Studio**. Agents must not run Gradle builds, install the app, start emulators, or deploy to Firebase. After making changes, tell the developer what to build or test in Android Studio.

Notes for the developers:

- Use an emulator image **with Google Play** (Maps needs Google Play services).
- Each developer's debug SHA-1 must be registered on the Maps API key restriction.
- The Firebase project is on the Blaze plan (required for Storage and Functions). Stay within the no-cost quotas.