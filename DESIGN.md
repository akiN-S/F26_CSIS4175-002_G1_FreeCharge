# FreeCharge: Free Electrical Outlet Finder

**Course:** CSIS 4175-002 – Mobile Application Development II
**Term:** Fall 2026
**Team members:** Akito Nakajima (Student ID: 300422052) and Alex Kim (Student ID: 300427965)
**Document status:** Fifth draft (NoSQL data design, Firestore-only storage, feature-based responsibilities, feedback notifications replace new-location notifications)

---

## 1. Project Title and Description

### Project title

FreeCharge: Free Electrical Outlet Finder

### Project description

FreeCharge is an Android application that helps people find publicly accessible electrical outlets for charging personal devices. Charging locations will appear on a live Google Map and in a searchable list. Authenticated users can add and maintain outlet locations, indicate whether a seat is available beside the socket, upload one useful location photo, save favourite locations, and submit availability feedback. When a Finder submits feedback, the contributor who owns that location receives a notification.

The application will be developed in Android Studio using Java and XML layouts. Firebase Authentication will identify users, Cloud Firestore will store and share all application data between devices, Firebase Storage will store location photos, Firebase Cloud Messaging will deliver notifications, and Google Maps SDK for Android will display outlet markers. Cloud Firestore's built-in offline persistence will cache data on the device, so no separate local database is used. Favourites are stored per user in Firestore, so they are available on any device the user signs in to.

Each authenticated account can switch between two clearly separated modes:

1. **Contributor Mode:** adds, edits, manages, and removes locations created by the authenticated user.
2. **Finder Mode:** views the map, searches and filters locations, saves favourites, and submits feedback about availability.

The main workflow is:

> User signs in → switches to Contributor Mode → selects a point on the map, previews a photo, and adds a location → another user switches to Finder Mode → opens the map marker and location details → submits availability feedback → the contributor receives a notification → opens it and resolves or dismisses the feedback.

---

## 2. Problem Statement and Objectives

### 2.1 Problem statement

People frequently need to charge a personal device while studying, travelling, working remotely, or waiting in a public place. Although electrical outlets may be available in libraries, cafés, community centres, shopping areas, and educational institutions, information about them is usually incomplete or difficult to find. A person may arrive at a location and discover that the outlet is unavailable, has no nearby seat, or is no longer working.

Existing map applications primarily identify businesses and buildings rather than individual charging amenities. FreeCharge addresses this problem by maintaining simple, community-provided information specifically about free electrical outlets. Each listing will describe the socket location, whether a seat is available, a photo, and its current availability.

### 2.2 Project objectives

The objectives of FreeCharge are to:

- Help users quickly find places where they can charge a personal device.
- Allow contributors to create and maintain reliable outlet listings.
- Keep location entry simple so contributors can add useful information quickly.
- Allow finders to report whether information is correct or an outlet is unavailable.
- Display charging locations with interactive Google Map markers.
- Authenticate users and identify the owner of each location using Firebase Authentication.
- Demonstrate two distinct modes with different screens and permissions.
- Share current location data between devices using Cloud Firestore.
- Provide offline access to previously loaded data using Firestore offline persistence.
- Store each user's favourites in Firestore so they follow the user across devices.
- Upload, replace, display, and delete one photo for each location using Firebase Storage.
- Notify contributors when a Finder submits feedback for one of their locations, so outdated information is corrected quickly.
- Demonstrate complete Create, Read, Update, and Delete operations.
- Provide structured navigation using activities and fragments.
- Apply input validation, error handling, confirmation dialogs, and user feedback.
- Use the implementation to study and explain reusable Java syntax, Android lifecycle rules, listeners, callbacks, inheritance, and asynchronous Firebase operations.

---

## 3. Target Users and Intended Purpose

### 3.1 Mode separation

FreeCharge will support multiple authenticated accounts. Each account can switch between Finder Mode and Contributor Mode from the application menu. The two modes use separate navigation and functions. In Contributor Mode, a user may edit or delete only locations whose `createdByUid` matches the current Firebase user ID. In Finder Mode, the same account can browse all locations, save favourites, and submit feedback but cannot access location-management controls.

### 3.2 Outlet Finders

Outlet Finders are people who need temporary access to electricity while away from home. Examples include:

- College and university students
- Remote workers
- Travellers and commuters
- Library and community-centre visitors
- People whose device battery is low during an emergency

Their purpose for using FreeCharge is to search for an appropriate free charging location, view its details and photo, mark useful places as favourites, and provide availability feedback after visiting.

### 3.3 Outlet Contributors

Outlet Contributors are people who know about accessible outlets and are willing to maintain listings. Examples include:

- Café or business employees
- Library or community-centre staff
- Campus staff or student volunteers
- Community members familiar with public facilities

Their purpose for using FreeCharge is to add reliable charging locations, keep listing information accurate, review feedback, and update or remove outdated listings.

---

## 4. Proposed Features and Functionalities

### 4.1 Shared features

- Register and sign in with email and password using Firebase Authentication.
- Switch between Finder Mode and Contributor Mode from the menu.
- Keep the authenticated Firebase user ID available for ownership checks.
- Register the device for notifications on sign-in and unregister it on sign-out.
- Validate required fields and display clear error messages.
- Display confirmation and error feedback using dialogs, Toasts, or Snackbars.

### 4.2 Outlet Contributor features

- View a contributor dashboard.
- Add a new charging location.
- Select the exact location on Google Maps and save its latitude and longitude.
- Enter the place name, address, and a short description.
- Indicate whether a seat is available beside the socket.
- Indicate whether the outlet is currently available.
- Select one image with the Android photo picker and preview it before saving.
- Replace the existing location photo.
- View all locations created by the contributor in a RecyclerView.
- Open the details of an existing listing.
- Edit a listing and save its updated information.
- Delete a listing, its feedback, and its Firebase Storage photo after accepting a confirmation dialog.
- Receive a notification when a Finder submits feedback for one of the contributor's listings.
- Open the feedback list directly from the notification.
- View feedback submitted for the contributor's listings.
- Mark feedback as resolved or dismissed after reviewing it.

