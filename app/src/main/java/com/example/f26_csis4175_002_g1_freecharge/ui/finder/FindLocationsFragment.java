package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentFindLocationsBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.util.LocationFilter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Sample-data prototype; favourite selections are not persisted to Firebase. */
public class FindLocationsFragment extends BaseFragment<FragmentFindLocationsBinding> {
    private static final String STATE_FAVORITES = "finderFavorites";
    private final List<ChargingLocation> allLocations = new ArrayList<>();
    private final Set<String> favoriteIds = new HashSet<>();
    private LocationAdapter adapter;
    private boolean loading;

    @NonNull
    @Override
    protected FragmentFindLocationsBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentFindLocationsBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (requireLogin() == null) return;
        setAppBarTitle(getString(R.string.finder_title));
        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList(STATE_FAVORITES);
            favoriteIds.clear();
            if (saved != null) favoriteIds.addAll(saved);
        }
        adapter = new LocationAdapter(id -> {
            if (requireLogin() == null) return;
            if (!favoriteIds.add(id)) favoriteIds.remove(id);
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
        displayLocations();
        // Schedule sample loading after setup, without an artificial network delay.
        view.post(() -> {
            if (getView() != view) return;
            loadSamples();
            loading = false;
            displayLocations();
        });
    }

    private void loadSamples() {
        allLocations.clear();
        allLocations.add(sample("sample-library", R.string.finder_sample_library,
                R.string.finder_sample_library_address, R.string.finder_sample_downtown, true, true));
        allLocations.add(sample("sample-centre", R.string.finder_sample_centre,
                R.string.finder_sample_centre_address, R.string.finder_sample_uptown, true, false));
        allLocations.add(sample("sample-lobby", R.string.finder_sample_lobby,
                R.string.finder_sample_lobby_address, R.string.finder_sample_downtown, false, true));
    }

    @NonNull
    private ChargingLocation sample(@NonNull String id, @StringRes int name,
                                    @StringRes int address, @StringRes int neighbourhood,
                                    boolean seat, boolean available) {
        ChargingLocation location = new ChargingLocation();
        location.setId(id);
        location.setPlaceName(getString(name));
        location.setAddress(getString(address));
        location.setNeighbourhood(getString(neighbourhood));
        location.setHasSeat(seat);
        location.setAvailable(available);
        return location;
    }

    private void displayLocations() {
        if (adapter == null) return;
        FragmentFindLocationsBinding b = getBinding();
        List<ChargingLocation> filtered = LocationFilter.filter(allLocations,
                b.etSearch.getText().toString(), b.cbSeat.isChecked(),
                b.cbAvailable.isChecked(), b.cbFavorites.isChecked(), favoriteIds);
        adapter.setItems(filtered, favoriteIds);
        b.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        b.rvLocations.setVisibility(!loading && !filtered.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvEmpty.setVisibility(!loading && filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_FAVORITES, new ArrayList<>(favoriteIds));
    }

    @Override
    public void onDestroyView() {
        getBinding().rvLocations.setAdapter(null);
        adapter = null;
        super.onDestroyView();
    }
}
