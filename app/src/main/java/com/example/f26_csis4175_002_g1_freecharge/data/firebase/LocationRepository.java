package com.example.f26_csis4175_002_g1_freecharge.data.firebase;

import androidx.annotation.NonNull;

import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

/**
 * Location reads shared by Finder and Contributor screens.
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
}