### 4.3 Outlet Finder features

- View charging locations as markers on a live Google Map.
- View available charging locations in a RecyclerView.
- Search by place name, address, or neighbourhood.
- Filter by seat availability and outlet availability.
- Open a location to view its complete information.
- View the location photo in the map information screen and location-details screen.
- Mark or unmark a location as a favourite. Favourites are saved to the user's account and appear on every device.
- Filter the location list to show favourites only.
- Submit quick feedback that an outlet is working or not working.
- Submit a detailed problem report for a removed outlet or incorrect information.
- Add an optional comment to feedback.

### 4.4 Combined outlet feedback design

Quick confirmations and detailed problem reports will be stored in a single `feedback` subcollection under each location. The interface will provide simple **Working** and **Not Working** buttons as well as a **Report a Problem** form. The feedback type will be one of:

- `WORKING`
- `NOT_WORKING`
- `OUTLET_REMOVED`
- `WRONG_INFORMATION`

This design avoids creating two collections with overlapping purposes while still demonstrating multiple input methods, status updates, and filtered queries.

### 4.5 Photo and notification design

Each location will support one photo. The Contributor selects an image using the Android photo picker, previews it, and then saves the location. The app first generates the location document ID, uploads the image to `locations/{locationId}/photo1.jpg`, and then writes the Firestore document with the photo's download URL. Replacing a photo overwrites the same Storage path, and deleting a location also deletes its photo.

Any authenticated user can view location photos. Only the authenticated user who created a location can upload, replace, or delete its photo. Storage rules will accept image MIME types only and limit each image to approximately 5 MB.

FreeCharge sends one kind of notification: **feedback submitted**. It goes only to the contributor who owns the location, because that person is the one who can act on it. A broadcast notification for every new location was considered and dropped, because most users would receive notifications about places that are not relevant to them.

FCM topics cannot target a single user, so each device registers its FCM token under the signed-in user:

1. After sign-in, and whenever FCM issues a new token (`onNewToken()`), the app saves the token to `users/{uid}/fcmTokens/{token}`.
2. Before signing out, the app deletes its token document so the next user of the device does not receive the previous user's notifications.
3. When a document is created in `locations/{locationId}/feedback`, a Cloud Function reads `locationOwnerUid` from the new feedback (already denormalized, so no extra read of the location is needed), loads that user's tokens, and sends a data message to each device. Feedback that the owner submits on their own location is skipped.
4. Tokens that FCM reports as no longer valid are deleted by the Cloud Function.
5. On the device, `FreeChargeMessagingService` displays the notification only if `locationOwnerUid` matches the current user. This is a safety net in case a token was not deleted at sign-out (for example, when signing out offline).
6. Tapping the notification opens the feedback management screen in Contributor Mode.

On Android 13 and later, the app requests the `POST_NOTIFICATIONS` runtime permission.

### 4.6 Search design

Search filters the locations already registered in FreeCharge by their text fields. It does not geocode arbitrary addresses.

Firestore does not support partial-match (SQL `LIKE`) queries. Because the expected number of locations is small, the app keeps all location documents in memory through a Firestore snapshot listener (served from the offline cache when offline) and performs search and filtering on the client:

- **Text search:** case-insensitive "contains" match on `placeName`, `address`, and `neighbourhood`. Both the query and the fields are converted with `toLowerCase(Locale.ROOT)` before comparison.
- **Filters:** `hasSeat`, `isAvailable`, and favourites only (using the IDs in `users/{uid}/favorites`).

```java
String q = query.trim().toLowerCase(Locale.ROOT);
List<ChargingLocation> filtered = new ArrayList<>();
for (ChargingLocation loc : allLocations) {
    if (contains(loc.getPlaceName(), q)
            || contains(loc.getAddress(), q)
            || contains(loc.getNeighbourhood(), q)) {
        filtered.add(loc);
    }
}

private static boolean contains(String field, String q) {
    return field != null && field.toLowerCase(Locale.ROOT).contains(q);
}
```

If the dataset grows, server-side search (Firestore full-text search or an external search service) can replace the client-side filter without changing the UI.

---

## 5. Main Activities and Fragments

### 5.1 Activities

- **MainActivity:** Hosts the navigation graph, toolbar, and fragments for the authenticated user.

### 5.2 Shared fragments

- **WelcomeFragment:** Allows a new user to open registration or an existing user to open login.
- **LoginFragment:** Signs the user in with Firebase Authentication.
- **RegisterFragment:** Creates a Firebase account with email and password.
- **ModeSelectionFragment:** Allows the authenticated user to switch between Finder Mode and Contributor Mode.

### 5.3 Contributor fragments

- **ContributorDashboardFragment:** Provides shortcuts to contributor features.
- **AddEditLocationFragment:** Adds or edits outlet data, map coordinates, and one previewed photo.
- **MapPickerFragment:** Allows a contributor to select an exact marker position on Google Maps.
- **MyLocationsFragment:** Displays and manages outlet locations in a RecyclerView.
- **ContributorLocationDetailFragment:** Shows a location with Edit and Delete actions.
- **FeedbackManagementFragment:** Allows a contributor to review and resolve outlet feedback. Also opened when the contributor taps a feedback notification.

### 5.4 Finder fragments

- **MapFragment:** Displays charging-location markers and photo information on Google Maps.
- **FindLocationsFragment:** Displays searchable and filterable locations in a RecyclerView.
- **LocationDetailFragment:** Shows the location photo, outlet details, favourite toggle, and Finder actions.
- **SubmitFeedbackFragment:** Allows a Finder to submit outlet feedback or report a problem.

### 5.5 BaseFragment and learning focus

All application fragments will extend the existing generic `BaseFragment<BindingT extends ViewBinding>`. It centralizes ViewBinding creation, NavController access, toolbar titles, Toast messages, loading indicators, and safe cleanup in `onDestroyView()`.

The project is intended not only to implement features but also to practise and explain useful Java and Android syntax:

