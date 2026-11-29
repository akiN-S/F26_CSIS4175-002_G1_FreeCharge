package com.example.f26_csis4175_002_g1_freecharge;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;

import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FcmTokenRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.ActivityMainBinding;
import com.example.f26_csis4175_002_g1_freecharge.notification.NotificationHelper;

public class MainActivity extends AppCompatActivity {
    ActivityMainBinding binding;

    /*
     * Notifications
     * */
    private static final String TAG = "MainActivity";

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FcmTokenRepository fcmTokenRepository = new FcmTokenRepository();

    // Must be registered before the activity is STARTED, so it is a field.
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // Nothing to do: notifications are simply not shown if denied.
            });

    // Runs on attach (app start), after sign-in, after registration, and after sign-out.
    private final FirebaseAuth.AuthStateListener authStateListener = this::onAuthStateChanged;

    // Ask for POST_NOTIFICATIONS at most once per activity instance.
    private boolean notificationPermissionAsked = false;

    @Nullable
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
//        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        /*
         * Navigation
         * */
        /*
        // Get the NavHostFragment (the fragment that hosts all screens in nav_graph)
        NavHostFragment navHostFragment = binding.containerMain.getFragment();

        // Get the NavController that handles navigation between fragments
        NavController navController = navHostFragment.getNavController();

        // Connect the toolbar to navigation (auto title, back arrow, up action)
        NavigationUI.setupWithNavController(binding.toolbar, navController);
        */

        /*
         * Notifications
         * */
        // NavController used to open FeedbackManagementFragment from a notification tap.
        NavHostFragment navHostFragment = binding.containerMain.getFragment();
        navController = navHostFragment.getNavController();

        NotificationHelper.createChannels(this);

        // Opened by tapping a notification while the app was not running.
        if (savedInstanceState == null) {
            handleNotificationIntent(getIntent());
        }
    }

    /*
     * Watch the sign-in state only while the screen is visible.
     * The listener runs once when added (so an already signed-in user is handled),
     * then on every sign-in, registration, and sign-out.
     */
    @Override
    protected void onStart() {
        super.onStart();
        auth.addAuthStateListener(authStateListener);
    }

    // Remove in pairs with onStart() to avoid leaking this Activity.
    @Override
    protected void onStop() {
        auth.removeAuthStateListener(authStateListener);
        super.onStop();
    }

    /*
     * Called by the Android system (not by our code) when a notification is tapped while
     * MainActivity already exists. Because the PendingIntent uses SINGLE_TOP | CLEAR_TOP,
     * the existing activity is reused and receives the new intent here instead of onCreate().
     */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }

    /**
     * When a user is signed in: save this device's FCM token and
     * ask for the notification permission once (Android 13+).
     */
    private void onAuthStateChanged(@NonNull FirebaseAuth firebaseAuth) {
        if (firebaseAuth.getCurrentUser() == null) {
            return;
        }
        fcmTokenRepository.registerCurrentToken()
                .addOnFailureListener(e -> Log.w(TAG, "Failed to register FCM token", e));

        if (!notificationPermissionAsked) {
            notificationPermissionAsked = true;
            NotificationHelper.requestPermissionIfNeeded(this, notificationPermissionLauncher);
        }
    }

    /**
     * Opens FeedbackManagementFragment in Contributor Mode when the intent came from a
     * feedback notification. The back stack is rebuilt as
     * Mode selection → Contributor dashboard → Feedback management.
     * If nobody is signed in, opens the login screen instead.
     */
    private void handleNotificationIntent(@Nullable Intent intent) {
        if (navController == null || !NotificationHelper.consumeOpenFeedbackIntent(intent)) {
            return;
        }

        // Clear the whole back stack, then push screens one by one so the Back button
        // works the same as when the user navigates there normally.
        NavOptions clearBackStack = new NavOptions.Builder()
                .setPopUpTo(R.id.nav_graph, true)
                .build();

        if (auth.getCurrentUser() == null) {
            // Welcome → Login (Back from Login returns to Welcome, not out of the app)
            navController.navigate(R.id.welcomeFragment, null, clearBackStack);
            navController.navigate(R.id.loginFragment);
            return;
        }

        // Mode selection → Contributor dashboard → Feedback management (only the last is shown)
        navController.navigate(R.id.modeSelectionFragment, null, clearBackStack);
        navController.navigate(R.id.contributorDashboardFragment);
        navController.navigate(R.id.feedbackManagementFragment);
    }
}