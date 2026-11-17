package com.example.f26_csis4175_002_g1_freecharge.data.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

/**
 * Location reads and writes shared by Finder and Contributor screens.
 * Callers must require login and handle Task failures and listener errors.
 */
public class LocationRepository {
    private final CollectionReference locations = FirebaseFirestore.getInstance()
            .collection(ChargingLocation.COLLECTION);

    /**
     * Observes all locations for client-side search and filtering.
     * Includes metadata changes so callers receive cache-to-server transitions.
     * Only server-backed snapshots may be used to delete stale favourites.
     * Remove the returned registration in onDestroyView().
     */
    @NonNull
    public ListenerRegistration observeAllLocations(
            @NonNull EventListener<QuerySnapshot> listener) {
        return locations.addSnapshotListener(MetadataChanges.INCLUDE, listener);
    }

    /** Reads one location. Callers must check snapshot.exists() before displaying it. */
    @NonNull
    public Task<DocumentSnapshot> getLocation(@NonNull String locationId) {
        return locations.document(locationId).get();
    }

    /**
     * Observes the contributor's locations, newest first.
     * Requires a composite index: createdByUid ASC, createdAt DESC.
     * Remove the returned registration in onDestroyView().
     */
    @NonNull
    public ListenerRegistration observeMyLocations(
            @NonNull String ownerUid,
            @NonNull EventListener<QuerySnapshot> listener) {
        return locations
                .whereEqualTo(ChargingLocation.FIELD_CREATED_BY_UID, ownerUid)
                .orderBy(ChargingLocation.FIELD_CREATED_AT, Query.Direction.DESCENDING)
                .addSnapshotListener(listener);
    }

    /**
     * Reads the contributor's locations once. No ordering, so no composite index is needed.
     * Tries the server first and falls back to the cache when offline.
     */
    @NonNull
    public Task<QuerySnapshot> getMyLocations(@NonNull String ownerUid) {
        return locations
                .whereEqualTo(ChargingLocation.FIELD_CREATED_BY_UID, ownerUid)
                .get();
    }

    /**
     * Generates a new location document ID without writing anything.
     * Step 1 of "Add location": the ID is needed before the photo upload.
     */
    @NonNull
    public String newLocationId() {
        return locations.document().getId();
    }

    /**
     * Creates locations/{locationId}.
     * Leave createdAt and updatedAt null: @ServerTimestamp fills them with the server time.
     * The Task completes after the server confirms the write.
     */
    @NonNull
    public Task<Void> createLocation(@NonNull String locationId,
                                     @NonNull ChargingLocation location) {
        return locations.document(locationId).set(location);
    }

    /**
     * Updates an existing location (DESIGN.md 6.7 "Edit location").
     * Only editable fields are sent. createdByUid and createdAt are never sent,
     * and updatedAt is set to the server time.
     * photoUrl / photoPath are sent only when a new photo was uploaded (non-null).
     */
    @NonNull
    public Task<Void> updateLocation(@NonNull String locationId,
                                     @NonNull ChargingLocation location) {
        Map<String, Object> updates = new HashMap<>();
        updates.put(ChargingLocation.FIELD_PLACE_NAME, location.getPlaceName());
        updates.put(ChargingLocation.FIELD_ADDRESS, location.getAddress());
        updates.put(ChargingLocation.FIELD_NEIGHBOURHOOD, location.getNeighbourhood());
        updates.put(ChargingLocation.FIELD_DESCRIPTION, location.getDescription());
        updates.put(ChargingLocation.FIELD_LATITUDE, location.getLatitude());
        updates.put(ChargingLocation.FIELD_LONGITUDE, location.getLongitude());
        updates.put(ChargingLocation.FIELD_HAS_SEAT, location.getHasSeat());
        updates.put(ChargingLocation.FIELD_IS_AVAILABLE, location.isAvailable());
        updates.put(ChargingLocation.FIELD_UPDATED_AT, FieldValue.serverTimestamp());

        if (location.hasPhoto()) {
            updates.put(ChargingLocation.FIELD_PHOTO_URL, location.getPhotoUrl());
            updates.put(ChargingLocation.FIELD_PHOTO_PATH, location.getPhotoPath());
        }

        return locations.document(locationId).update(updates);
    }

    /**
     * Deletes a location (DESIGN.md 6.7).
     * Firestore has no cascading delete, so the feedback subcollection is deleted explicitly.
     *
     * 1. Read the location's feedback documents.
     * 2. Delete the feedback and the location document together in one WriteBatch (atomic).
     * 3. Delete the Storage photo.
     */
    @NonNull
    public Task<Void> deleteLocation(@NonNull ChargingLocation location) {
        DocumentReference locationRef = locations.document(location.getId());

        // Step 1: read the feedback under locations/{locationId}/feedback.
        Task<QuerySnapshot> readFeedbackTask = locationRef
                .collection(OutletFeedback.SUBCOLLECTION)
                .get();

        // Step 2: runs only if step 1 succeeded.
        Task<Void> deleteDocumentsTask = readFeedbackTask.onSuccessTask(
                feedback -> deleteLocationAndFeedback(locationRef, feedback));

        // Step 3: runs only if step 2 succeeded, so the photo is never deleted
        // while the location document still exists.
        Task<Void> deletePhotoTask = deleteDocumentsTask.onSuccessTask(
                unused -> deletePhoto(location.getPhotoPath()));

        return deletePhotoTask;
    }

    /** Deletes every feedback document and the location document in a single batch. */
    @NonNull
    private Task<Void> deleteLocationAndFeedback(@NonNull DocumentReference locationRef,
                                                 @NonNull QuerySnapshot feedback) {
        WriteBatch batch = locations.getFirestore().batch();
        for (DocumentSnapshot doc : feedback.getDocuments()) {
            batch.delete(doc.getReference());
        }
        batch.delete(locationRef);
        return batch.commit();
    }

    /**
     * Deletes the location photo from Storage.
     * A failure only leaves an unused file (the location is already gone),
     * so it is not reported to the caller as a failed delete.
     */
    @NonNull
    private Task<Void> deletePhoto(@Nullable String photoPath) {
        if (photoPath == null || photoPath.isEmpty()) {
            return Tasks.forResult(null); // no photo to delete
        }

        StorageReference photoRef = FirebaseStorage.getInstance().getReference(photoPath);
        Task<Void> deleteTask = photoRef.delete();

        // continueWith runs on success and failure; returning null turns both into success.
        return deleteTask.continueWith(task -> null);
    }
}