- **Inheritance and abstract classes:** feature fragments inherit shared behaviour from `BaseFragment`.
- **Generics:** `BindingT extends ViewBinding` provides type-safe binding for different XML layouts.
- **final methods:** the final `onCreateView()` guarantees that common fragment setup always runs.
- **Abstract methods:** each child fragment implements `createBinding()` for its own generated binding class.
- **Lifecycle management:** the binding, toolbar, loading dialog, and Firestore listener registrations are released when the fragment view is destroyed.
- **Annotations:** `@NonNull`, `@Nullable`, and `@CallSuper` document and enforce safer method usage.
- **Method overloading:** `showToast(String)` and `showToast(@StringRes int)` demonstrate two ways to call the same behaviour.
- **Listeners and asynchronous callbacks:** Firebase, photo-picker, map, upload, and RecyclerView events use callback listeners.
- **Navigation:** child fragments use the shared NavController instead of repeating navigation setup.
- **Authentication guard:** a shared `requireLogin()` helper will check Firebase authentication before protected actions.
- **Activity Result API:** an `ActivityResultLauncher` will open the Android photo picker and return the selected image `Uri`.
- **Google Maps callbacks:** `OnMapReadyCallback`, marker-click listeners, and map-click listeners will demonstrate event-driven code.
- **Firebase Task listeners:** success, failure, and completion listeners will handle authentication, Firestore, and Storage operations.
- **Firestore snapshot listeners:** real-time listeners will update the map, lists, and favourites, and `SnapshotMetadata.isFromCache()` will show offline state.
- **RecyclerView pattern:** adapters, view holders, and item listeners will connect location data to list screens.
- **FCM service:** a `FirebaseMessagingService` subclass will demonstrate receiving data, checking the recipient, creating an Android notification, and saving refreshed tokens in `onNewToken()`.

For the report and presentation, the team will explain why each shared method or listener is used, when it runs in the Android lifecycle, and how errors are handled. This keeps the project focused on learning the implementation rather than only showing completed screens.

---

## 6. Preliminary Database Design (NoSQL)

### 6.1 Design principles

- **Cloud Firestore is the only database.** All shared and per-user data is stored in Firestore. No local SQL database is used.
- **Firestore offline persistence** (enabled by default on Android) caches documents the user has read, so the map, lists, details, and favourites work offline. Writes made offline are queued and sent when the connection returns.
- **Per-user data lives under the user.** Favourites are stored in `users/{uid}/favorites`, so they are private to the user and available on any device. Notification device tokens are stored in `users/{uid}/fcmTokens` for the same reason.
- **Design for queries, not tables.** Each collection is shaped around the screens that read it. Some fields are duplicated (denormalized) so that a screen can be served by a single query without joins.
- **No automatic cascading deletes.** Firestore does not delete related documents automatically. Each relationship has an explicit cleanup strategy (see 6.8).
- **Server timestamps.** `createdAt`, `updatedAt`, `submittedAt`, and `addedAt` use `FieldValue.serverTimestamp()` (Firestore `Timestamp`) rather than client-generated `long` values.

### 6.2 Collection structure

```
locations/{locationId}                      ← ChargingLocation document
└── feedback/{feedbackId}                   ← OutletFeedback documents (subcollection)

users/{uid}                                 ← no fields required (path container only)
├── favorites/{locationId}                  ← one document per favourite location
└── fcmTokens/{token}                       ← one document per signed-in device

Firebase Storage:
locations/{locationId}/photo1.jpg           ← one photo per location
```

```mermaid
flowchart TD
    subgraph Firestore
        L["locations/{locationId}"]
        F["locations/{locationId}/feedback/{feedbackId}"]
        FAV["users/{uid}/favorites/{locationId}"]
        TOK["users/{uid}/fcmTokens/{token}"]
        L --> F
    end
    subgraph Storage["Firebase Storage"]
        P["locations/{locationId}/photo1.jpg"]
    end
    L -. photoPath .-> P
    FAV -. document ID = locationId .-> L
    F -. locationOwnerUid .-> TOK
    A["Firebase Auth user (uid)"] -. createdByUid .-> L
    A -. submittedByUid .-> F
    A -. path .-> FAV
    A -. path .-> TOK
```

The Firebase Authentication user is referenced by `uid`. The `users/{uid}` document itself does not need to exist; it is only the parent path of the `favorites` and `fcmTokens` subcollections.

### 6.3 `locations/{locationId}`

| Field | Type | Required | Purpose |
|---|---|---|---|
| (document ID) | string | ✓ | Generated with `collection("locations").document()` before the photo upload |
| `createdByUid` | string | ✓ | Firebase UID of the owner. Cannot be changed after creation |
| `placeName` | string | ✓ | Display name |
| `address` | string | ✓ | Street address |
| `neighbourhood` | string | | Optional search/filter value |
| `latitude` | number | ✓ | Google Maps marker latitude |
| `longitude` | number | ✓ | Google Maps marker longitude |
| `description` | string | | Optional details |
| `hasSeat` | boolean | ✓ | True when a seat is available beside the socket |
| `isAvailable` | boolean | ✓ | Current listing status, set by the owner |
| `photoUrl` | string | | Firebase Storage download URL |
| `photoPath` | string | | Storage path used for replace/delete operations |
| `createdAt` | timestamp | ✓ | Server timestamp |
| `updatedAt` | timestamp | ✓ | Server timestamp |

Example document:

```json
{
  "createdByUid": "aB3xY9...",
  "placeName": "Douglas College Library",
  "address": "700 Royal Avenue",
  "neighbourhood": "New Westminster",
  "latitude": 49.2034,
  "longitude": -122.9126,
  "description": "Outlets near study tables on the second floor.",
  "hasSeat": true,
  "isAvailable": true,
  "photoUrl": "https://firebasestorage.googleapis.com/...",
  "photoPath": "locations/Xk29.../photo1.jpg",
  "createdAt": "<server timestamp>",
  "updatedAt": "<server timestamp>"
}
```

The location document has no favourite field. Favourites are personal and stored under each user.

### 6.4 `locations/{locationId}/feedback/{feedbackId}`

