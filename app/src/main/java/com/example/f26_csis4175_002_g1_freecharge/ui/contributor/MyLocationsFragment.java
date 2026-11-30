package com.example.f26_csis4175_002_g1_freecharge.ui.contributor;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FeedbackRepository;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentMyLocationsBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Contributor Mode: lists the locations created by the signed-in user (DESIGN.md 6.6).
 *
 * - Locations: createdByUid == uid, newest first (LocationRepository.observeMyLocations).
 * - "N pending reports": FeedbackRepository.observePendingFeedback grouped by parent location ID.
 * - Row tap opens ContributorLocationDetailFragment with locationId.
 * - Edit opens AddEditLocationFragment with locationId; Delete asks for confirmation first.
 *
 * Both listeners are removed in onDestroyView() (DESIGN.md 6.10 listener hygiene).
 */
public class MyLocationsFragment extends BaseFragment<FragmentMyLocationsBinding>
        implements MyLocationsAdapter.OnLocationActionListener {

    // Navigation argument shared by screens that show a location (DESIGN.md 11.4).
    public static final String ARG_LOCATION_ID = "locationId";

    private final LocationRepository locationRepository = new LocationRepository();
    private final FeedbackRepository feedbackRepository = new FeedbackRepository();

    @Nullable
    private MyLocationsAdapter adapter;
    @Nullable
    private ListenerRegistration locationsRegistration;
    @Nullable
    private ListenerRegistration pendingFeedbackRegistration;

    // Hides the loading dialog only on the first snapshot.
    private boolean waitingForFirstSnapshot;

    @NonNull
    @Override
    protected FragmentMyLocationsBinding createBinding(@NonNull LayoutInflater inflater,
                                                       @Nullable ViewGroup container) {
        return FragmentMyLocationsBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setAppBarTitle(getString(R.string.contributor_my_locations));

        String uid = requireLogin();
        if (uid == null) return; // requireLogin() already navigated to Welcome

        adapter = new MyLocationsAdapter(this);
        getBinding().rvMyLocations.setAdapter(adapter);

        getBinding().btnAddNewLocation.setOnClickListener(v ->
                navController.navigate(R.id.addEditLocationFragment));

        waitingForFirstSnapshot = true;
        showLoading();
        locationsRegistration =
                locationRepository.observeMyLocations(uid, this::onLocationsChanged);
        pendingFeedbackRegistration =
                feedbackRepository.observePendingFeedback(uid, this::onPendingFeedbackChanged);
    }

    /*
     * Firestore listeners
     */
    private void onLocationsChanged(@Nullable QuerySnapshot snapshot,
                                    @Nullable FirebaseFirestoreException error) {
        if (adapter == null) return;
        if (waitingForFirstSnapshot) {
            waitingForFirstSnapshot = false;
            hideLoading();
        }
        if (error != null) {
            // A missing composite index (createdByUid ASC, createdAt DESC) also arrives here.
            showToast(R.string.contributor_location_count_failed);
            return;
        }
        if (snapshot == null) return;

        List<ChargingLocation> locations = new ArrayList<>();
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            ChargingLocation location = doc.toObject(ChargingLocation.class); // @DocumentId fills id
            if (location != null) {
                locations.add(location);
            }
        }
        adapter.setLocations(locations);
        showEmptyState(locations.isEmpty());
    }

    private void onPendingFeedbackChanged(@Nullable QuerySnapshot snapshot,
                                          @Nullable FirebaseFirestoreException error) {
        // The count is supplementary: on error, keep the list usable without counts.
        if (adapter == null || error != null || snapshot == null) return;

        Map<String, Integer> counts = new HashMap<>();
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            // locations/{locationId}/feedback/{feedbackId} -> locations/{locationId}
            DocumentReference locationRef = doc.getReference().getParent().getParent();
            if (locationRef == null) continue;
            Integer current = counts.get(locationRef.getId());
            counts.put(locationRef.getId(), current == null ? 1 : current + 1);
        }
        adapter.setPendingCounts(counts);
    }

    private void showEmptyState(boolean isEmpty) {
        getBinding().tvEmptyLocations.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        getBinding().rvMyLocations.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    /*
     * Row actions
     */
    @Override
    public void onItemClick(@NonNull ChargingLocation location) {
        Bundle args = new Bundle();
        args.putString(ARG_LOCATION_ID, location.getId());
        navController.navigate(R.id.contributorLocationDetailFragment, args);
    }

    @Override
    public void onEditClick(@NonNull ChargingLocation location) {
        Bundle args = new Bundle();
        args.putString(ARG_LOCATION_ID, location.getId());
        navController.navigate(R.id.addEditLocationFragment, args);
    }

    @Override
    public void onDeleteClick(@NonNull ChargingLocation location) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.contributor_delete_title)
                .setMessage(getString(R.string.contributor_delete_message, location.getPlaceName()))
                .setNegativeButton(R.string.contributor_cancel, null)
                .setPositiveButton(R.string.contributor_delete, (dialog, which) ->
                        deleteLocation(location))
                .show();
    }

    // The snapshot listener removes the row, so the list is not edited here.
    private void deleteLocation(@NonNull ChargingLocation location) {
        showLoading();
        locationRepository.deleteLocation(location)
                .addOnSuccessListener(unused -> {
                    if (getView() == null) return; // view destroyed while deleting
                    hideLoading();
                    showToast(R.string.contributor_delete_success);
                })
                .addOnFailureListener(e -> {
                    if (getView() == null) return;
                    hideLoading();
                    showToast(R.string.contributor_delete_failed);
                });
    }

    @Override
    public void onDestroyView() {
        if (locationsRegistration != null) {
            locationsRegistration.remove();
            locationsRegistration = null;
        }
        if (pendingFeedbackRegistration != null) {
            pendingFeedbackRegistration.remove();
            pendingFeedbackRegistration = null;
        }
        adapter = null;
        super.onDestroyView(); // BaseFragment releases the binding
    }
}