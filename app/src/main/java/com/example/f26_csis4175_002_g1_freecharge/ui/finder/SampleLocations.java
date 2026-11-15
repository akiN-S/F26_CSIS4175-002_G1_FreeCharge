package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import java.util.ArrayList;
import java.util.List;

/** Shared fixtures for the Finder prototype. Never saved to Firebase. */
public final class SampleLocations {
    private SampleLocations() {}

    @NonNull
    public static List<ChargingLocation> create(@NonNull Context context) {
        List<ChargingLocation> locations = new ArrayList<>();
        locations.add(sample(context, "sample-library", R.string.finder_sample_library,
                R.string.finder_sample_library_address, R.string.finder_sample_downtown, true, true));
        locations.add(sample(context, "sample-centre", R.string.finder_sample_centre,
                R.string.finder_sample_centre_address, R.string.finder_sample_uptown, true, false));
        locations.add(sample(context, "sample-lobby", R.string.finder_sample_lobby,
                R.string.finder_sample_lobby_address, R.string.finder_sample_downtown, false, true));
        return locations;
    }

    @Nullable
    public static ChargingLocation find(@NonNull Context context, @Nullable String id) {
        for (ChargingLocation location : create(context)) {
            if (location.getId().equals(id)) return location;
        }
        return null;
    }

    @NonNull
    private static ChargingLocation sample(@NonNull Context context, @NonNull String id,
            @StringRes int name, @StringRes int address, @StringRes int neighbourhood,
            boolean seat, boolean available) {
        ChargingLocation location = new ChargingLocation();
        location.setId(id);
        location.setPlaceName(context.getString(name));
        location.setAddress(context.getString(address));
        location.setNeighbourhood(context.getString(neighbourhood));
        location.setDescription(context.getString(R.string.finder_sample_description));
        location.setHasSeat(seat);
        location.setAvailable(available);
        return location;
    }
}
