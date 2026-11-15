package com.example.f26_csis4175_002_g1_freecharge.ui.feedback;

import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

public class FeedbackItemTest {

    @Test
    public void sameFeedbackIdInDifferentLocations_hasDifferentKeys() {
        OutletFeedback feedback = new OutletFeedback();
        FeedbackItem libraryItem = new FeedbackItem(
                "library", "feedback-1", feedback, false);
        FeedbackItem cafeItem = new FeedbackItem(
                "cafe", "feedback-1", feedback, false);

        // Feedback IDs are unique within each location, not across all locations.
        assertNotEquals(libraryItem.getKey(), cafeItem.getKey());
    }

    @Test
    public void changingSourceFeedback_doesNotChangeExistingRow() {
        OutletFeedback feedback = new OutletFeedback();
        feedback.setLocationName("Library");
        feedback.setComment("The outlet works.");
        feedback.setFeedbackType("WORKING");

        FeedbackItem item = new FeedbackItem(
                "location-1", "feedback-1", feedback, false);

        feedback.setLocationName("Cafe");
        feedback.setComment("The outlet is broken.");
        feedback.setFeedbackType("NOT_WORKING");

        assertEquals("Library", item.getLocationName());
        assertEquals("The outlet works.", item.getComment());
        assertEquals(OutletFeedback.Type.WORKING, item.getType());
    }

    @Test
    public void unknownTypeAndMissingComment_canBeRepresentedSafely() {
        OutletFeedback feedback = new OutletFeedback();
        feedback.setFeedbackType("UNRECOGNIZED_TYPE");

        FeedbackItem item = new FeedbackItem(
                "location-1", "feedback-1", feedback, false);

        // The adapter can display its unknown-type label and hide the comment.
        assertNull(item.getType());
        assertNull(item.getComment());
        assertFalse(item.isUpdating());
    }
}
