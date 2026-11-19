package com.example.f26_csis4175_002_g1_freecharge.data.firebase;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Per-user favourites. Callers handle failures and remove listeners. */
public class FavoriteRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    @NonNull
    private CollectionReference favorites(@NonNull String uid) {
        return db.collection("users").document(uid).collection("favorites");
    }

    @NonNull
    public ListenerRegistration observeFavorites(
            @NonNull String uid, @NonNull EventListener<QuerySnapshot> listener) {
        return favorites(uid).addSnapshotListener(MetadataChanges.INCLUDE, listener);
    }

    @NonNull
    public Task<Void> addFavorite(@NonNull String uid, @NonNull String locationId) {
        return favorites(uid).document(locationId).set(
                Collections.singletonMap("addedAt", FieldValue.serverTimestamp()));
    }

    @NonNull
    public Task<Void> removeFavorite(@NonNull String uid, @NonNull String locationId) {
        return favorites(uid).document(locationId).delete();
    }

    /** Never delete based on cached snapshots or pending local changes. */
    @NonNull
    public Task<Void> removeStaleFavorites(
            @NonNull String uid,
            @NonNull QuerySnapshot locationsSnapshot,
            @NonNull QuerySnapshot favoritesSnapshot) {
        if (locationsSnapshot.getMetadata().isFromCache()
                || locationsSnapshot.getMetadata().hasPendingWrites()
                || favoritesSnapshot.getMetadata().isFromCache()
                || favoritesSnapshot.getMetadata().hasPendingWrites()) {
            return Tasks.forResult(null);
        }
        Set<String> locationIds = new HashSet<>();
        for (DocumentSnapshot document : locationsSnapshot.getDocuments()) {
            locationIds.add(document.getId());
        }
        List<Task<Void>> deletions = new ArrayList<>();
        for (DocumentSnapshot document : favoritesSnapshot.getDocuments()) {
            if (!locationIds.contains(document.getId())) {
                deletions.add(removeFavorite(uid, document.getId()));
            }
        }
        return Tasks.whenAll(deletions);
    }
}
