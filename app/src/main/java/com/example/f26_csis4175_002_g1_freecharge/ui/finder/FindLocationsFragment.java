package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FavoriteRepository;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentFindLocationsBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.util.LocationFilter;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Live locations and per-user favourites, filtered on the client. */
public class FindLocationsFragment extends BaseFragment<FragmentFindLocationsBinding> {
    private final FavoriteRepository favoriteRepository = new FavoriteRepository();
    private ListenerRegistration favoritesListener;
    private QuerySnapshot locationsSnapshot;
    private QuerySnapshot favoritesSnapshot;
    private boolean favoritesReady;
    private boolean favoritesFailed;
    private boolean cleaningFavorites;
    private final List<ChargingLocation> allLocations = new ArrayList<>();
    private final Set<String> favoriteIds = new HashSet<>();
    private LocationAdapter adapter;
    private boolean loading;
    private boolean loadFailed;
    private final LocationRepository repository = new LocationRepository();
    private ListenerRegistration locationsListener;

    @NonNull
    @Override
    protected FragmentFindLocationsBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentFindLocationsBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String uid = requireLogin();
        if (uid == null) return;
        setAppBarTitle(getString(R.string.finder_title));
        favoriteIds.clear();
        favoritesReady = false;
        favoritesFailed = false;
        locationsSnapshot = null;
        favoritesSnapshot = null;
        cleaningFavorites = false;
        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();
        adapter = new LocationAdapter(id -> {
            String currentUid = requireLogin();
            if (currentUid == null || !uid.equals(currentUid) || !favoritesReady) return;
            Task<Void> task = favoriteIds.contains(id)
                    ? favoriteRepository.removeFavorite(uid, id)
                    : favoriteRepository.addFavorite(uid, id);
            task.addOnFailureListener(error -> {
                if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
                showToast(R.string.finder_favorite_save_failed);
            });
        }, id -> {
            if (requireLogin() == null) return;
            Bundle arguments = new Bundle();
            arguments.putString("locationId", id);
            navController.navigate(R.id.action_findLocationsFragment_to_locationDetailFragment, arguments);
        });
        getBinding().btnMap.setOnClickListener(v -> {
            if (requireLogin() == null) return;
            FragmentFindLocationsBinding b = getBinding();
            navController.navigate(R.id.action_findLocationsFragment_to_mapFragment,
                    FinderFilters.create(b.etSearch.getText().toString(), b.cbSeat.isChecked(),
                            b.cbAvailable.isChecked(), b.cbFavorites.isChecked()));
        });
        getParentFragmentManager().setFragmentResultListener(
                FinderFilters.RESULT,
                getViewLifecycleOwner(),
                (key, filters) -> {
                    FragmentFindLocationsBinding b = getBinding();
                    b.etSearch.setText(filters.getString(FinderFilters.QUERY, ""));
                    b.cbSeat.setChecked(filters.getBoolean(FinderFilters.SEAT));
                    b.cbAvailable.setChecked(filters.getBoolean(FinderFilters.AVAILABLE));
                    b.cbFavorites.setChecked(filters.getBoolean(FinderFilters.FAVORITES));
                    displayLocations();
                });
        getBinding().rvLocations.setLayoutManager(new LinearLayoutManager(requireContext()));
        getBinding().rvLocations.setAdapter(adapter);
        getBinding().etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                displayLocations();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        getBinding().cbSeat.setOnCheckedChangeListener((button, checked) -> displayLocations());
        getBinding().cbAvailable.setOnCheckedChangeListener((button, checked) -> displayLocations());
        getBinding().cbFavorites.setOnCheckedChangeListener((button, checked) -> displayLocations());
        loading = true;
        loadFailed = false;
        allLocations.clear();
        displayLocations();
        favoritesListener = favoriteRepository.observeFavorites(
            uid,
            (snapshot, error) -> {
                if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
                favoritesFailed = error != null;
                if (error != null) {
                    favoritesReady = false;
                    favoritesSnapshot = null;
                    showToast(R.string.finder_favorites_load_failed);
                } else if (snapshot != null) {
                    favoritesReady = true;
                    favoritesSnapshot = snapshot;
                    favoriteIds.clear();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        favoriteIds.add(document.getId());
                    }
                    cleanStaleFavorites(uid, viewLifecycle);
                }
                displayLocations();
        });
        locationsListener = repository.observeAllLocations(
            (snapshot, error) -> {
                if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
                loading = false;
                loadFailed = error != null;
                if (error != null) {
                    locationsSnapshot = null;
                    showToast(R.string.finder_load_failed);
                } else if (snapshot != null) {
                    locationsSnapshot = snapshot;
                    allLocations.clear();
                    allLocations.addAll(snapshot.toObjects(ChargingLocation.class));
                    cleanStaleFavorites(uid, viewLifecycle);
                }
                displayLocations();
        });
    }

    private void displayLocations() {
        if (adapter == null) return;
        FragmentFindLocationsBinding b = getBinding();
        List<ChargingLocation> filtered = LocationFilter.filter(
                allLocations,
                b.etSearch.getText().toString(),
                b.cbSeat.isChecked(),
                b.cbAvailable.isChecked(),
                b.cbFavorites.isChecked(),
                favoriteIds);
        adapter.setItems(filtered, favoriteIds);

        boolean waiting = loading || (b.cbFavorites.isChecked() && !favoritesReady && !favoritesFailed);
        b.progressLoading.setVisibility(waiting ? View.VISIBLE : View.GONE);
        b.rvLocations.setVisibility(!waiting && !filtered.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvEmpty.setText(loadFailed ? R.string.finder_load_failed
                : favoritesFailed && b.cbFavorites.isChecked()
                ? R.string.finder_favorites_load_failed : R.string.finder_empty);
        b.tvEmpty.setVisibility(!waiting && filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void cleanStaleFavorites(@NonNull String uid, @NonNull Lifecycle viewLifecycle) {
        if (cleaningFavorites || locationsSnapshot == null || favoritesSnapshot == null
                || locationsSnapshot.getMetadata().isFromCache()
                || locationsSnapshot.getMetadata().hasPendingWrites()
                || favoritesSnapshot.getMetadata().isFromCache()
                || favoritesSnapshot.getMetadata().hasPendingWrites()) return;

        cleaningFavorites = true;
        favoriteRepository.removeStaleFavorites(uid, locationsSnapshot, favoritesSnapshot)
                .addOnCompleteListener(task -> {
                    if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
                    cleaningFavorites = false;
                    if (!task.isSuccessful()) showToast(R.string.finder_favorites_cleanup_failed);
                });
    }

    @Override
    public void onDestroyView() {
        if (locationsListener != null) {
            locationsListener.remove();
            locationsListener = null;
        }
        if (favoritesListener != null) {
            favoritesListener.remove();
            favoritesListener = null;
        }
        locationsSnapshot = null;
        favoritesSnapshot = null;
        favoritesReady = false;
        favoriteIds.clear();
        getBinding().rvLocations.setAdapter(null);
        adapter = null;
        super.onDestroyView();
    }
}
