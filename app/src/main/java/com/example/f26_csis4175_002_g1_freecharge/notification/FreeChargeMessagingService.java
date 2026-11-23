package com.example.f26_csis4175_002_g1_freecharge.notification;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FcmTokenRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Receives the "feedback submitted" data message sent by functions/index.js.
 *
 * <p>The Cloud Function already sends the message only to the location owner's tokens.
 * This class checks the recipient again on the device, in case a token was not removed
 * when the previous user signed out (for example, signing out while offline).
 */
public class FreeChargeMessagingService extends FirebaseMessagingService {

    private static final String TAG = "FreeChargeMessaging";

    // Payload keys. Must match the data object in functions/index.js.
    static final String KEY_LOCATION_ID = "locationId";
    static final String KEY_FEEDBACK_ID = "feedbackId";
    static final String KEY_LOCATION_OWNER_UID = "locationOwnerUid";
    static final String KEY_LOCATION_NAME = "locationName";
    static final String KEY_FEEDBACK_TYPE = "feedbackType";

    /**
     * Called when FCM issues a new token for this device (first launch, app data cleared,
     * token rotation). Saves it for the signed-in user; if nobody is signed in, the token
     * is saved later by FcmTokenRepository#registerCurrentToken() after sign-in.
     */
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        new FcmTokenRepository()
                .saveToken(token)
                .addOnFailureListener(e -> Log.w(TAG, "Failed to save refreshed FCM token", e));
    }

    /**
     * Data messages arrive here both in the foreground and in the background.
     */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        Map<String, String> data = message.getData();
        if (data.isEmpty()) {
            return;
        }

        String ownerUid = data.get(KEY_LOCATION_OWNER_UID);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null || ownerUid == null || !ownerUid.equals(currentUser.getUid())) {
            // Not addressed to the signed-in user (stale token from a previous user).
            Log.d(TAG, "Ignoring feedback notification for another user");
            return;
        }

        NotificationHelper.showFeedbackNotification(
                this,
                data.get(KEY_LOCATION_ID),
                data.get(KEY_FEEDBACK_ID),
                data.get(KEY_LOCATION_NAME),
                data.get(KEY_FEEDBACK_TYPE));
    }
}
