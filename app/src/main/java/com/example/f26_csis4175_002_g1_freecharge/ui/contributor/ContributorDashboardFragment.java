package com.example.f26_csis4175_002_g1_freecharge.ui.contributor;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentContributorDashboardBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;


public class ContributorDashboardFragment extends BaseFragment<FragmentContributorDashboardBinding> {

    private static final String TAG = "ContributorDashboard";

    private final LocationRepository locationRepository = new LocationRepository();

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

        // Runs every time the view is created, so the count is refreshed
        // when the user comes back from AddEditLocationFragment.
        loadMyLocationCount(uid);
    }

    /** Reads the number of locations created by this user once. */
    private void loadMyLocationCount(@NonNull String uid) {
        showSkeleton(getBinding().textLocationCount);

        locationRepository.getMyLocations(uid)
                .addOnSuccessListener(snapshot -> {
                    if (getView() == null) return; // the view was destroyed
                    getBinding().textLocationCount.setText(String.valueOf(snapshot.size()));
                    hideSkeleton(getBinding().textLocationCount);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to load my locations", e);
                    showToast(R.string.contributor_location_count_failed);
                    if (getView() == null) return;
                    getBinding().textLocationCount.setText(R.string.contributor_count_placeholder);
                    hideSkeleton(getBinding().textLocationCount);
                });
    }
}