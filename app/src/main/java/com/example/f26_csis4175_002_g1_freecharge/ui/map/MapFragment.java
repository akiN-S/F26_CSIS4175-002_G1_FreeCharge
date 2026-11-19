package com.example.f26_csis4175_002_g1_freecharge.ui.map;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FavoriteRepository;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentMapBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.ui.finder.FinderFilters;
import com.example.f26_csis4175_002_g1_freecharge.util.LocationFilter;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Finder map using basic Maps SDK features and client-side filtering. */
public class MapFragment extends BaseFragment<FragmentMapBinding> {
    private static final String STATE_CAMERA = "finderMapCamera";
    private static final float LOCATION_ZOOM = 14f;
    private final LocationRepository locations = new LocationRepository();
    private final FavoriteRepository favorites = new FavoriteRepository();
    private final List<ChargingLocation> allLocations = new ArrayList<>();
    private final Set<String> favoriteIds = new HashSet<>();
    private ListenerRegistration locationsListener;
    private ListenerRegistration favoritesListener;
    private GoogleMap map;
    private CameraPosition camera;
    private Bundle filterState;
    private boolean loading;
    private boolean loadFailed;
    private boolean favoritesReady;
    private boolean favoritesFailed;

    @NonNull
    @Override
    protected FragmentMapBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentMapBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String uid = requireLogin();
        if (uid == null) return;
        setAppBarTitle(getString(R.string.finder_map_title));
        FragmentMapBinding b = getBinding();
        Bundle filters = savedInstanceState != null ? savedInstanceState
                : filterState != null ? filterState : getArguments();
        if (filters != null) {
            b.etSearch.setText(filters.getString(FinderFilters.QUERY, ""));
            b.cbSeat.setChecked(filters.getBoolean(FinderFilters.SEAT));
            b.cbAvailable.setChecked(filters.getBoolean(FinderFilters.AVAILABLE));
            b.cbFavorites.setChecked(filters.getBoolean(FinderFilters.FAVORITES));
        }
        if (savedInstanceState != null) camera = savedInstanceState.getParcelable(STATE_CAMERA);
        loading = true;
        loadFailed = false;
        favoritesReady = false;
        favoritesFailed = false;
        allLocations.clear();
        favoriteIds.clear();
        Lifecycle lifecycle = getViewLifecycleOwner().getLifecycle();
        b.btnList.setOnClickListener(v -> {
            if (requireLogin() == null) return;
            navController.popBackStack();
        });
        b.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                displayLocations();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        b.cbSeat.setOnCheckedChangeListener((button, checked) -> displayLocations());
        b.cbAvailable.setOnCheckedChangeListener((button, checked) -> displayLocations());
        b.cbFavorites.setOnCheckedChangeListener((button, checked) -> displayLocations());
        displayLocations();
        SupportMapFragment child = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.finderMap);
        if (child == null) {
            b.tvStatus.setText(R.string.finder_map_failed);
            b.tvStatus.setVisibility(View.VISIBLE);
            b.progressLoading.setVisibility(View.GONE);
            return;
        }
        child.getMapAsync(googleMap -> {
            if (lifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
            map = googleMap;
            if (camera != null) map.moveCamera(CameraUpdateFactory.newCameraPosition(camera));
            map.setOnInfoWindowClickListener(marker -> {
                if (requireLogin() == null || !(marker.getTag() instanceof String)) return;
                Bundle arguments = new Bundle();
                arguments.putString("locationId", (String) marker.getTag());
                navController.navigate(R.id.action_mapFragment_to_locationDetailFragment, arguments);
            });
            displayLocations();
            b.mapContainer.post(() -> {
                if (lifecycle.getCurrentState() != Lifecycle.State.DESTROYED) displayLocations();
            });
        });
        locationsListener = locations.observeAllLocations((snapshot, error) -> {
            if (lifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
            loading = false;
            loadFailed = error != null;
            if (error != null) {
                showToast(R.string.finder_load_failed);
            } else if (snapshot != null) {
                allLocations.clear();
                allLocations.addAll(snapshot.toObjects(ChargingLocation.class));
            }
            displayLocations();
        });
        favoritesListener = favorites.observeFavorites(uid, (snapshot, error) -> {
            if (lifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
            favoritesFailed = error != null;
            if (error != null) {
                favoritesReady = false;
                showToast(R.string.finder_favorites_load_failed);
            } else if (snapshot != null) {
                favoritesReady = true;
                favoriteIds.clear();
                for (DocumentSnapshot document : snapshot.getDocuments()) favoriteIds.add(document.getId());
            }
            displayLocations();
        });
    }

    private void displayLocations() {
        FragmentMapBinding b = getBinding();
        List<ChargingLocation> filtered = LocationFilter.filter(allLocations,
                b.etSearch.getText().toString(), b.cbSeat.isChecked(),
                b.cbAvailable.isChecked(), b.cbFavorites.isChecked(), favoriteIds);
        boolean waiting = loading || map == null
                || (b.cbFavorites.isChecked() && !favoritesReady && !favoritesFailed);
        b.progressLoading.setVisibility(waiting ? View.VISIBLE : View.GONE);
        int markerCount = 0;
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        LatLng first = null;
        if (map != null) {
            map.clear();
            for (ChargingLocation location : filtered) {
                double latitude = location.getLatitude();
                double longitude = location.getLongitude();
                if (Double.isNaN(latitude) || Double.isNaN(longitude)
                        || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) continue;
                LatLng point = new LatLng(latitude, longitude);
                Marker marker = map.addMarker(new MarkerOptions().position(point)
                        .title(location.getPlaceName()).snippet(location.getAddress()));
                if (marker == null) continue;
                marker.setTag(location.getId());
                bounds.include(point);
                first = point;
                markerCount++;
            }
            if (camera == null && first != null && b.mapContainer.getWidth() > 0
                    && b.mapContainer.getHeight() > 0) {
                // Frame the first results once; later snapshots preserve the user's camera.
                if (markerCount == 1) {
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(first, LOCATION_ZOOM));
                } else {
                    map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(),
                            b.mapContainer.getWidth(), b.mapContainer.getHeight(),
                            getResources().getDimensionPixelSize(R.dimen.space_l)));
                }
                camera = map.getCameraPosition();
            }
        }
        b.tvStatus.setText(loadFailed ? R.string.finder_load_failed
                : favoritesFailed && b.cbFavorites.isChecked() ? R.string.finder_favorites_load_failed
                : R.string.finder_empty);
        b.tvStatus.setVisibility(!waiting && (loadFailed
                || (favoritesFailed && b.cbFavorites.isChecked()) || markerCount == 0)
                ? View.VISIBLE : View.GONE);
        filterState = currentFilters();
        getParentFragmentManager().setFragmentResult(FinderFilters.RESULT, filterState);
    }

    @NonNull
    private Bundle currentFilters() {
        FragmentMapBinding b = getBinding();
        return FinderFilters.create(b.etSearch.getText().toString(), b.cbSeat.isChecked(),
                b.cbAvailable.isChecked(), b.cbFavorites.isChecked());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (getView() != null) filterState = currentFilters();
        if (filterState != null) outState.putAll(filterState);
        if (map != null) camera = map.getCameraPosition();
        outState.putParcelable(STATE_CAMERA, camera);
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
        if (map != null) {
            camera = map.getCameraPosition();
            map.setOnInfoWindowClickListener(null);
            map.setOnMapLoadedCallback(null);
            map = null;
        }
        allLocations.clear();
        favoriteIds.clear();
        super.onDestroyView();
    }
}
