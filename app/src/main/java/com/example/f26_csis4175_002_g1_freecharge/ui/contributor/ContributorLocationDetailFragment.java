package com.example.f26_csis4175_002_g1_freecharge.ui.contributor;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.Lifecycle;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentContributorLocationDetailBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.util.PhotoLoader;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Contributor Mode: detail of one of the signed-in user's own locations.
 * Same structure as the Finder's LocationDetailFragment, with owner actions
 * (Edit / View feedback / Delete) instead of favourite and feedback buttons.
 *
 * The location is read once. Coming back from the edit screen recreates the view,
 * so edited values are shown without a snapshot listener.
 */
public class ContributorLocationDetailFragment
        extends BaseFragment<FragmentContributorLocationDetailBinding> {

    private final LocationRepository repository = new LocationRepository();
    @Nullable
    private ChargingLocation location;

    @NonNull
    @Override
    protected FragmentContributorLocationDetailBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentContributorLocationDetailBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String uid = requireLogin();
        if (uid == null) return;
        setAppBarTitle(getString(R.string.contributor_location_detail_title));

        Bundle arguments = getArguments();
        String id = arguments == null
                ? null : arguments.getString(MyLocationsFragment.ARG_LOCATION_ID);
        FragmentContributorLocationDetailBinding b = getBinding();
        b.detailContent.setVisibility(View.GONE);
        b.tvMissing.setVisibility(View.GONE);
        // "/" would make Firestore treat the ID as a path.
        if (id == null || id.trim().isEmpty() || id.contains("/")) {
            showUnavailable(R.string.contributor_location_not_found);
            return;
        }

        b.progressLoading.setVisibility(View.VISIBLE);
        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();
        repository.getLocation(id).addOnCompleteListener(task -> {
            if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
            b.progressLoading.setVisibility(View.GONE);
            if (!task.isSuccessful()) {
                showUnavailable(R.string.contributor_location_load_failed);
                showToast(R.string.contributor_location_load_failed);
                return;
            }
            if (!task.getResult().exists()) {
                showUnavailable(R.string.contributor_location_not_found);
                return;
            }
            ChargingLocation loaded = task.getResult().toObject(ChargingLocation.class);
            // Owner-only screen. Security rules also block edits and deletes by others.
            if (loaded == null || !loaded.isOwnedBy(uid)) {
                showUnavailable(R.string.contributor_location_not_found);
                return;
            }
            location = loaded;
            displayLocation();
        });
    }

    private void showUnavailable(@StringRes int message) {
        getBinding().detailContent.setVisibility(View.GONE);
        getBinding().tvMissing.setText(message);
        getBinding().tvMissing.setVisibility(View.VISIBLE);
    }

    private void displayLocation() {
        if (location == null) return;
        FragmentContributorLocationDetailBinding b = getBinding();
        b.detailContent.setVisibility(View.VISIBLE);
        b.locationPhoto.ivPhoto.setContentDescription(
                getString(R.string.finder_photo_description, location.getPlaceName()));
        PhotoLoader.load(b.locationPhoto.ivPhoto, location.getPhotoUrl());
        b.tvName.setText(location.getPlaceName());
        b.tvAddress.setText(location.getAddress());
        b.tvNeighbourhood.setText(location.getNeighbourhood());
        b.tvDescription.setText(location.getDescription());
        b.tvSeat.setText(location.getHasSeat() ? R.string.finder_seat_yes : R.string.finder_seat_no);
        b.tvAvailability.setText(location.isAvailable()
                ? R.string.contributor_status_available
                : R.string.contributor_status_unavailable);

        String locationId = location.getId();
        b.btnEditLocation.setOnClickListener(v -> openEdit(locationId));
        b.btnViewReports.setOnClickListener(v -> openFeedback(locationId));
        b.btnDeleteLocation.setOnClickListener(v -> confirmDelete());
        setButtonsEnabled(true);
    }

    private void setButtonsEnabled(boolean enabled) {
        getBinding().btnEditLocation.setEnabled(enabled);
        getBinding().btnViewReports.setEnabled(enabled);
        getBinding().btnDeleteLocation.setEnabled(enabled);
    }

    /*
     * Owner actions
     */
    private void openEdit(@NonNull String locationId) {
        if (requireLogin() == null) return;
        Bundle arguments = new Bundle();
        arguments.putString(MyLocationsFragment.ARG_LOCATION_ID, locationId);
        navController.navigate(R.id.addEditLocationFragment, arguments);
    }

    private void openFeedback(@NonNull String locationId) {
        if (requireLogin() == null) return;
        // The feedback screen may ignore this argument if it lists all locations.
        Bundle arguments = new Bundle();
        arguments.putString(MyLocationsFragment.ARG_LOCATION_ID, locationId);
        navController.navigate(R.id.feedbackManagementFragment, arguments);
    }

    private void confirmDelete() {
        if (location == null) return;
        ChargingLocation target = location;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.contributor_delete_title)
                .setMessage(getString(R.string.contributor_delete_message, target.getPlaceName()))
                .setNegativeButton(R.string.contributor_cancel, null)
                .setPositiveButton(R.string.contributor_delete, (dialog, which) ->
                        deleteLocation(target))
                .show();
    }

    private void deleteLocation(@NonNull ChargingLocation target) {
        if (requireLogin() == null) return;
        setButtonsEnabled(false); // prevent a second delete while this one runs
        showLoading();
        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();
        repository.deleteLocation(target).addOnCompleteListener(task -> {
            if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
            hideLoading();
            if (task.isSuccessful()) {
                showToast(R.string.contributor_delete_success);
                navController.popBackStack(); // the location no longer exists
            } else {
                setButtonsEnabled(true);
                showToast(R.string.contributor_delete_failed);
            }
        });
    }

    @Override
    public void onDestroyView() {
        PhotoLoader.load(getBinding().locationPhoto.ivPhoto, null);
        location = null;
        super.onDestroyView();
    }
}
