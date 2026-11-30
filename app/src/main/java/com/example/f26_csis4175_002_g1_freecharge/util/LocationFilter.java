package com.example.f26_csis4175_002_g1_freecharge.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Client-side location search and filtering. */
public final class LocationFilter {

    private LocationFilter() {
        // Utility class; no instances needed.
    }

    /**
     * Returns locations matching the query and every enabled filter, in input order.
     * A null or blank query imposes no text restriction. The input is not modified.
     */
    @NonNull
    public static List<ChargingLocation> filter(
            @NonNull List<ChargingLocation> locations,
            @Nullable String query,
            boolean seatOnly,
            boolean availableOnly,
            boolean favoritesOnly,
            @NonNull Set<String> favoriteIds) {
        String normalizedQuery = query == null
                ? ""
                : query.trim().toLowerCase(Locale.ROOT);

        List<ChargingLocation> result = new ArrayList<>();
        for (ChargingLocation location : locations) {
            if (seatOnly && !location.getHasSeat()) {
                continue;
            }
            if (availableOnly && !location.isAvailable()) {
                continue;
            }
            if (favoritesOnly && !favoriteIds.contains(location.getId())) {
                continue;
            }

            boolean matchesSearch = normalizedQuery.isEmpty()
                    || contains(location.getPlaceName(), normalizedQuery)
                    || contains(location.getAddress(), normalizedQuery)
                    || contains(location.getNeighbourhood(), normalizedQuery);
            if (matchesSearch) {
                result.add(location);
            }
        }
        return result;
    }

    private static boolean contains(
            @Nullable String value,
            @NonNull String normalizedQuery) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }
}