| Field | Type | Required | Purpose |
|---|---|---|---|
| (document ID) | string | ✓ | Auto-generated |
| `submittedByUid` | string | ✓ | Firebase UID of the Finder |
| `locationOwnerUid` | string | ✓ | Copy of the location's `createdByUid` (denormalized) for the contributor's feedback query |
| `locationName` | string | ✓ | Copy of `placeName` (denormalized) so the feedback list can be shown without reading each location |
| `feedbackType` | string | ✓ | `WORKING`, `NOT_WORKING`, `OUTLET_REMOVED`, or `WRONG_INFORMATION` |
| `comment` | string | | Optional for quick feedback; expected for detailed reports |
| `reviewStatus` | string | ✓ | `PENDING`, `RESOLVED`, or `DISMISSED` |
| `submittedAt` | timestamp | ✓ | Server timestamp |

The `locationId` field is not needed because it is the parent document ID.

Example document:

```json
{
  "submittedByUid": "Qw81Zt...",
  "locationOwnerUid": "aB3xY9...",
  "locationName": "Douglas College Library",
  "feedbackType": "NOT_WORKING",
  "comment": "Outlet by the window has no power.",
  "reviewStatus": "PENDING",
  "submittedAt": "<server timestamp>"
}
```

### 6.5 `users/{uid}/favorites/{locationId}`

| Field | Type | Required | Purpose |
|---|---|---|---|
| (document ID) | string | ✓ | The favourite location's `locationId`. Using it as the ID prevents duplicates and makes "is favourite?" a single lookup |
| `addedAt` | timestamp | ✓ | Server timestamp |

Example document (`users/aB3xY9.../favorites/Xk29...`):

```json
{
  "addedAt": "<server timestamp>"
}
```

The app keeps a snapshot listener on `users/{uid}/favorites` and holds the favourite IDs as a `Set<String>`. The favourite star in the list and details screens, and the "favourites only" filter, read from this set.

### 6.6 `users/{uid}/fcmTokens/{token}`

| Field | Type | Required | Purpose |
|---|---|---|---|
| (document ID) | string | ✓ | The device's FCM registration token. Using it as the ID prevents duplicate entries for the same device |
| `updatedAt` | timestamp | ✓ | Server timestamp, refreshed whenever the token is saved |

Example document (`users/aB3xY9.../fcmTokens/dX7k...:APA91b...`):

```json
{
  "updatedAt": "<server timestamp>"
}
```

A user who signs in on two devices has two token documents, so both devices receive the notification. The Cloud Function reads this subcollection with the Admin SDK; the app only writes and deletes its own device's token.

### 6.7 Queries by screen

| Screen | Query | Index |
|---|---|---|
| MapFragment, FindLocationsFragment | Snapshot listener on `locations` (all documents); search and filters applied on the client | None |
| FindLocationsFragment, LocationDetailFragment (favourites) | Snapshot listener on `users/{uid}/favorites` | None |
| MyLocationsFragment | `locations` where `createdByUid == currentUid`, ordered by `createdAt` desc | Composite: `createdByUid` ASC, `createdAt` DESC |
| LocationDetailFragment | Get `locations/{locationId}` | None |
| FeedbackManagementFragment | Collection-group `feedback` where `locationOwnerUid == currentUid` and `reviewStatus == "PENDING"`, ordered by `submittedAt` desc | Collection-group composite: `locationOwnerUid` ASC, `reviewStatus` ASC, `submittedAt` DESC |
| MyLocationsFragment ("N pending reports") | Same collection-group query as above, grouped by parent location ID on the client | Same as above |
| Cloud Function (feedback notification) | Get all documents in `users/{locationOwnerUid}/fcmTokens` | None |

### 6.8 Write operations and cleanup

| Operation | Steps |
|---|---|
| Add location | Generate document ID → upload photo to `locations/{id}/photo1.jpg` → write location document. If the Firestore write fails, delete the uploaded photo. |
| Edit location | Update changed fields and `updatedAt`. `createdByUid` is never sent. |
| Replace photo | Upload to the same path → update `photoUrl` and `updatedAt`. |
| Delete location | Delete all documents in `feedback` with a `WriteBatch` → delete the location document → delete the Storage photo. |
| Submit feedback | Add a document to `locations/{id}/feedback` with `locationOwnerUid` and `locationName` copied from the location. The Cloud Function then notifies the owner. |
| Review feedback | Update `reviewStatus` (location owner only). |
| Add favourite | Set `users/{uid}/favorites/{locationId}` with `addedAt`. |
| Remove favourite | Delete `users/{uid}/favorites/{locationId}`. |
| Register token | After sign-in and in `onNewToken()`: set `users/{uid}/fcmTokens/{token}` with `updatedAt`. |
| Sign out | Delete `users/{uid}/fcmTokens/{token}` for this device → `FirebaseAuth.signOut()`. If the delete fails, sign out anyway; the recipient check in `FreeChargeMessagingService` hides other users' notifications. |
| Invalid token cleanup | The Cloud Function deletes token documents that FCM reports as unregistered or invalid. |

**Cleanup of deleted locations in favourites.** When a location is deleted, the owner cannot delete other users' favourites because each user's favourites are private. Instead, each user's app cleans up its own stale favourites:

1. When building the favourites list, the app compares the favourite IDs with the locations received from the `locations` snapshot listener.
2. A favourite whose location does not exist is not displayed.
3. If the `locations` snapshot came from the server (`isFromCache() == false`), the app deletes that favourite document. Deletion is skipped for cache-only snapshots, because the offline cache may not contain every location.

```java
for (String favId : favoriteIds) {
    ChargingLocation loc = locationMap.get(favId);
    if (loc != null) {
        result.add(loc);
    } else if (!locationsSnapshotFromCache) {
        favoriteRepository.remove(favId);  // the user's own data, allowed by the rules
    }
}
```

### 6.9 Security Rules summary

**Firestore (`firestore.rules`)**

