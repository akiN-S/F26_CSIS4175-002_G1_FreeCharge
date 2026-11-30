package com.example.f26_csis4175_002_g1_freecharge.data.firebase;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.notification.NotificationHelper;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AuthRepository {
    private static final String TAG = "AuthRepository";

    private final FirebaseAuth auth;
    private final FcmTokenRepository fcmTokenRepository;

    public AuthRepository() {
        auth = FirebaseAuth.getInstance();
        fcmTokenRepository = new FcmTokenRepository();
    }

    @NonNull
    public Task<AuthResult> register(
            @NonNull String email,
            @NonNull String password) {
        return auth.createUserWithEmailAndPassword(email, password);
    }

    @NonNull
    public Task<AuthResult> signIn(
            @NonNull String email,
            @NonNull String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }

    /**
     * Signs out in this order:
     * 1. Delete this device's FCM token (before sign-out, because the rules allow it only while signed in).
     * 2. Clear shown notifications.
     * 3. Sign out.
     * 4. Run onComplete on the main thread. Navigate to the next screen here.
     *
     * Step 3 runs even if step 1 fails (for example, offline). Waits up to about 3 seconds.
     */
    public void signOut(@NonNull Context context, @NonNull Runnable onComplete) {
        Context appContext = context.getApplicationContext();
        fcmTokenRepository.removeCurrentToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w(TAG, "Could not remove FCM token before sign-out", task.getException());
            }
            NotificationHelper.cancelAll(appContext);
            auth.signOut();
            onComplete.run();
        });
    }

    @Nullable
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    @Nullable
    public String getUid() {
        FirebaseUser user = getCurrentUser();
        return user != null ? user.getUid() : null;
    }
}