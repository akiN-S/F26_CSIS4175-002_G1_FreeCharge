package com.example.f26_csis4175_002_g1_freecharge.data.firebase;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;

/**
 * Stores this device's FCM token at users/{uid}/fcmTokens/{token}.
 *
 * <ul>
 *   <li>{@link #registerCurrentToken()}: after sign-in and on app start when signed in.</li>
 *   <li>{@link #saveToken(String)}: from FreeChargeMessagingService#onNewToken.</li>
 *   <li>{@link #removeCurrentToken()}: before FirebaseAuth#signOut().</li>
 * </ul>
 */
public class FcmTokenRepository {

    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_FCM_TOKENS = "fcmTokens";
    private static final String FIELD_UPDATED_AT = "updatedAt";

    /**
     * A Firestore delete task completes only when the server confirms it, so it never
     * completes while offline. Sign-out must not wait forever.
     */
    private static final long REMOVE_TIMEOUT_MS = 3000L;

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final FirebaseMessaging messaging;

    public FcmTokenRepository() {
        this(FirebaseAuth.getInstance(), FirebaseFirestore.getInstance(), FirebaseMessaging.getInstance());
    }

    public FcmTokenRepository(@NonNull FirebaseAuth auth,
                              @NonNull FirebaseFirestore db,
                              @NonNull FirebaseMessaging messaging) {
        this.auth = auth;
        this.db = db;
        this.messaging = messaging;
    }

    /**
     * Gets this device's current token and saves it for the signed-in user.
     * Does nothing if no user is signed in.
     */
    @NonNull
    public Task<Void> registerCurrentToken() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return Tasks.forResult(null);
        }
        String uid = user.getUid();
        return messaging.getToken().onSuccessTask(token -> saveToken(uid, token));
    }

    /**
     * Saves a token for the signed-in user. Does nothing if no user is signed in.
     */
    @NonNull
    public Task<Void> saveToken(@NonNull String token) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return Tasks.forResult(null);
        }
        return saveToken(user.getUid(), token);
    }

    /**
     * Deletes this device's token document. Must be called while the user is still signed in.
     *
     * <p>The returned task always finishes within {@link #REMOVE_TIMEOUT_MS}: it succeeds when the
     * delete is confirmed, and fails on error or timeout. Callers should sign out in
     * {@code addOnCompleteListener} regardless of the result (see AGENTS.md "Sign out").
     */
    @NonNull
    public Task<Void> removeCurrentToken() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return Tasks.forResult(null);
        }
        String uid = user.getUid();

        TaskCompletionSource<Void> source = new TaskCompletionSource<>();
        Handler handler = new Handler(Looper.getMainLooper());
        Runnable timeout = () -> source.trySetException(
                new TimeoutException("Timed out removing FCM token"));
        handler.postDelayed(timeout, REMOVE_TIMEOUT_MS);

        messaging.getToken()
                .onSuccessTask(token -> tokenRef(uid, token).delete())
                .addOnCompleteListener(task -> {
                    handler.removeCallbacks(timeout);
                    if (task.isSuccessful()) {
                        source.trySetResult(null);
                    } else {
                        Exception e = task.getException();
                        source.trySetException(e != null
                                ? e
                                : new IllegalStateException("Failed to remove FCM token"));
                    }
                });

        return source.getTask();
    }

    @NonNull
    private Task<Void> saveToken(@NonNull String uid, @NonNull String token) {
        Map<String, Object> data = new HashMap<>();
        data.put(FIELD_UPDATED_AT, FieldValue.serverTimestamp());
        return tokenRef(uid, token).set(data);
    }

    @NonNull
    private DocumentReference tokenRef(@NonNull String uid, @NonNull String token) {
        return db.collection(COLLECTION_USERS)
                .document(uid)
                .collection(COLLECTION_FCM_TOKENS)
                .document(token);
    }
}
