package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.os.Bundle;
import androidx.annotation.NonNull;

/** Navigation state shared by Finder map and list. Contains no cached location data. */
public final class FinderFilters {
    public static final String RESULT = "finderFiltersChanged";
    public static final String QUERY = "finderQuery";
    public static final String SEAT = "finderSeat";
    public static final String AVAILABLE = "finderAvailable";
    public static final String FAVORITES = "finderFavoritesOnly";

    private FinderFilters() {}

    @NonNull
    public static Bundle create(@NonNull String query, boolean seat,
                                boolean available, boolean favorites) {
        Bundle result = new Bundle();
        result.putString(QUERY, query);
        result.putBoolean(SEAT, seat);
        result.putBoolean(AVAILABLE, available);
        result.putBoolean(FAVORITES, favorites);
        return result;
    }
}
