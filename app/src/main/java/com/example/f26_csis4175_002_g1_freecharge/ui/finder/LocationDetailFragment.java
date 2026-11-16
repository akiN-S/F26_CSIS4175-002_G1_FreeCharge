package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentLocationDetailBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;

/** Details for sample locations until live location reads are connected. */
public class LocationDetailFragment extends BaseFragment<FragmentLocationDetailBinding> {
    public static final String ARG_FAVORITE = "isFavorite";
    public static final String RESULT_FAVORITE = "finderFavoriteChanged";
    private ChargingLocation location;
    private boolean favorite;
    private boolean favoriteInitialized;

    @NonNull
    @Override
    protected FragmentLocationDetailBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentLocationDetailBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (requireLogin() == null) return;
        setAppBarTitle(getString(R.string.finder_detail_title));
        Bundle arguments = getArguments();
        String id = arguments == null ? null : arguments.getString("locationId");
        location = SampleLocations.find(requireContext(), id);
        FragmentLocationDetailBinding b = getBinding();
        if (location == null) {
            b.detailContent.setVisibility(View.GONE);
            b.tvMissing.setVisibility(View.VISIBLE);
            return;
        }
        if (!favoriteInitialized) {
            favorite = savedInstanceState != null ? savedInstanceState.getBoolean(ARG_FAVORITE)
                    : arguments.getBoolean(ARG_FAVORITE);
            favoriteInitialized = true;
        }
        b.tvName.setText(location.getPlaceName());
        b.tvAddress.setText(location.getAddress());
        b.tvNeighbourhood.setText(location.getNeighbourhood());
        b.tvDescription.setText(location.getDescription());
        b.tvSeat.setText(location.getHasSeat() ? R.string.finder_seat_yes : R.string.finder_seat_no);
        b.tvAvailability.setText(location.isAvailable()
                ? R.string.finder_available : R.string.finder_unavailable);
        updateFavorite();
        b.btnFavorite.setOnClickListener(v -> {
            if (requireLogin() == null) return;
            favorite = !favorite;
            updateFavorite();
            Bundle result = new Bundle();
            result.putString("locationId", location.getId());
            result.putBoolean(ARG_FAVORITE, favorite);
            getParentFragmentManager().setFragmentResult(RESULT_FAVORITE, result);
        });
        b.btnWorking.setOnClickListener(v -> openFeedback(OutletFeedback.Type.WORKING));
        b.btnNotWorking.setOnClickListener(v -> openFeedback(OutletFeedback.Type.NOT_WORKING));
        b.btnReport.setOnClickListener(v -> openFeedback(OutletFeedback.Type.WRONG_INFORMATION));
    }

    private void updateFavorite() {
        getBinding().btnFavorite.setText(favorite ? R.string.finder_star_on : R.string.finder_star_off);
        getBinding().btnFavorite.setContentDescription(getString(favorite
                ? R.string.finder_remove_favorite : R.string.finder_add_favorite, location.getPlaceName()));
    }

    private void openFeedback(@NonNull OutletFeedback.Type type) {
        if (requireLogin() == null) return;
        Bundle arguments = new Bundle();
        arguments.putString("locationId", location.getId());
        arguments.putString("feedbackType", type.name());
        arguments.putBoolean("sampleMode", true);
        navController.navigate(R.id.action_locationDetailFragment_to_submitFeedbackFragment, arguments);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(ARG_FAVORITE, favorite);
    }

    @Override
    public void onDestroyView() {
        location = null;
        super.onDestroyView();
    }
}
