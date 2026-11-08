package com.example.f26_csis4175_002_g1_freecharge.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OutletFeedbackTest {

    @Test
    public void newFeedback_copiesLocationDetailsAndStartsPending() {
        ChargingLocation location = new ChargingLocation();
        location.setCreatedByUid("owner-uid");
        location.setPlaceName("Library");

        OutletFeedback feedback = new OutletFeedback(
                "finder-uid", location, OutletFeedback.Type.NOT_WORKING, null);

        assertEquals("finder-uid", feedback.getSubmittedByUid());
        assertEquals("owner-uid", feedback.getLocationOwnerUid());
        assertEquals("Library", feedback.getLocationName());
        assertEquals(OutletFeedback.Type.NOT_WORKING, feedback.getTypeEnum());
        assertEquals("PENDING", feedback.getReviewStatus());
        assertTrue(feedback.isPending());
        assertNull(feedback.getComment());
        // This checks only the model; server timestamp writes need Firebase testing.
        assertNull(feedback.getSubmittedAt());
    }

    @Test
    public void reviewedFeedback_isNoLongerPending() {
        OutletFeedback feedback = new OutletFeedback();
        feedback.setReviewStatus("PENDING");
        assertTrue(feedback.isPending());

        feedback.setReviewStatus("RESOLVED");
        assertFalse(feedback.isPending());
        assertEquals(OutletFeedback.ReviewStatus.RESOLVED,
                feedback.getReviewStatusEnum());

        feedback.setReviewStatus("DISMISSED");
        assertFalse(feedback.isPending());
        assertEquals(OutletFeedback.ReviewStatus.DISMISSED,
                feedback.getReviewStatusEnum());
    }

    @Test
    public void missingOrUnknownFirestoreValues_returnNull() {
        OutletFeedback feedback = new OutletFeedback();
        assertNull(feedback.getTypeEnum());
        assertNull(feedback.getReviewStatusEnum());
        assertFalse(feedback.isPending());

        feedback.setFeedbackType("UNKNOWN_TYPE");
        feedback.setReviewStatus("UNKNOWN_STATUS");

        assertNull(feedback.getTypeEnum());
        assertNull(feedback.getReviewStatusEnum());
        assertFalse(feedback.isPending());
    }

    @Test
    public void onlyRemovedOutletAndWrongInformation_areProblemReports() {
        assertFalse(OutletFeedback.Type.WORKING.isProblemReport());
        assertFalse(OutletFeedback.Type.NOT_WORKING.isProblemReport());
        assertTrue(OutletFeedback.Type.OUTLET_REMOVED.isProblemReport());
        assertTrue(OutletFeedback.Type.WRONG_INFORMATION.isProblemReport());
    }
}
