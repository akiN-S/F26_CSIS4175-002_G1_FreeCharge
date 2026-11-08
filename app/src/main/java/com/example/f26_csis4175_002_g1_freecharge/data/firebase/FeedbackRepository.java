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
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.Map;

/** Firebase operations for feedback. Callers handle Task failures and listener errors. */
public class FeedbackRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository authRepository = new AuthRepository();

    /**
     * Reads the location before saving feedback so the owner UID and location name
     * come from the location document rather than values supplied by the screen.
     * Returns a Task containing the new feedback document reference on success.
     */
    @NonNull
    public Task<DocumentReference> submitFeedback(
            @NonNull String locationId,
            @NonNull OutletFeedback.Type type,
            @Nullable String comment) {
        String uid = authRepository.getUid();
        if (uid == null) {
            return Tasks.forException(
                    new IllegalStateException("Authentication required."));
        }

        DocumentReference locationRef = db
                .collection(ChargingLocation.COLLECTION)
                .document(locationId);

        Task<DocumentSnapshot> readLocationTask = locationRef.get();

        // onSuccessTask waits for the read, then waits for saveFeedback to finish.
        // A failure in either operation reaches the caller's failure listener.
        Task<DocumentReference> submitTask = readLocationTask.onSuccessTask(
                snapshot -> saveFeedback(snapshot, uid, type, comment));

        return submitTask;
    }

    /**
     * Observes pending feedback across all locations belonging to this owner,
     * with the newest submissions first. The collection-group query requires the
     * composite index defined in firestore.indexes.json.
     * Call after requireLogin(); remove the registration in onDestroyView().
     */
    @NonNull
    public ListenerRegistration observePendingFeedback(
            @NonNull String ownerUid,
            @NonNull EventListener<QuerySnapshot> listener) {
        return db.collectionGroup(OutletFeedback.SUBCOLLECTION)
                .whereEqualTo(OutletFeedback.FIELD_LOCATION_OWNER_UID, ownerUid)
                .whereEqualTo(OutletFeedback.FIELD_REVIEW_STATUS,
                        OutletFeedback.ReviewStatus.PENDING.name())
                .orderBy(OutletFeedback.FIELD_SUBMITTED_AT, Query.Direction.DESCENDING)
                .addSnapshotListener(listener);
    }

    /**
     * Marks feedback as RESOLVED or DISMISSED without changing its original content.
     * The sign-in check does not prove ownership; Firestore security rules enforce it.
     */
    @NonNull
    public Task<Void> updateReviewStatus(
            @NonNull String locationId,
            @NonNull String feedbackId,
            @NonNull OutletFeedback.ReviewStatus status) {
        if (authRepository.getUid() == null) {
            return Tasks.forException(
                    new IllegalStateException("Authentication required."));
        }

        // Reviewing feedback must move it out of the pending queue.
        if (status == OutletFeedback.ReviewStatus.PENDING) {
            return Tasks.forException(
                    new IllegalArgumentException("Choose RESOLVED or DISMISSED."));
        }

        DocumentReference feedbackRef = getFeedbackCollection(locationId)
                .document(feedbackId);

        return feedbackRef.update(OutletFeedback.FIELD_REVIEW_STATUS, status.name());
    }

    /** Builds the feedback document after the location read succeeds. */
    @NonNull
    private Task<DocumentReference> saveFeedback(
            @NonNull DocumentSnapshot snapshot,
            @NonNull String uid,
            @NonNull OutletFeedback.Type type,
            @Nullable String comment) {
        // The location may have been deleted or may lack the fields feedback needs.
        ChargingLocation location = snapshot.toObject(ChargingLocation.class);
        if (location == null) {
            return Tasks.forException(
                    new IllegalStateException("Location no longer exists."));
        }

        if (location.getCreatedByUid() == null || location.getPlaceName() == null) {
            return Tasks.forException(
                    new IllegalStateException("Location data is incomplete."));
        }

        // Copy owner and name into feedback so the management screen can query and
        // display submissions across locations without reading each parent document.
        Map<String, Object> data = new HashMap<>();
        data.put(OutletFeedback.FIELD_SUBMITTED_BY_UID, uid);
        data.put(OutletFeedback.FIELD_LOCATION_OWNER_UID, location.getCreatedByUid());
        data.put(OutletFeedback.FIELD_LOCATION_NAME, location.getPlaceName());
        data.put(OutletFeedback.FIELD_FEEDBACK_TYPE, type.name());
        data.put(OutletFeedback.FIELD_REVIEW_STATUS,
                OutletFeedback.ReviewStatus.PENDING.name());
        // Firestore supplies the submission time instead of using the device clock.
        data.put(OutletFeedback.FIELD_SUBMITTED_AT, FieldValue.serverTimestamp());

        // Comments are optional; omit the field when no meaningful text was entered.
        if (comment != null && !comment.trim().isEmpty()) {
            data.put(OutletFeedback.FIELD_COMMENT, comment.trim());
        }

        // add() generates the feedback ID; locationId is represented by the parent path.
        return getFeedbackCollection(snapshot.getId()).add(data);
    }

    /** Returns locations/{locationId}/feedback, shared by create and update operations. */
    @NonNull
    private CollectionReference getFeedbackCollection(@NonNull String locationId) {
        return db.collection(ChargingLocation.COLLECTION)
                .document(locationId)
                .collection(OutletFeedback.SUBCOLLECTION);
    }
}
