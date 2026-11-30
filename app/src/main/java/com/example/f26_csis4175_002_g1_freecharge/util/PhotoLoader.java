package com.example.f26_csis4175_002_g1_freecharge.util;

import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;

/**
 * Loads a location photo (Firebase Storage download URL) into an ImageView.
 * Shared by contributor and finder screens (DESIGN.md 11.2).
 */
public final class PhotoLoader {

    private PhotoLoader() {
        // utility class
    }

    /**
     * Shows the photo at photoUrl. Glide handles caching, resizing, and cancels the
     * request automatically when the ImageView's screen is destroyed.
     */
    public static void load(@NonNull ImageView imageView, @Nullable String photoUrl) {
        if (photoUrl == null || photoUrl.isEmpty()) {
            Glide.with(imageView).clear(imageView); // also cancels a pending load
            imageView.setImageDrawable(null);
            return;
        }
        Glide.with(imageView)
                .load(photoUrl)
                .centerCrop()
                .into(imageView);
    }
}