package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FavoriteRepository;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentLocationDetailBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.ui.feedback.SubmitFeedbackFragment;
import com.example.f26_csis4175_002_g1_freecharge.util.PhotoLoader;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

/** Loads one Firestore location using its navigation argument. */
public class LocationDetailFragment extends BaseFragment<FragmentLocationDetailBinding> {
    private final FavoriteRepository favoriteRepository = new FavoriteRepository();
    private ListenerRegistration favoritesListener;
    private final LocationRepository repository = new LocationRepository();
    private ChargingLocation location;
    private boolean favorite;
    private boolean favoritesReady;
    private String authenticatedUid;

    @NonNull
    @Override
    protected FragmentLocationDetailBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentLocationDetailBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String uid = requireLogin();
        if (uid == null) return;
        authenticatedUid = uid;
        setAppBarTitle(getString(R.string.finder_detail_title));
        Bundle arguments = getArguments();
        String id = arguments == null ? null : arguments.getString("locationId");

        FragmentLocationDetailBinding b = getBinding();
        b.detailContent.setVisibility(View.GONE);
        b.tvMissing.setVisibility(View.GONE);
        if (id == null || id.trim().isEmpty() || id.contains("/")) {
            showUnavailable(R.string.finder_detail_missing);
            return;
        }
        favorite = false;
        favoritesReady = false;
        b.progressLoading.setVisibility(View.VISIBLE);

        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();
        favoritesListener = favoriteRepository.observeFavorites(
            uid,
            (snapshot, error) -> {
                if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
                if (error != null) {
                    favoritesReady = false;
                    showToast(R.string.finder_favorites_load_failed);
                } else if (snapshot != null) {
                    favoritesReady = true;
                    favorite = false;
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        if (id.equals(document.getId())) {
                            favorite = true;
                            break;
                        }
                    }
                }
                if (location != null) updateFavorite();
        });
        repository.getLocation(id).addOnCompleteListener(task -> {
            if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
            b.progressLoading.setVisibility(View.GONE);
            if (!task.isSuccessful()) {
                showUnavailable(R.string.finder_detail_load_failed);
                showToast(R.string.finder_detail_load_failed);
                return;
            }
            if (!task.getResult().exists()) {
                showUnavailable(R.string.finder_detail_missing);
                return;
            }
            location = task.getResult().toObject(ChargingLocation.class);
            if (location == null) {
                showUnavailable(R.string.finder_detail_missing);
                return;
            }
            displayLocation();
            bindWalkingDirections(task.getResult());
        });
    }

    private void showUnavailable(@androidx.annotation.StringRes int message) {
        getBinding().detailContent.setVisibility(View.GONE);
        getBinding().tvMissing.setText(message);
        getBinding().tvMissing.setVisibility(View.VISIBLE);
    }

    private void displayLocation() {
        FragmentLocationDetailBinding b = getBinding();
        b.detailContent.setVisibility(View.VISIBLE);
        displayPhoto(b);
        b.tvName.setText(location.getPlaceName());
        b.tvAddress.setText(location.getAddress());
        b.tvNeighbourhood.setText(location.getNeighbourhood());
        b.tvDescription.setText(location.getDescription());
        b.tvSeat.setText(location.getHasSeat()
                ? R.string.finder_seat_yes
                : R.string.finder_seat_no);
        b.tvAvailability.setText(location.isAvailable()
                ? R.string.finder_available
                : R.string.finder_unavailable);
        updateFavorite();
        b.btnFavorite.setOnClickListener(v -> {
            String uid = requireLogin();
            if (uid == null || !uid.equals(authenticatedUid) || !favoritesReady || location == null) return;
            Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();
            Task<Void> task = favorite
                    ? favoriteRepository.removeFavorite(uid, location.getId())
                    : favoriteRepository.addFavorite(uid, location.getId());
            task.addOnFailureListener(error -> {
                if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
                showToast(R.string.finder_favorite_save_failed);
            });
        });
        b.btnWorking.setOnClickListener(v -> openFeedback(OutletFeedback.Type.WORKING));
        b.btnNotWorking.setOnClickListener(v -> openFeedback(OutletFeedback.Type.NOT_WORKING));
        b.btnReport.setOnClickListener(v -> openFeedback(OutletFeedback.Type.WRONG_INFORMATION));
    }

    private void displayPhoto(@NonNull FragmentLocationDetailBinding b) {
        String photoUrl = location.getPhotoUrl();
        boolean useDefault = photoUrl == null || photoUrl.trim().isEmpty();
        b.defaultPhotoLabel.setVisibility(useDefault ? View.VISIBLE : View.GONE);
        if (useDefault) {
            PhotoLoader.load(b.locationPhoto.ivPhoto, null);
            b.locationPhoto.ivPhoto.setImageResource(R.drawable.default_outlet_photo);
            b.locationPhoto.ivPhoto.setContentDescription(
                    getString(R.string.finder_default_photo_description));
            return;
        }
        b.locationPhoto.ivPhoto.setContentDescription(
                getString(R.string.finder_photo_description, location.getPlaceName()));
        PhotoLoader.load(b.locationPhoto.ivPhoto, photoUrl);
    }

    private void bindWalkingDirections(@NonNull DocumentSnapshot snapshot) {
        Object storedLatitude = snapshot.get(ChargingLocation.FIELD_LATITUDE);
        Object storedLongitude = snapshot.get(ChargingLocation.FIELD_LONGITUDE);
        if (!(storedLatitude instanceof Number) || !(storedLongitude instanceof Number)) return;

        double latitude = ((Number) storedLatitude).doubleValue();
        double longitude = ((Number) storedLongitude).doubleValue();
        if (!(Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180)) return;

        FragmentLocationDetailBinding b = getBinding();
        b.btnWalkingDirections.setOnClickListener(v -> openWalkingDirections(latitude, longitude));
        b.btnWalkingDirections.setVisibility(View.VISIBLE);
    }

    private void openWalkingDirections(double latitude, double longitude) {
        if (requireLogin() == null) return;
        Uri directions = Uri.parse("https://www.google.com/maps/dir/").buildUpon()
                .appendQueryParameter("api", "1")
                .appendQueryParameter("destination", latitude + "," + longitude)
                .appendQueryParameter("travelmode", "walking")
                .build();
        Intent intent = new Intent(Intent.ACTION_VIEW, directions);
        intent.setPackage("com.google.android.apps.maps");
        try {
            startActivity(intent);
            return;
        } catch (ActivityNotFoundException ignored) {
            intent.setPackage(null);
        }
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            showToast(R.string.finder_walking_directions_failed);
        }
    }

    private void updateFavorite() {
        getBinding().btnFavorite.setEnabled(favoritesReady);
        getBinding().btnFavorite.setText(favorite ? R.string.finder_star_on : R.string.finder_star_off);
        getBinding().btnFavorite.setContentDescription(getString(favorite
                ? R.string.finder_remove_favorite : R.string.finder_add_favorite, location.getPlaceName()));
    }

    private void openFeedback(@NonNull OutletFeedback.Type type) {
        if (requireLogin() == null) return;
        Bundle arguments = new Bundle();
        arguments.putString(SubmitFeedbackFragment.ARG_LOCATION_ID, location.getId());
        arguments.putString(SubmitFeedbackFragment.ARG_FEEDBACK_TYPE, type.name());
        navController.navigate(R.id.action_locationDetailFragment_to_submitFeedbackFragment, arguments);
    }

    @Override
    public void onDestroyView() {
        if (favoritesListener != null) {
            favoritesListener.remove();
            favoritesListener = null;
        }
        PhotoLoader.load(getBinding().locationPhoto.ivPhoto, null);
        favoritesReady = false;
        authenticatedUid = null;
        location = null;
        super.onDestroyView();
    }
}
