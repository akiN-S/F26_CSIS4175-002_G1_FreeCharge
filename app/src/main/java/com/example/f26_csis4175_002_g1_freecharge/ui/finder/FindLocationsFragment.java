package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.google.firebase.firestore.ListenerRegistration;
import androidx.lifecycle.Lifecycle;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentFindLocationsBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.util.LocationFilter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Live Firestore locations; favourite selections are not yet persisted. */
public class FindLocationsFragment extends BaseFragment<FragmentFindLocationsBinding> {
    private static final String STATE_FAVORITES = "finderFavorites";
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
        }, id -> {
            if (requireLogin() == null) return;
            Bundle arguments = new Bundle();
            arguments.putString("locationId", id);
            arguments.putBoolean(LocationDetailFragment.ARG_FAVORITE, favoriteIds.contains(id));
            navController.navigate(R.id.action_findLocationsFragment_to_locationDetailFragment, arguments);
        });
        getParentFragmentManager().setFragmentResultListener(
                LocationDetailFragment.RESULT_FAVORITE, getViewLifecycleOwner(), (key, result) -> {
                    String id = result.getString("locationId");
                    if (id == null) return;
                    if (result.getBoolean(LocationDetailFragment.ARG_FAVORITE)) favoriteIds.add(id);
                    else favoriteIds.remove(id);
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
        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();
        locationsListener = repository.observeAllLocations((snapshot, error) -> {
            if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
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
        b.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        b.rvLocations.setVisibility(!loading && !filtered.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvEmpty.setText(loadFailed ? R.string.finder_load_failed : R.string.finder_empty);
        b.tvEmpty.setVisibility(!loading && filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_FAVORITES, new ArrayList<>(favoriteIds));
    }

    @Override
    public void onDestroyView() {
        if (locationsListener != null) {
            locationsListener.remove();
            locationsListener = null;
        }
        getBinding().rvLocations.setAdapter(null);
        adapter = null;
        super.onDestroyView();
    }
}
