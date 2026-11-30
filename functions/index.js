/**
 * FreeCharge Cloud Functions
 *
 * notifyOwnerOnFeedback:
 *   Trigger: create of locations/{locationId}/feedback/{feedbackId}
 *   Sends a data message to every device registered under
 *   users/{locationOwnerUid}/fcmTokens, and deletes tokens FCM reports as invalid.
 *
 * There is no new-location notification and no FCM topic (see AGENTS.md "Notifications").
 */

const {onDocumentCreated} = require("firebase-functions/v2/firestore");
const logger = require("firebase-functions/logger");
const {initializeApp} = require("firebase-admin/app");
const {getFirestore} = require("firebase-admin/firestore");
const {getMessaging} = require("firebase-admin/messaging");

initializeApp();

// FCM error codes that mean the token will never work again.
const INVALID_TOKEN_CODES = new Set([
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
]);

exports.notifyOwnerOnFeedback = onDocumentCreated(
    {
      document: "locations/{locationId}/feedback/{feedbackId}",
      // Must match the Firestore database location (Montréal).
      region: "northamerica-northeast1",
    },
    async (event) => {
      const snapshot = event.data;
      if (!snapshot) {
        return;
      }

      const feedback = snapshot.data();
      const {locationId, feedbackId} = event.params;
      const ownerUid = feedback.locationOwnerUid;

      if (!ownerUid) {
        logger.warn("Feedback has no locationOwnerUid", {locationId, feedbackId});
        return;
      }

      // The owner gave feedback on their own location: no notification.
      if (feedback.submittedByUid === ownerUid) {
        return;
      }

      const tokensSnapshot = await getFirestore()
          .collection("users").doc(ownerUid)
          .collection("fcmTokens")
          .get();

      if (tokensSnapshot.empty) {
        logger.info("Owner has no registered devices", {ownerUid});
        return;
      }

      const tokenDocs = tokensSnapshot.docs;
      const tokens = tokenDocs.map((doc) => doc.id);

      // Data-message values must all be strings.
      const response = await getMessaging().sendEachForMulticast({
        tokens,
        data: {
          locationId: String(locationId),
          feedbackId: String(feedbackId),
          locationOwnerUid: String(ownerUid),
          locationName: String(feedback.locationName || ""),
          feedbackType: String(feedback.feedbackType || ""),
        },
        android: {priority: "high"},
      });

      const cleanup = [];
      response.responses.forEach((result, index) => {
        if (result.success) {
          return;
        }
        const code = result.error && result.error.code;
        if (INVALID_TOKEN_CODES.has(code)) {
          cleanup.push(tokenDocs[index].ref.delete());
        } else {
          logger.error("FCM send failed", {ownerUid, code});
        }
      });
      await Promise.all(cleanup);

      logger.info("Feedback notification sent", {
        locationId,
        feedbackId,
        successCount: response.successCount,
        failureCount: response.failureCount,
        removedTokens: cleanup.length,
      });
    },
);