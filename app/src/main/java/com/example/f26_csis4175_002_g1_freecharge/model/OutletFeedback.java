package com.example.f26_csis4175_002_g1_freecharge.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

/**
 * Firestore document: locations/{locationId}/feedback/{feedbackId}
 *
 * <p>See DESIGN.md sections 4.4 and 6.4. {@code locationOwnerUid} and {@code locationName}
 * are denormalized copies of the parent location's {@code createdByUid} and
 * {@code placeName}, so the contributor's collection-group query can show feedback
 * without reading each location.</p>
 *
 * <p>The location ID is not stored as a field because it is the parent document ID.
 * Use {@code snapshot.getReference().getParent().getParent().getId()} to obtain it
 * from a collection-group query result.</p>
 */
public class OutletFeedback {

    // ---- Subcollection name ----
    public static final String SUBCOLLECTION = "feedback";

    // ---- Firestore field names (use these in queries and update maps) ----
    public static final String FIELD_SUBMITTED_BY_UID = "submittedByUid";
    public static final String FIELD_LOCATION_OWNER_UID = "locationOwnerUid";
    public static final String FIELD_LOCATION_NAME = "locationName";
    public static final String FIELD_FEEDBACK_TYPE = "feedbackType";
    public static final String FIELD_COMMENT = "comment";
    public static final String FIELD_REVIEW_STATUS = "reviewStatus";
    public static final String FIELD_SUBMITTED_AT = "submittedAt";

    /** Values stored in {@code feedbackType}. */
    public enum Type {
        WORKING,
        NOT_WORKING,
        OUTLET_REMOVED,
        WRONG_INFORMATION;

        /** Returns the matching type, or {@code null} for an unknown or missing value. */
        @Nullable
        public static Type fromValue(@Nullable String value) {
            if (value == null) return null;
            for (Type t : values()) {
                if (t.name().equals(value)) return t;
            }
            return null;
        }

        /** True for detailed problem reports (submitted from "Report a Problem"). */
        public boolean isProblemReport() {
            return this == OUTLET_REMOVED || this == WRONG_INFORMATION;
        }
    }

    /** Values stored in {@code reviewStatus}. */
    public enum ReviewStatus {
        PENDING,
        RESOLVED,
        DISMISSED;

        @Nullable
        public static ReviewStatus fromValue(@Nullable String value) {
            if (value == null) return null;
            for (ReviewStatus s : values()) {
                if (s.name().equals(value)) return s;
            }
            return null;
        }
    }

    private String id;
    private String submittedByUid;
    private String locationOwnerUid;
    private String locationName;
    private String feedbackType;
    private String comment;
    private String reviewStatus;
    private Timestamp submittedAt;

    /** Required by Firestore for automatic deserialization. */
    public OutletFeedback() {
    }

    /**
     * Creates new feedback ready to be added to locations/{id}/feedback.
     * {@code reviewStatus} starts as PENDING (required by the Security Rules)
     * and {@code submittedAt} is set by the server.
     */
    public OutletFeedback(@NonNull String submittedByUid,
                          @NonNull ChargingLocation location,
                          @NonNull Type type,
                          @Nullable String comment) {
        this.submittedByUid = submittedByUid;
        this.locationOwnerUid = location.getCreatedByUid();
        this.locationName = location.getPlaceName();
        this.feedbackType = type.name();
        this.comment = comment;
        this.reviewStatus = ReviewStatus.PENDING.name();
    }

    // ---- Typed helpers (not stored in Firestore) ----

    @Exclude
    @Nullable
    public Type getTypeEnum() {
        return Type.fromValue(feedbackType);
    }

    @Exclude
    @Nullable
    public ReviewStatus getReviewStatusEnum() {
        return ReviewStatus.fromValue(reviewStatus);
    }

    @Exclude
    public boolean isPending() {
        return ReviewStatus.PENDING.name().equals(reviewStatus);
    }

    // ---- Getters and setters ----

    @DocumentId
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSubmittedByUid() {
        return submittedByUid;
    }

    public void setSubmittedByUid(String submittedByUid) {
        this.submittedByUid = submittedByUid;
    }

    public String getLocationOwnerUid() {
        return locationOwnerUid;
    }

    public void setLocationOwnerUid(String locationOwnerUid) {
        this.locationOwnerUid = locationOwnerUid;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public String getFeedbackType() {
        return feedbackType;
    }

    public void setFeedbackType(String feedbackType) {
        this.feedbackType = feedbackType;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    @ServerTimestamp
    public Timestamp getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Timestamp submittedAt) {
        this.submittedAt = submittedAt;
    }
}