| Path | Read | Create | Update | Delete |
|---|---|---|---|---|
| `locations/{id}` | Authenticated users | Authenticated; `createdByUid == request.auth.uid`; required fields valid | Owner only; `createdByUid` unchanged | Owner only |
| `locations/{id}/feedback/{fid}` | Authenticated users | Authenticated; `submittedByUid == request.auth.uid`; `locationOwnerUid` matches the parent's `createdByUid`; `reviewStatus == "PENDING"` | Location owner only; only `reviewStatus` may change | Location owner only (used when deleting the location) |
| `users/{uid}/favorites/{locationId}` | `request.auth.uid == uid` | `request.auth.uid == uid` | `request.auth.uid == uid` | `request.auth.uid == uid` |
| `users/{uid}/fcmTokens/{token}` | `request.auth.uid == uid` | `request.auth.uid == uid` | `request.auth.uid == uid` | `request.auth.uid == uid` |

The Cloud Function uses the Admin SDK, which is not subject to Security Rules, so it can read any user's tokens without opening them to other clients.

**Storage (`storage.rules`)**

| Path | Read | Write / Delete |
|---|---|---|
| `locations/{locationId}/photo1.jpg` | Authenticated users | Image MIME type, under ~5 MB, and the requester is the location owner. On create, the location document does not exist yet, so the rule checks ownership through Firestore when the document exists and allows authenticated users to upload when it does not. |

### 6.10 External services

- **Firebase Authentication:** registers users, signs them in, and provides the current UID.
- **Cloud Firestore:** stores `locations`, their `feedback` subcollections, and each user's `favorites` and `fcmTokens`, with offline persistence enabled (default on Android).
- **Firebase Storage:** stores one image at `locations/{locationId}/photo1.jpg`.
- **Firebase Cloud Messaging:** delivers the feedback notification to each of the location owner's registered devices (by token, not by topic).
- **Cloud Function:** runs when `locations/{locationId}/feedback/{feedbackId}` is created, reads the owner's tokens, sends the FCM message, and removes invalid tokens.
- **Google Maps SDK for Android:** displays markers and lets contributors pick a position. Only basic dynamic maps are used.

### 6.11 Pricing and cost control

- Cloud Storage for Firebase and Cloud Functions require the **Blaze (pay-as-you-go)** plan. Expected usage for this project is within the no-cost quotas.
- Basic Google Maps on Android (Maps SDK for Android without a Map ID) is billed at no charge. The project uses the same Google Cloud project and billing account as Firebase.
- Features that would add cost are not used: Map IDs (cloud-based map styling), Street View, Places API, Geocoding API, and Directions API.

Cost-control measures:

