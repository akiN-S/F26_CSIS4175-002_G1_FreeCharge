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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;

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
     * Deletes a location (DESIGN.md 6.7):
     * feedback + location document in one WriteBatch -> Storage photo.
     * Firestore has no cascading delete, so the feedback subcollection is deleted explicitly.
     */
    @NonNull
    public Task<Void> deleteLocation(@NonNull ChargingLocation location) {
        DocumentReference locationRef = locations.document(location.getId());

        return locationRef.collection(OutletFeedback.SUBCOLLECTION).get()
                .onSuccessTask(feedback -> {
                    WriteBatch batch = locations.getFirestore().batch();
                    for (DocumentSnapshot doc : feedback.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.delete(locationRef);
                    return batch.commit();
                })
                .onSuccessTask(unused -> deletePhoto(location.getPhotoPath()));
    }

    /**
     * Deletes the photo after the document is gone. A failure here only leaves an
     * unused file, so it is not reported as a failed delete to the user.
     */
    @NonNull
    private Task<Void> deletePhoto(@Nullable String photoPath) {
        if (photoPath == null || photoPath.isEmpty()) {
            return Tasks.forResult(null);
        }
        return FirebaseStorage.getInstance().getReference(photoPath).delete()
                .continueWith(task -> null);
    }
}