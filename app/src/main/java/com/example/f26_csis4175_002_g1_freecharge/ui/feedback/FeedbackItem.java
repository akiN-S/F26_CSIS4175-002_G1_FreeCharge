package com.example.f26_csis4175_002_g1_freecharge.ui.feedback;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;

/** Immutable row data. The parent location ID is not stored in Firestore feedback. */
public class FeedbackItem {
    private final String locationId;
    private final String feedbackId;
    private final String locationName;
    private final String comment;
    private final OutletFeedback.Type type;
    private final boolean updating;

    public FeedbackItem(@NonNull String locationId, @NonNull String feedbackId,
                        @NonNull OutletFeedback feedback, boolean updating) {
        this.locationId = locationId;
        this.feedbackId = feedbackId;
        this.locationName = feedback.getLocationName();
        this.comment = feedback.getComment();
        this.type = feedback.getTypeEnum();
        this.updating = updating;
    }

    @NonNull
    public String getLocationId() { return locationId; }

    @NonNull
    public String getFeedbackId() { return feedbackId; }

    @NonNull
    public String getKey() { return locationId + "/" + feedbackId; }

    @Nullable
    public String getLocationName() { return locationName; }

    @Nullable
    public String getComment() { return comment; }

    @Nullable
    public OutletFeedback.Type getType() { return type; }

    public boolean isUpdating() { return updating; }

}