1. **API key restrictions:** the Maps API key is restricted to Android apps (package name plus both team members' debug SHA-1 fingerprints) and to the Maps SDK for Android API only.
2. **Unused APIs disabled:** APIs enabled automatically during setup (for example Places, Geocoding, Directions) are disabled in the Cloud Console.
3. **No keys in Git:** the API key is stored in `local.properties` and loaded with the Secrets Gradle Plugin. `local.properties` is excluded by `.gitignore`.
4. **Budget alert:** a low budget alert (for example USD 1) is set on the billing account. It only sends notifications and does not stop services, so the measures above are the primary protection.
5. **Listener hygiene:** Firestore listeners are removed in `onDestroyView()` to avoid repeated reads.

---

## 7. Data Structure Diagram

```mermaid
erDiagram
    AUTH_USER ||--o{ LOCATION : "creates (createdByUid)"
    AUTH_USER ||--o{ FEEDBACK : "submits (submittedByUid)"
    AUTH_USER ||--o{ FAVORITE : "owns (users/{uid})"
    AUTH_USER ||--o{ FCM_TOKEN : "registers (users/{uid})"
    LOCATION ||--o{ FEEDBACK : "subcollection"
    LOCATION ||--o{ FAVORITE : "referenced by ID"

    AUTH_USER {
        string uid "Firebase Auth"
        string email
    }
    LOCATION {
        string id "locations/{id}"
        string createdByUid
        string placeName
        string address
        string neighbourhood
        number latitude
        number longitude
        string description
        boolean hasSeat
        boolean isAvailable
        string photoUrl
        string photoPath
        timestamp createdAt
        timestamp updatedAt
    }
    FEEDBACK {
        string id "locations/{id}/feedback/{fid}"
        string submittedByUid
        string locationOwnerUid "denormalized"
        string locationName "denormalized"
        string feedbackType
        string comment
        string reviewStatus
        timestamp submittedAt
    }
    FAVORITE {
        string id "users/{uid}/favorites/{locationId}"
        timestamp addedAt
    }
    FCM_TOKEN {
        string id "users/{uid}/fcmTokens/{token}"
        timestamp updatedAt
    }
```

This diagram shows logical relationships. In Firestore, feedback is physically nested under its location, and favourites and FCM tokens are nested under the user. References between documents are not enforced by the database, so deleted locations are cleaned up as described in 6.8.

---

## 8. Use Case Diagram

```mermaid
flowchart LR
    U["Authenticated User"]
    C["Contributor Mode"]
    F["Finder Mode"]

    subgraph App["FreeCharge Application"]
        UC1(("Register / Sign in"))
        UC2(("Switch mode"))
        UC3(("Add outlet location"))
        UC4(("Select map position"))
        UC5(("Upload / replace photo"))
        UC6(("Edit / delete own location"))
        UC7(("Review outlet feedback"))
        UC8(("View map markers"))
        UC9(("Search and filter locations"))
        UC10(("View location details"))
        UC11(("Submit outlet feedback"))
        UC12(("Mark favourite"))
        UC13(("Receive feedback notification"))
    end

    U --> UC1
    U --> UC2
    U --> C
    U --> F
    C --> UC3
    C --> UC4
    C --> UC5
    C --> UC6
    C --> UC7
    C --> UC13
    F --> UC8
    F --> UC9
    F --> UC10
    F --> UC11
    F --> UC12
    UC11 -. triggers .-> UC13
```

---

## 9. Sequence Diagrams

### 9.1 Sequence diagram 1: Contributor adds an outlet location

```mermaid
sequenceDiagram
    actor Contributor
    participant App as FreeCharge App
    participant Storage as Firebase Storage
    participant DB as Cloud Firestore

    Contributor->>App: Open Add Location
    App-->>Contributor: Display form, map, and photo picker
    Contributor->>App: Select marker, preview photo, and save
    App->>App: Generate location document ID
    App->>Storage: Upload locations/{id}/photo1.jpg
    Storage-->>App: Download URL
    App->>DB: Write locations/{id}
    DB-->>App: Location saved
    App-->>Contributor: Show success message
```

### 9.2 Sequence diagram 2: Contributor receives a feedback notification

```mermaid
sequenceDiagram
    actor Finder
    participant FApp as Finder's App
    participant DB as Cloud Firestore
    participant Fn as Cloud Function
    participant FCM as Firebase Cloud Messaging
    participant CApp as Contributor's App
    actor Contributor

    Finder->>FApp: Tap Working / Not Working / Report a Problem
    FApp->>DB: Add locations/{id}/feedback/{fid} (locationOwnerUid, locationName, PENDING)
    DB->>Fn: onCreate locations/{id}/feedback/{fid}
    Fn->>Fn: Skip if submittedByUid == locationOwnerUid
    Fn->>DB: Get users/{locationOwnerUid}/fcmTokens
    DB-->>Fn: Device tokens
    Fn->>FCM: Send data message to each token
    FCM-->>CApp: Data message (locationId, feedbackId, locationOwnerUid, locationName, feedbackType)
    CApp->>CApp: Show only if locationOwnerUid == current user
    CApp-->>Contributor: Display notification
    Contributor->>CApp: Tap notification
    CApp->>DB: Collection-group query on pending feedback
    DB-->>CApp: Pending feedback list
    CApp-->>Contributor: Display FeedbackManagementFragment
```

---

## 10. Initial Wireframes and Screen Designs

### 10.1 Authentication and mode selection

```
┌──────────────────────────────┐
│ FreeCharge                   │
│                              │
│ Email    [________________]  │
│ Password [________________]  │
│ [ LOGIN ]      [ REGISTER ]  │
│                              │
│ After authentication:        │
│                              │
│ [ FINDER MODE ]              │
│ [ CONTRIBUTOR MODE ]         │
└──────────────────────────────┘
```

### 10.2 Finder map and location list

```
┌──────────────────────────────┐
│ FreeCharge                 ☰ │
│ [ Search name/address... 🔍] │
│                              │
│ Seat: [Any ▼] Available:[All ▼]
│ [ ] Show favourites only     │
│                              │
│ ┌──────────────────────────┐ │
│ │       GOOGLE MAP         │ │
│ │   📍        📍           │ │
│ │        📍                │ │
│ └──────────────────────────┘ │
│ [ MAP ]  [ LIST ]            │
│                              │
│ ┌──────────────────────────┐ │
│ │ Douglas College Library  │ │
│ │ New Westminster          │ │
│ │ Free socket • Seat: Yes  │ │
│ │ Available now         ☆  │ │
│ └──────────────────────────┘ │
│ Finder           Switch Mode │
└──────────────────────────────┘
```

### 10.3 Location details and feedback

```
┌──────────────────────────────┐
│ ‹ Location Details           │
│                              │
│ ┌──────────────────────────┐ │
│ │     LOCATION PHOTO       │ │
│ └──────────────────────────┘ │
│                              │
│ Douglas College Library    ☆ │
│ 700 Royal Avenue             │
│                              │
│ Seat beside socket: Yes      │
│ Status: Available            │
│                              │
│ Outlets near study tables on │
│ the second floor.            │
│                              │
│ Was the outlet working?      │
│ [ ✓ WORKING ] [ ✕ NOT WORKING]
│                              │
│ [ REPORT A PROBLEM ]         │
└──────────────────────────────┘
```

### 10.4 Contributor location management

```
┌──────────────────────────────┐
│ My Outlet Locations          │
│                              │
│ [ + ADD NEW LOCATION ]       │
│                              │
│ ┌──────────────────────────┐ │
│ │ Douglas College Library  │ │
│ │ Available                │ │
│ │ 2 pending reports        │ │
│ │ [EDIT] [DELETE] [REPORTS]│ │
│ └──────────────────────────┘ │
│                              │
│ ┌──────────────────────────┐ │
│ │ Community Centre Lobby   │ │
│ │ Temporarily unavailable  │ │
│ │ No pending reports       │ │
│ │ [EDIT] [DELETE] [REPORTS]│ │
│ └──────────────────────────┘ │
│                              │
│ Dashboard  Locations   Mode  │
└──────────────────────────────┘
```

### 10.5 Add or edit location form

```
┌──────────────────────────────┐
│ ‹ Add Charging Location      │
│                              │
│ Place name*                  │
│ [________________________]   │
│ Address*                     │
│ [________________________]   │
│ Neighbourhood                │
│ [________________________]   │
│ Seat available?   [ Yes ▼]   │
│ Description                  │
│ [________________________]   │
│ [________________________]   │
│                              │
│ Map position*                │
│ [ SELECT ON MAP ]            │
│                              │
│ Location photo               │
│ ┌──────────────────────────┐ │
│ │      PHOTO PREVIEW       │ │
│ └──────────────────────────┘ │
│ [SELECT PHOTO]  [REPLACE]    │
│ Maximum image size: 5 MB     │
│                              │
│ Available now        [ ON ]  │
│ [ SAVE ]                     │
└──────────────────────────────┘
```

---

## 11. Team Members and Assigned Responsibilities

Work is divided **by feature**. Each member owns a feature end to end, from the screen to the repository and the related security rules. Files that every feature depends on are owned by both members.

- **Akito Nakajima:** creating and managing locations (Contributor), photos, and notifications.
- **Alex Kim:** authentication, mode selection, finding and using locations (Finder), favourites, and feedback.

### 11.1 Shared (both members)

| Module or file | Working agreement |
|---|---|
| `MainActivity.java`, `res/layout/activity_main.xml` | Built together in week 1. Later changes go through small PRs reviewed by the other member. |
| `ui/BaseFragment.java` | Built together in week 1. Shared helpers are added only by agreement. |
| `res/navigation/nav_graph.xml` | Each member adds and maintains the destinations and actions for their own screens. |
| `res/values/strings.xml`, `colors.xml`, `dimens.xml`, `themes.xml` | Divided into feature sections with comments (for example `<!-- Auth -->`, `<!-- Contributor -->`). Each member adds new entries at the end of their own section. |
| `AndroidManifest.xml`, `build.gradle` files | Changes are announced to the other member immediately and merged quickly. |
| `model/ChargingLocation.java`, `model/OutletFeedback.java` | Field names follow section 6 and are finalized together in week 1. Later changes require agreement through a PR. |
| `firestore.rules`, `firestore.indexes.json` | Each member writes the rules and indexes for the collections their features use. |
| Google Cloud setup (Maps API key restrictions, budget alert, disabled APIs) | Set up together. Each member adds their own debug SHA-1 to the key restriction and stores the key in their own `local.properties`. |
| Proposal, design documents, and final report structure | Shared. Each member writes the sections for their own features. |

### 11.2 Akito Nakajima — Contributor locations, photos, and notifications

#### Contributor screens and location management

| Module or file | Responsibility |
|---|---|
| `ui/contributor/ContributorDashboardFragment.java` | Provide shortcuts to contributor features. |
| `ui/contributor/MyLocationsFragment.java` and `MyLocationsAdapter.java` | List the contributor's locations with Edit, Delete, and Reports actions and the pending-report count. |
| `ui/contributor/ContributorLocationDetailFragment.java` | Show a location with Edit and Delete actions. |
| `ui/contributor/AddEditLocationFragment.java` and `fragment_add_edit_location.xml` | Implement the full add/edit form: validation, map position, photo preview, and saving. |
| `ui/map/MapPickerFragment.java` and `fragment_map_picker.xml` | Allow contributors to select latitude and longitude on Google Maps. |
| `data/firebase/LocationRepository.java` | Location CRUD, the `locations` snapshot listener used by Finder screens, the contributor's own-locations query, and deleting feedback and the photo with a location. |

#### Photo feature

| Module or file | Responsibility |
|---|---|
| `data/firebase/PhotoStorageRepository.java` | Upload, replace, and delete `locations/{locationId}/photo1.jpg`, then return its download URL. |
| `util/PhotoValidator.java` | Accept image MIME types only and reject files larger than approximately 5 MB. |
| `util/PhotoLoader.java` | Load a `photoUrl` into an ImageView. Also used by Alex's map and details screens. |
| `storage.rules` | Permit authenticated reads and allow only the location owner to upload, replace, or delete a valid image. |

#### Notification feature

| Module or file | Responsibility |
|---|---|
| `notification/FreeChargeMessagingService.java` | Receive Firebase Cloud Messaging data, show the notification only when `locationOwnerUid` is the current user, and save refreshed tokens in `onNewToken()`. |
| `notification/NotificationHelper.java` | Create the `feedback` notification channel, build notifications, open `FeedbackManagementFragment` on tap, and request the notification permission. |
| `data/firebase/FcmTokenRepository.java` | Save the device token to `users/{uid}/fcmTokens/{token}` and delete it before sign-out. |
| `functions/index.js` | Trigger when a feedback document is created, read the owner's tokens, send the FCM message, and delete invalid tokens. |

#### Akito testing and documentation

- Test location add/edit/delete, ownership restrictions on edit and delete, map position selection, photo selection, preview, size/type rejection, replacement, deletion, cleanup when a save fails, notification permission, foreground/background notification handling, notification-click navigation, token registration and removal on sign-in and sign-out, no notification for an owner's own feedback, no notification for another user signed in on the same device, and delivery to two devices signed in as the same contributor.
- Explain Activity Result callbacks, the location save sequence, Firebase Storage tasks, `WriteBatch` deletion, Cloud Functions triggers, FCM token targeting versus topics, and `FirebaseMessagingService` in the report and presentation.

### 11.3 Alex Kim — Authentication, mode selection, Finder, favourites, and feedback

Status checked against the current working tree on 2026-11-19. Stages 1–5 are implemented in source: live Finder reads, persisted favourites, the Finder map, photos, and live feedback integration. **Implemented** means present in source, not verified at runtime. `firestore.rules` and `firestore.indexes.json` are present; deployed rules, indexes, and data were not inspected or changed. Android Studio and Firebase testing remain outstanding. These local files are not automatically published by an Android build or Git push.

#### Firebase Authentication and mode selection

| Module or file | Responsibility | Work done |
|---|---|---|
| `ui/auth/WelcomeFragment.java` | Provide navigation to registration and login. | Implemented: login/register navigation and automatic navigation for signed-in users. |
| `ui/ModeSelectionFragment.java` and `fragment_mode_selection.xml` | Implement switching between Finder Mode and Contributor Mode. | Implemented in code: Finder and Contributor navigation and sign-out; Finder opens the live Firestore list with access to the map. Notification token lifecycle integration remains pending with Akito. |
| `ui/auth/LoginFragment.java` and `fragment_login.xml` | Sign users in with Firebase email/password authentication. | Implemented: email/password validation, Firebase sign-in, loading/error feedback, and navigation. |
| `ui/auth/RegisterFragment.java` and `fragment_register.xml` | Create Firebase accounts and validate registration input. | Implemented: email, password length, and confirmation validation; Firebase registration and navigation. |
| `data/firebase/AuthRepository.java` | Wrap sign-in, registration, sign-out, current-user, and UID operations. | Implemented: registration, sign-in, sign-out, current-user, and UID wrappers. Calls to Akito's `FcmTokenRepository` after authentication and before sign-out remain pending; that repository is absent in this working tree. |

#### Finder screens, search, and favourites

| Module or file | Responsibility | Work done |
|---|---|---|
| `ui/map/MapFragment.java` and `fragment_map.xml` | Display locations as Google Map markers and open marker information. | Implemented in code: live Firestore markers, search and combined filters, persisted-favourites filtering, map/list switching with shared filter state, camera and selection restoration, marker photo panel, details navigation, loading/error/empty states, and listener/photo cleanup. Runtime verification remains. |
| `ui/finder/FindLocationsFragment.java` and `LocationAdapter.java` | Implement the Finder list, map/list switching, and the favourite star. | Implemented in code: live Firestore RecyclerView, search and combined filters, persisted favourite stars, loading/error/empty states, details navigation, map/list switching with shared filters, and listener cleanup. Runtime verification remains. |
| `util/LocationFilter.java` | Client-side text search and seat, availability, and favourites filters (section 4.6). | Implemented: case-insensitive contains search across name, address, and neighbourhood using Locale.ROOT; combined seat, availability, and favourites filters; null optional fields and blank queries supported. Runtime verification remains. |
| `ui/finder/LocationDetailFragment.java` | Display location information, the favourite toggle, and feedback actions. | Implemented in code: location document read, loading/error/missing states, persisted favourite toggle, photo with unavailable placeholder, photo/listener cleanup, and Working/Not Working/Report navigation with locationId and feedback-type preselection. Runtime verification remains. |
| `data/firebase/FavoriteRepository.java` | Add and remove favourites, listen to `users/{uid}/favorites`, and remove stale favourites (section 6.8). | Implemented in code: per-user add/remove, server-timestamp addedAt, metadata-aware snapshot listener, and stale-favourite cleanup. Missing locations are hidden; cleanup requires server-backed locations and favourites snapshots with no pending writes. Cross-device and offline verification remain. |

#### Feedback (submission and management)

| Module or file | Responsibility | Work done |
|---|---|---|
| `ui/feedback/SubmitFeedbackFragment.java` | Create availability feedback and problem reports. | Implemented in code: all four types, optional comments, locationId validation, live Firebase submission, loading/error feedback, and feedback-type preselection from details. Removed the sample-only success path and navigation flag. Successful submissions still require confirmation on a running app against Firebase. |
| `ui/feedback/FeedbackManagementFragment.java` | Show pending feedback for the contributor's locations and update review status. | Implemented in code: pending list, resolve/dismiss actions, error handling, and listener cleanup; rules and index definitions are present locally; Firebase activation and runtime verification remain. |
| `data/firebase/FeedbackRepository.java` | Create feedback with denormalized fields, run the collection-group query, and update review status. | Implemented in code: parent-location read, denormalized owner/name, PENDING, server timestamp, pending collection-group query, and status-only updates; rules and index definitions are present locally; Firebase activation and runtime verification remain. |

Location-read dependency: `data/firebase/LocationRepository.java` provides `observeAllLocations()`, `getLocation(locationId)`, and `observeMyLocations(ownerUid)`, including cache/server metadata changes for the all-locations listener. Finder map/list use `observeAllLocations()`; Finder details uses `getLocation(locationId)`. Photo display uses Akito's existing `PhotoLoader` without modifying it. Location writes, photo storage, and notification implementation remain with Akito.

#### Stage 5 feedback handoff to Akito

- Live path: Finder list/map → location details → Working / Not Working / Report a Problem → Submit → `locations/{locationId}/feedback/{feedbackId}`. Success is shown only after the Firebase write succeeds.
- The existing `FeedbackRepository` contract is unchanged: `submittedByUid`, `locationOwnerUid`, `locationName`, `feedbackType`, optional `comment`, `reviewStatus = PENDING`, and server `submittedAt`. There is no `locationId` field in the document; it comes from the parent path.
- `firestore.indexes.json` defines the pending-feedback collection-group index and the existing contributor locations index, matching section 6 and AGENTS.md. These must be created in Firebase by a developer; no backend deployment was performed.
- Developer acceptance test: sign in as a Finder different from the location owner, submit each feedback type on an existing location, and confirm the document and fields in Firestore. Sign in as the owner and verify pending review plus resolve/dismiss. Verify a different user cannot update review status and that missing/deleted locations or rejected writes do not show a success message.
- Akito can integrate his Cloud Function against these documents now. Notification delivery is not claimed complete: FCM token registration/removal, service, Cloud Function, and delivery tests remain with Akito, with Alex coordinating AuthRepository hooks.

#### Alex testing and documentation

- Outstanding runtime tests: authentication, mode switching, Finder map/list consistency and filter state, search, rotation/back navigation, photo URLs (valid/missing/broken), offline behaviour, favourites across two devices and accounts, server-only stale-favourite cleanup, feedback submission, and feedback review permissions.
- Source validation: XML parsing, resource/binding/navigation-reference checks, index JSON inspection, and `git diff --check`. No Gradle build, emulator run, or Firebase deployment was performed by the agent.
- Explain Firebase Authentication, UID relationships, Firestore snapshot listeners and offline persistence, denormalization, collection-group queries, Maps callbacks, and Security Rules in the report and presentation.


### 11.4 Interfaces agreed in week 1

These boundaries are fixed early so both members can work in parallel:

- **Firestore field names and paths:** as defined in section 6.
- **`LocationRepository` API:** method names for observing all locations, getting one location, and the contributor's own locations (owned by Akito, consumed by Alex).
- **Navigation argument:** screens that show a location receive `locationId` (a String). Feedback notifications open `FeedbackManagementFragment`; the payload also carries `locationId` under the same name.
- **Sign-in and sign-out hooks:** `AuthRepository` (Alex) calls `FcmTokenRepository` (Akito) to save the token after sign-in and to delete it before `FirebaseAuth.signOut()`.
- **Feedback trigger:** the Cloud Function (Akito) reads `submittedByUid`, `locationOwnerUid`, `locationName`, and `feedbackType` from feedback documents written by `FeedbackRepository` (Alex). These field names must not change without agreement.
- **Separate adapters:** the Finder list (`LocationAdapter`, Alex) and the contributor list (`MyLocationsAdapter`, Akito) are separate classes to avoid conflicts.
- **Test data:** the test contributor account `example@example.com` (password `example1`) owns 20 synthetic Firestore locations near Douglas College’s New Westminster campus. Search for `[TEST] Douglas College` in Finder Mode to find them.

### 11.5 Collaboration rules

- Branches follow the agreed main/dev/feature workflow.
- Feature branches are kept short. Dev is merged into feature branches frequently, and PRs are kept small.
- Every PR is reviewed by the other member, especially changes to shared files.
