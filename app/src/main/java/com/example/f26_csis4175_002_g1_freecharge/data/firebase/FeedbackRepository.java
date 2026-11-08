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

    /** Read the location, then save feedback using its owner and name. */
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

    /** Call after requireLogin(); remove the registration in onDestroyView(). */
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

    /** Change only reviewStatus. Security rules enforce location ownership. */
    @NonNull
    public Task<Void> updateReviewStatus(
            @NonNull String locationId,
            @NonNull String feedbackId,
            @NonNull OutletFeedback.ReviewStatus status) {
        if (authRepository.getUid() == null) {
            return Tasks.forException(
                    new IllegalStateException("Authentication required."));
        }

        if (status == OutletFeedback.ReviewStatus.PENDING) {
            return Tasks.forException(
                    new IllegalArgumentException("Choose RESOLVED or DISMISSED."));
        }

        DocumentReference feedbackRef = getFeedbackCollection(locationId)
                .document(feedbackId);

        return feedbackRef.update(OutletFeedback.FIELD_REVIEW_STATUS, status.name());
    }

    @NonNull
    private Task<DocumentReference> saveFeedback(
            @NonNull DocumentSnapshot snapshot,
            @NonNull String uid,
            @NonNull OutletFeedback.Type type,
            @Nullable String comment) {
        ChargingLocation location = snapshot.toObject(ChargingLocation.class);
        if (location == null) {
            return Tasks.forException(
                    new IllegalStateException("Location no longer exists."));
        }

        if (location.getCreatedByUid() == null || location.getPlaceName() == null) {
            return Tasks.forException(
                    new IllegalStateException("Location data is incomplete."));
        }

        Map<String, Object> data = new HashMap<>();
        data.put(OutletFeedback.FIELD_SUBMITTED_BY_UID, uid);
        data.put(OutletFeedback.FIELD_LOCATION_OWNER_UID, location.getCreatedByUid());
        data.put(OutletFeedback.FIELD_LOCATION_NAME, location.getPlaceName());
        data.put(OutletFeedback.FIELD_FEEDBACK_TYPE, type.name());
        data.put(OutletFeedback.FIELD_REVIEW_STATUS,
                OutletFeedback.ReviewStatus.PENDING.name());
        data.put(OutletFeedback.FIELD_SUBMITTED_AT, FieldValue.serverTimestamp());

        if (comment != null && !comment.trim().isEmpty()) {
            data.put(OutletFeedback.FIELD_COMMENT, comment.trim());
        }

        return getFeedbackCollection(snapshot.getId()).add(data);
    }

    @NonNull
    private CollectionReference getFeedbackCollection(@NonNull String locationId) {
        return db.collection(ChargingLocation.COLLECTION)
                .document(locationId)
                .collection(OutletFeedback.SUBCOLLECTION);
    }
}
