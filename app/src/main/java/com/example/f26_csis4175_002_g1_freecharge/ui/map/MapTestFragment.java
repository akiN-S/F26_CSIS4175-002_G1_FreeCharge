package com.example.f26_csis4175_002_g1_freecharge.ui.map;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentMapTestBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

/** Manual smoke test: SDK readiness alone does not confirm tile loading. */
public class MapTestFragment extends BaseFragment<FragmentMapTestBinding> {
    private GoogleMap map;

    @NonNull
    @Override
    protected FragmentMapTestBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentMapTestBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (requireLogin() == null) return;
        setAppBarTitle(getString(R.string.map_test_title));
        getBinding().btnBack.setOnClickListener(v -> navController.popBackStack());
        LifecycleOwner owner = getViewLifecycleOwner();
        SupportMapFragment fragment = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.testMap);
        if (fragment == null) return;
        fragment.getMapAsync(googleMap -> {
            if (owner.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) return;
            map = googleMap;
            getBinding().mapStatus.setText(R.string.map_test_ready);
            LatLng position = new LatLng(49.2057, -122.9110);
            googleMap.clear();
            googleMap.addMarker(new MarkerOptions().position(position)
                    .title(getString(R.string.map_test_marker)));
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 14f));
            googleMap.setOnMapLoadedCallback(() -> {
                if (owner.getLifecycle().getCurrentState() != Lifecycle.State.DESTROYED) {
                    getBinding().mapStatus.setText(R.string.map_test_loaded);
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        if (map != null) {
            map.setOnMapLoadedCallback(null);
            map = null;
        }
        super.onDestroyView();
    }
}
