## 8.1 Database Setup and Offline Persistence

With instructor approval, FreeCharge uses Firebase Cloud Firestore in place of SQLite. Firestore stores charging locations, feedback, favourites, and notification tokens. Firebase Authentication provides the user IDs used for ownership and access control, while Cloud Storage stores location photos.

The Android app applies the Google Services Gradle plugin, which reads `app/google-services.json` to connect the app to its Firebase project. The Firebase Bill of Materials manages compatible versions of the Firebase SDKs. Repository classes access Firestore through `FirebaseFirestore.getInstance()`. [Firebase Android setup](https://firebase.google.com/docs/android/setup)

Firestore enables persistent caching by default on Android. When connectivity is unavailable, the app can display previously cached documents, and Firestore queues local writes for synchronization when the device reconnects. Cached query results may be incomplete, so FreeCharge only deletes stale favourites when both the locations and favourites snapshots come from the server and neither has pending writes. Photo uploads require a connection to Cloud Storage. [Firestore offline persistence](https://firebase.google.com/docs/firestore/manage-data/enable-offline)

## 8.2 Create Operations

In Add Location, `AddEditLocationFragment` validates the form and generates a Firestore document ID. If the contributor selects a photo, the app uploads it using that ID and records its download URL and Storage path on the location model. The repository then writes the document to `locations/{locationId}`. The model leaves `createdAt` and `updatedAt` unset so its `@ServerTimestamp` annotations let Firestore supply both values.

The following excerpt from `LocationRepository` shows how the app allocates the ID and saves the completed model.

```java
public String newLocationId() {
    return locations.document().getId();
}

public Task<Void> createLocation(@NonNull String locationId,
                                 @NonNull ChargingLocation location) {
    return locations.document(locationId).set(location);
}
```

Creating feedback involves reading the parent location first and copying its owner UID and place name into a new feedback document. The repository sets the initial `reviewStatus` to `PENDING` and uses a server timestamp for `submittedAt`. Adding a favourite creates a document under `users/{uid}/favorites` whose ID is the location ID and whose `addedAt` value is a server timestamp.

## 8.3 Read Operations

The Finder list and map use a snapshot listener on `locations`, so their results refresh as Firestore data changes. The app searches the location name, address, and neighbourhood and applies filters on the device. My Locations uses a query scoped to the signed-in contributor and sorts results by creation time, newest first. Detail screens use a one-time read by document ID. Screens remove their snapshot listeners in `onDestroyView()`.

The following excerpt from `LocationRepository` shows the contributor query.

```java
public ListenerRegistration observeMyLocations(
        @NonNull String ownerUid,
        @NonNull EventListener<QuerySnapshot> listener) {
    return locations
            .whereEqualTo(ChargingLocation.FIELD_CREATED_BY_UID, ownerUid)
            .orderBy(ChargingLocation.FIELD_CREATED_AT, Query.Direction.DESCENDING)
            .addSnapshotListener(listener);
}
```

Feedback Management uses a collection-group query to find pending feedback across the contributor’s locations. It filters by `locationOwnerUid` and `reviewStatus` and sorts by `submittedAt` in descending order. The composite indexes for this query and the My Locations query are defined in `firestore.indexes.json`.

## 8.4 Update Operations

When a contributor edits a location, `LocationRepository.updateLocation()` sends a map of editable fields and sets `updatedAt` using the server time. The update preserves the original `createdByUid` and `createdAt`. If a new photo was uploaded, the update also saves its URL and Storage path. In Feedback Management, resolving or dismissing a submission updates only `reviewStatus`, which removes it from the pending list.

The following excerpt from `LocationRepository.updateLocation()` shows how the field map is written.

```java
updates.put(ChargingLocation.FIELD_UPDATED_AT, FieldValue.serverTimestamp());

if (location.hasPhoto()) {
    updates.put(ChargingLocation.FIELD_PHOTO_URL, location.getPhotoUrl());
    updates.put(ChargingLocation.FIELD_PHOTO_PATH, location.getPhotoPath());
}

return locations.document(locationId).update(updates);
```

## 8.5 Delete Operations

Deleting a location requires an explicit read of its feedback subcollection because deleting a Firestore parent document does not cascade to its subcollections. The repository puts the location document and the feedback documents it retrieved into a single atomic batch. After the batch succeeds, the repository attempts to delete the photo from Cloud Storage. If photo cleanup fails, the location remains deleted and the file can remain in Storage. Removing a favourite deletes only the signed-in user’s favourite document.

The following excerpt from `LocationRepository` shows the batch operation.

```java
private Task<Void> deleteLocationAndFeedback(
        @NonNull DocumentReference locationRef,
        @NonNull QuerySnapshot feedback) {
    WriteBatch batch = locations.getFirestore().batch();
    for (DocumentSnapshot doc : feedback.getDocuments()) {
        batch.delete(doc.getReference());
    }
    batch.delete(locationRef);
    return batch.commit();
}
```

## 8.6 Photo Storage

Each location supports one optional image. Cloud Storage holds the file at `locations/{locationId}/photo1.jpg`, and the Firestore document stores its `photoUrl` and `photoPath`. `PhotoStorageRepository.uploadPhoto()` uploads the selected file with its MIME type and retrieves a download URL for display.

When a contributor replaces a photo, the app uploads the replacement to the same path and then updates the Firestore document. If the app uploads a photo for a new location but the document write fails, it attempts to delete the uploaded file.

## 8.7 Security Rules

- **Locations.** Signed-in users can read locations. A user can create a location under their own UID, and only the owner can update or delete it. The rules validate required fields, coordinate ranges, and timestamps. They also preserve the original owner UID and creation timestamp on updates.
- **Feedback.** Signed-in users can read feedback. On creation, the submitting UID must match the authenticated user, the copied owner UID and location name must match the parent location, and the initial status must be `PENDING`. Only the location owner can update or delete feedback, and updates are restricted to the `reviewStatus` field.
- **Favourites and notification tokens.** Users can access only the documents under their own UID. The rules require server timestamps when these documents are written.
- **Photos.** The project’s documented Storage policy calls for signed-in reads, owner-controlled replacements and deletions, and uploads restricted to image MIME types under approximately 5 MB. It also allows an authenticated first upload before the location document exists. The repository contains the Firestore rules, but the deployed Storage policy could not be verified from the checked-in files.

## 8.8 CRUD Summary

| Operation | Collection | Repository method | Screen |
|---|---|---|---|
| Create location | `locations` | `LocationRepository.createLocation()` | Add Location |
| Submit feedback | `locations/{locationId}/feedback` | `FeedbackRepository.submitFeedback()` | Submit Feedback |
| Add favourite | `users/{uid}/favorites` | `FavoriteRepository.addFavorite()` | Find Locations, Finder Location Detail |
| Read all locations | `locations` | `LocationRepository.observeAllLocations()` | Find Locations, Map |
| Read one location | `locations` | `LocationRepository.getLocation()` | Location Detail, Edit Location |
| Read contributor locations | `locations` | `LocationRepository.observeMyLocations()` | My Locations |
| Read favourites | `users/{uid}/favorites` | `FavoriteRepository.observeFavorites()` | Find Locations, Finder Location Detail, Map |
| Read pending feedback | `feedback` collection group | `FeedbackRepository.observePendingFeedback()` | Feedback Management, Contributor Dashboard |
| Update location | `locations` | `LocationRepository.updateLocation()` | Edit Location |
| Update feedback status | `locations/{locationId}/feedback` | `FeedbackRepository.updateReviewStatus()` | Feedback Management |
| Delete location and its feedback | `locations` and `locations/{locationId}/feedback` | `LocationRepository.deleteLocation()` | My Locations, Contributor Location Detail |
| Remove favourite | `users/{uid}/favorites` | `FavoriteRepository.removeFavorite()` | Find Locations, Finder Location Detail |
