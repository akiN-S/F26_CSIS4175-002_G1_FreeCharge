package com.example.f26_csis4175_002_g1_freecharge.ui.contributor;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FeedbackRepository;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentContributorDashboardBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.google.firebase.firestore.ListenerRegistration;


public class ContributorDashboardFragment extends BaseFragment<FragmentContributorDashboardBinding> {

    private static final String TAG = "ContributorDashboard";

    private final LocationRepository locationRepository = new LocationRepository();
    private final FeedbackRepository feedbackRepository = new FeedbackRepository();

    // Both listeners are attached in onViewCreated and removed in onDestroyView.
    @Nullable
    private ListenerRegistration myLocationsRegistration;
    @Nullable
    private ListenerRegistration pendingFeedbackRegistration;

    @NonNull
    @Override
    protected FragmentContributorDashboardBinding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentContributorDashboardBinding.inflate(inflater, container, false);
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState); // Not necessary at this moment. We may add something in the super onViewCreated.

        String uid = requireLogin();
        if (uid == null) {
            return;
        }
        setAppBarTitle(getString(R.string.contributor_dashboard_title));
        getBinding().buttonFeedback.setOnClickListener(v -> {
            if (requireLogin() == null) return;
            navController.navigate(
                    R.id.action_contributorDashboardFragment_to_feedbackManagementFragment);
        });

        getBinding().buttonAddLocation.setOnClickListener(v->{
            navController.navigate(R.id.action_contributorDashboardFragment_to_addEditLocationFragment);
        });

        getBinding().buttonMyLocations.setOnClickListener(v->{
            navController.navigate(R.id.action_contributorDashboardFragment_to_myLocationsFragment);
        });

        getBinding().buttonSwitchMode.setOnClickListener(v->{
            navController.navigate(R.id.action_contributorDashboardFragment_to_modeSelectionFragment);
        });

        // Real-time listeners: the counts update automatically when a location
        // is added/deleted or feedback is submitted/reviewed, even while this
        // screen is visible.
        observeMyLocationCount(uid);
        observePendingFeedbackCount(uid);
    }

    @Override
    public void onDestroyView() {
        // Remove listeners before the binding is released, so no callback
        // touches a destroyed view.
        if (myLocationsRegistration != null) {
            myLocationsRegistration.remove();
            myLocationsRegistration = null;
        }
        if (pendingFeedbackRegistration != null) {
            pendingFeedbackRegistration.remove();
            pendingFeedbackRegistration = null;
        }
        super.onDestroyView();
    }

    /** Observes the number of locations created by this user. */
    private void observeMyLocationCount(@NonNull String uid) {
        showSkeleton(getBinding().textLocationCount);

        myLocationsRegistration = locationRepository.observeMyLocations(uid, (snapshot, e) -> {
            if (getView() == null) return; // the view was destroyed

            if (e != null) {
                Log.w(TAG, "Failed to observe my locations", e);
                showToast(R.string.contributor_location_count_failed);
                getBinding().textLocationCount.setText(R.string.contributor_count_placeholder);
                hideSkeleton(getBinding().textLocationCount);
                return;
            }
            if (snapshot == null) return;

            getBinding().textLocationCount.setText(String.valueOf(snapshot.size()));
            hideSkeleton(getBinding().textLocationCount);
        });
    }

    /** Observes the number of PENDING feedback across all of this user's locations. */
    private void observePendingFeedbackCount(@NonNull String uid) {
        showSkeleton(getBinding().textPendingCount);

        pendingFeedbackRegistration = feedbackRepository.observePendingFeedback(uid, (snapshot, e) -> {
            if (getView() == null) return; // the view was destroyed

            if (e != null) {
                // FAILED_PRECONDITION here usually means the composite index is missing.
                Log.w(TAG, "Failed to observe pending feedback", e);
                showToast(R.string.contributor_pending_count_failed);
                getBinding().textPendingCount.setText(R.string.contributor_count_placeholder);
                hideSkeleton(getBinding().textPendingCount);
                return;
            }
            if (snapshot == null) return;

            getBinding().textPendingCount.setText(String.valueOf(snapshot.size()));
            hideSkeleton(getBinding().textPendingCount);
        });
    }
}