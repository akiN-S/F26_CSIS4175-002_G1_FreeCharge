package com.example.f26_csis4175_002_g1_freecharge.notification;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.f26_csis4175_002_g1_freecharge.MainActivity;
import com.example.f26_csis4175_002_g1_freecharge.R;

/**
 * Notification channel, building the feedback notification, the tap intent,
 * and the POST_NOTIFICATIONS permission (Android 13+).
 */
public final class NotificationHelper {

    /** The only notification channel in the app. */
    public static final String CHANNEL_FEEDBACK = "feedback";

    /** Intent extras used when the notification is tapped. */
    public static final String EXTRA_OPEN_FEEDBACK = "open_feedback_management";
    public static final String EXTRA_LOCATION_ID = "locationId";

    private static final String TYPE_WORKING = "WORKING";
    private static final String TYPE_NOT_WORKING = "NOT_WORKING";
    private static final String TYPE_OUTLET_REMOVED = "OUTLET_REMOVED";
    private static final String TYPE_WRONG_INFORMATION = "WRONG_INFORMATION";

    private NotificationHelper() {
        // Utility class
    }

    // ---------------------------------------------------------------------------------
    // Channel
    // ---------------------------------------------------------------------------------

    /** Creates the feedback channel. Safe to call many times. */
    public static void createChannels(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_FEEDBACK,
                context.getString(R.string.notification_channel_feedback_name),
                // HIGH: shows a heads-up banner, not just a status-bar icon.
                // Importance cannot be changed after the channel exists on a device;
                // uninstall the app (or clear its data) to apply a change.
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.notification_channel_feedback_description));

        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    // ---------------------------------------------------------------------------------
    // Permission (Android 13+)
    // ---------------------------------------------------------------------------------

    /** True on Android 13+ when POST_NOTIFICATIONS has not been granted yet. */
    public static boolean shouldRequestPermission(@NonNull Context context) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Launches the permission dialog if needed. The launcher must be registered with
     * {@code registerForActivityResult(new ActivityResultContracts.RequestPermission(), ...)}.
     */
    public static void requestPermissionIfNeeded(@NonNull Context context,
                                                 @NonNull ActivityResultLauncher<String> launcher) {
        if (shouldRequestPermission(context)) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /** True when the app is allowed to show notifications right now. */
    public static boolean canPostNotifications(@NonNull Context context) {
        if (shouldRequestPermission(context)) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    // ---------------------------------------------------------------------------------
    // Feedback notification
    // ---------------------------------------------------------------------------------

    /**
     * Shows "New feedback — {locationName}: {feedbackType}".
     * Each feedback gets its own notification ID, so several reports do not overwrite each other.
     */
    @SuppressLint("MissingPermission") // Checked by canPostNotifications()
    public static void showFeedbackNotification(@NonNull Context context,
                                                @Nullable String locationId,
                                                @Nullable String feedbackId,
                                                @Nullable String locationName,
                                                @Nullable String feedbackType) {
        if (!canPostNotifications(context)) {
            return;
        }
        createChannels(context);

        int notificationId = feedbackId != null
                ? feedbackId.hashCode()
                : (int) System.currentTimeMillis();

        String name = TextUtils.isEmpty(locationName)
                ? context.getString(R.string.notification_feedback_unknown_location)
                : locationName;
        String text = context.getString(
                R.string.notification_feedback_text,
                name,
                context.getString(feedbackTypeLabel(feedbackType)));

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_FEEDBACK)
                .setSmallIcon(R.drawable.ic_stat_feedback)
                .setContentTitle(context.getString(R.string.notification_feedback_title))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH) // heads-up on Android 7.1 and lower
                .setAutoCancel(true)
                .setContentIntent(createOpenFeedbackIntent(context, locationId, notificationId));

        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }

    /** Removes all FreeCharge notifications. Call on sign-out. */
    public static void cancelAll(@NonNull Context context) {
        NotificationManagerCompat.from(context).cancelAll();
    }

    @StringRes
    private static int feedbackTypeLabel(@Nullable String feedbackType) {
        if (TYPE_WORKING.equals(feedbackType)) {
            return R.string.notification_feedback_type_working;
        } else if (TYPE_NOT_WORKING.equals(feedbackType)) {
            return R.string.notification_feedback_type_not_working;
        } else if (TYPE_OUTLET_REMOVED.equals(feedbackType)) {
            return R.string.notification_feedback_type_outlet_removed;
        } else if (TYPE_WRONG_INFORMATION.equals(feedbackType)) {
            return R.string.notification_feedback_type_wrong_information;
        }
        return R.string.notification_feedback_type_unknown;
    }

    // ---------------------------------------------------------------------------------
    // Tap handling
    // ---------------------------------------------------------------------------------

    /**
     * Wraps the Intent in a PendingIntent so the system can open MainActivity on our behalf
     * when the notification is tapped, even if the app is not running.
     */
    @NonNull
    private static PendingIntent createOpenFeedbackIntent(@NonNull Context context,
                                                          @Nullable String locationId,
                                                          int requestCode) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra(EXTRA_OPEN_FEEDBACK, true);
        if (locationId != null) {
            intent.putExtra(EXTRA_LOCATION_ID, locationId);
        }
        // Reuse the running MainActivity (onNewIntent) instead of stacking a new one.
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        // requestCode: a different value per notification. PendingIntents with the same
        // requestCode and Intent are treated as one (extras are not compared), so older
        // notifications would open the newest locationId.
        // FLAG_UPDATE_CURRENT: replace the extras if the same PendingIntent already exists.
        // FLAG_IMMUTABLE: other apps cannot modify the Intent (required on Android 12+).
        return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * Returns true if the intent came from a feedback notification, and removes the flag
     * so that rotation or re-delivery does not navigate twice.
     */
    public static boolean consumeOpenFeedbackIntent(@Nullable Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_OPEN_FEEDBACK, false)) {
            return false;
        }
        intent.removeExtra(EXTRA_OPEN_FEEDBACK);
        return true;
    }
}