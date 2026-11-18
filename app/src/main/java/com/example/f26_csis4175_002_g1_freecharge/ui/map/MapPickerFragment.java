package com.example.f26_csis4175_002_g1_freecharge.ui.map;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentMapPickerBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.Map;

/**
 * Lets the contributor choose a position by tapping the map.
 * The result is sent back with the Fragment Result API (REQUEST_KEY).
 */
public class MapPickerFragment extends BaseFragment<FragmentMapPickerBinding>
        implements OnMapReadyCallback {

    private static final String TAG = "MapPicker";

    // Result sent back to the caller
    public static final String REQUEST_KEY = "mapPickerRequest";
    public static final String RESULT_LATITUDE = "latitude";
    public static final String RESULT_LONGITUDE = "longitude";

    // Optional arguments: open the map at an existing position
    public static final String ARG_LATITUDE = "initialLatitude";
    public static final String ARG_LONGITUDE = "initialLongitude";

    private static final String STATE_LATITUDE = "pickedLatitude";
    private static final String STATE_LONGITUDE = "pickedLongitude";

    // Street level: used for a chosen position or the device location
    private static final float DEFAULT_ZOOM = 15f;
    // City level: used for the fallback area, so it is not mistaken for the current location
    private static final float DEFAULT_AREA_ZOOM = 12f;
    // Fallback area when the device location is not available (New Westminster)
    private static final LatLng DEFAULT_POSITION =
            new LatLng(49.20354052737663, -122.91268373498946);

    @Nullable
    private GoogleMap map;
    @Nullable
    private Marker marker;
    @Nullable
    private LatLng pickedPosition;

    // Cancels the current-location request when the view is destroyed
    @Nullable
    private CancellationTokenSource locationCancellation;

    // Registered as a field so it is created before the fragment is started.
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    this::onLocationPermissionResult);

    @NonNull
    @Override
    protected FragmentMapPickerBinding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentMapPickerBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setAppBarTitle(getString(R.string.contributor_map_picker_title));

        // Rotation keeps the latest tap; otherwise start from the caller's position, if any
        pickedPosition = readPosition(savedInstanceState, STATE_LATITUDE, STATE_LONGITUDE);
        if (pickedPosition == null) {
            pickedPosition = readPosition(getArguments(), ARG_LATITUDE, ARG_LONGITUDE);
        }
        showPickedPosition();

        getBinding().btnConfirmLocation.setOnClickListener(v -> confirmPosition());

        SupportMapFragment mapFragment =
                (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.mapPicker);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        if (getView() == null) return; // the view was destroyed before the map was ready

        map = googleMap;
        map.getUiSettings().setZoomControlsEnabled(true);

        if (pickedPosition != null) {
            // Edit mode or returning: show the chosen position
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(pickedPosition, DEFAULT_ZOOM));
            placeMarker(pickedPosition);
        } else {
            // Show the fallback area until the device location arrives
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(DEFAULT_POSITION, DEFAULT_AREA_ZOOM));
        }

        map.setOnMapClickListener(this::onMapClicked);

        if (hasLocationPermission()) {
            showMyLocation();
        } else {
            // Request both: on Android 12+ the user can choose approximate or precise location.
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pickedPosition != null) {
            outState.putDouble(STATE_LATITUDE, pickedPosition.latitude);
            outState.putDouble(STATE_LONGITUDE, pickedPosition.longitude);
        }
    }

    @Override
    public void onDestroyView() {
        if (locationCancellation != null) {
            locationCancellation.cancel();
            locationCancellation = null;
        }
        // Release map objects that belong to the destroyed view
        if (map != null) {
            map.setOnMapClickListener(null);
        }
        map = null;
        marker = null;
        super.onDestroyView();
    }

    /*
     * Current location
     */
    private void onLocationPermissionResult(@NonNull Map<String, Boolean> result) {
        if (hasLocationPermission()) {
            showMyLocation();
        } else {
            showToast(R.string.contributor_map_location_permission_denied);
        }
    }

    /** True when either precise or approximate location is allowed. */
    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Shows the blue dot and moves the camera to the device location when nothing is chosen yet.
     * Order: current location -> last known location -> stay on the fallback area.
     */
    @SuppressLint("MissingPermission") // checked by hasLocationPermission()
    private void showMyLocation() {
        if (map == null || !hasLocationPermission()) return;

        map.setMyLocationEnabled(true); // blue dot and the my-location button

        // Keep an existing selection in view; only move the camera when nothing is chosen yet.
        if (pickedPosition != null) return;

        locationCancellation = new CancellationTokenSource();
        LocationServices.getFusedLocationProviderClient(requireContext())
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        locationCancellation.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        moveCameraToDevice(location.getLatitude(), location.getLongitude());
                    } else {
                        showLastKnownLocation(); // current location unavailable
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Could not get the current location", e);
                    showLastKnownLocation();
                });
    }

    @SuppressLint("MissingPermission") // only called after the permission check
    private void showLastKnownLocation() {
        if (getView() == null || !hasLocationPermission()) return;

        LocationServices.getFusedLocationProviderClient(requireContext())
                .getLastLocation()
                .addOnSuccessListener(location -> {
                    // null: stay on the fallback area
                    if (location != null) {
                        moveCameraToDevice(location.getLatitude(), location.getLongitude());
                    }
                })
                .addOnFailureListener(e -> Log.w(TAG, "Could not get the last known location", e));
    }

    private void moveCameraToDevice(double latitude, double longitude) {
        // The view may be gone, or the user may have tapped the map while waiting
        if (map == null || pickedPosition != null) return;
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                new LatLng(latitude, longitude), DEFAULT_ZOOM));
    }

    private void onMapClicked(@NonNull LatLng position) {
        pickedPosition = position;
        placeMarker(position);
        showPickedPosition();
    }

    private void placeMarker(@NonNull LatLng position) {
        if (map == null) return;
        if (marker == null) {
            marker = map.addMarker(new MarkerOptions().position(position));
        } else {
            marker.setPosition(position);
        }
    }

    private void showPickedPosition() {
        FragmentMapPickerBinding binding = getBinding();
        if (pickedPosition == null) {
            binding.tvPickedLocation.setText(R.string.contributor_map_picker_hint);
            binding.btnConfirmLocation.setEnabled(false);
        } else {
            binding.tvPickedLocation.setText(getString(R.string.contributor_location_coordinates,
                    pickedPosition.latitude, pickedPosition.longitude));
            binding.btnConfirmLocation.setEnabled(true);
        }
    }

    private void confirmPosition() {
        if (pickedPosition == null) return;

        Bundle result = new Bundle();
        result.putDouble(RESULT_LATITUDE, pickedPosition.latitude);
        result.putDouble(RESULT_LONGITUDE, pickedPosition.longitude);
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);

        navController.popBackStack();
    }

    @Nullable
    private static LatLng readPosition(@Nullable Bundle bundle,
                                       @NonNull String latitudeKey,
                                       @NonNull String longitudeKey) {
        if (bundle == null || !bundle.containsKey(latitudeKey) || !bundle.containsKey(longitudeKey)) {
            return null;
        }
        return new LatLng(bundle.getDouble(latitudeKey), bundle.getDouble(longitudeKey));
    }
}