package com.example.f26_csis4175_002_g1_freecharge.ui.contributor;

import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.PhotoStorageRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentAddEditLocationBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.util.PhotoValidator;

public class AddEditLocationFragment extends BaseFragment<FragmentAddEditLocationBinding> {

    private static final String TAG = "AddEditLocation";
    private static final String STATE_PHOTO_URI = "selectedPhotoUri";
    private static final String DEFAULT_PHOTO_MIME_TYPE = "image/jpeg";
    private static final String IMAGE_MIME_FILTER = "image/*";

    // TODO: Replace with the position picked in MapPickerFragment.
    private static final double TEMP_LATITUDE = 49.20354052737663;
    private static final double TEMP_LONGITUDE = -122.91268373498946;

    private final LocationRepository locationRepository = new LocationRepository();
    private final PhotoStorageRepository photoStorageRepository = new PhotoStorageRepository();

    /** Photo chosen in the picker. Uploaded only when the user taps Save. */
    @Nullable
    private Uri selectedPhotoUri;

    // Registered as a field so it is created before the fragment is started.
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    // Fallback for devices without the system photo picker (ACTION_GET_CONTENT).
    private final ActivityResultLauncher<String> getContentLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPhotoPicked);

    @NonNull
    @Override
    protected FragmentAddEditLocationBinding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentAddEditLocationBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setAppBarTitle(getString(R.string.contributor_add_location_title));

        FragmentAddEditLocationBinding binding = getBinding();
        binding.tvSelectedLocation.setText(getString(
                R.string.contributor_location_coordinates, TEMP_LATITUDE, TEMP_LONGITUDE));

        // Restore the chosen photo after rotation
        if (savedInstanceState != null) {
            String savedUri = savedInstanceState.getString(STATE_PHOTO_URI);
            if (savedUri != null) {
                selectedPhotoUri = Uri.parse(savedUri);
            }
        }
        if (selectedPhotoUri != null) {
            binding.ivPhotoPreview.setImageURI(selectedPhotoUri);
        }

        // TODO: Enable when MapPickerFragment is implemented.
        binding.btnPickLocation.setEnabled(false);

        binding.btnSelectPhoto.setOnClickListener(v -> openPhotoPicker());

        binding.btnSaveLocation.setOnClickListener(v -> saveLocation());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedPhotoUri != null) {
            outState.putString(STATE_PHOTO_URI, selectedPhotoUri.toString());
        }
    }

    /*
     * Photo picker
     */
    private void openPhotoPicker() {
        try {
            pickPhotoLauncher.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        } catch (ActivityNotFoundException e) {
            // Some devices and emulator images have no system photo picker.
            Log.w(TAG, "Photo picker not available. Falling back to GET_CONTENT.", e);
            try {
                getContentLauncher.launch(IMAGE_MIME_FILTER);
            } catch (ActivityNotFoundException fallbackError) {
                Log.w(TAG, "No app can pick an image", fallbackError);
                showToast(R.string.photo_picker_unavailable);
            }
        }
    }

    private void onPhotoPicked(@Nullable Uri uri) {
        if (uri == null) return; // The user closed the picker without choosing

        PhotoValidator.Result result =
                PhotoValidator.validate(requireContext().getContentResolver(), uri);
        switch (result) {
            case NOT_IMAGE:
                showToast(R.string.photo_error_not_image);
                return;
            case TOO_LARGE:
                showToast(R.string.photo_error_too_large);
                return;
            case UNREADABLE:
                showToast(R.string.photo_error_unreadable);
                return;
            case VALID:
            default:
                break;
        }

        selectedPhotoUri = uri;
        if (getView() != null) {
            getBinding().ivPhotoPreview.setImageURI(uri);
        }
    }

    /*
     * Save
     * Add location: generate ID -> upload photo -> write document -> delete photo if the write fails.
     */
    private void saveLocation() {
        String uid = requireLogin();
        if (uid == null) return;

        ChargingLocation location = buildLocationFromForm(uid);
        if (location == null) return; // validation failed

        String locationId = locationRepository.newLocationId();

        getBinding().btnSaveLocation.setEnabled(false); // prevent double taps
        showLoading();

        if (selectedPhotoUri == null) {
            writeLocation(locationId, location, false); // photo is optional
        } else {
            uploadPhotoThenWrite(locationId, location, selectedPhotoUri);
        }
    }

    /** Returns null and shows field errors when required fields are empty. */
    @Nullable
    private ChargingLocation buildLocationFromForm(@NonNull String uid) {
        FragmentAddEditLocationBinding binding = getBinding();
        String placeName = textOf(binding.etPlaceName);
        String address = textOf(binding.etAddress);

        boolean isValid = true;
        binding.etPlaceName.setError(null);
        binding.etAddress.setError(null);
        if (placeName.isEmpty()) {
            binding.etPlaceName.setError(getString(R.string.contributor_error_place_name_required));
            isValid = false;
        }
        if (address.isEmpty()) {
            binding.etAddress.setError(getString(R.string.contributor_error_address_required));
            isValid = false;
        }
        if (!isValid) return null;

        ChargingLocation location = new ChargingLocation();
        location.setCreatedByUid(uid);
        location.setPlaceName(placeName);
        location.setAddress(address);
        location.setNeighbourhood(emptyToNull(textOf(binding.etNeighbourhood)));
        location.setDescription(emptyToNull(textOf(binding.etDescription)));
        location.setLatitude(TEMP_LATITUDE);
        location.setLongitude(TEMP_LONGITUDE);
        location.setHasSeat(binding.swHasSeat.isChecked());
        location.setAvailable(binding.swAvailable.isChecked());
        // createdAt / updatedAt stay null so @ServerTimestamp sets the server time.
        return location;
    }

    private void uploadPhotoThenWrite(@NonNull String locationId,
                                      @NonNull ChargingLocation location,
                                      @NonNull Uri photoUri) {
        String mimeType = requireContext().getContentResolver().getType(photoUri);
        if (mimeType == null) {
            mimeType = DEFAULT_PHOTO_MIME_TYPE;
        }

        photoStorageRepository.uploadPhoto(locationId, photoUri, mimeType)
                .addOnSuccessListener(downloadUrl -> {
                    location.setPhotoUrl(downloadUrl.toString());
                    location.setPhotoPath(ChargingLocation.photoPathFor(locationId));
                    writeLocation(locationId, location, true);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to upload photo", e);
                    onSaveFailed(R.string.photo_upload_failed);
                });
    }

    private void writeLocation(@NonNull String locationId,
                               @NonNull ChargingLocation location,
                               boolean photoUploaded) {
        locationRepository.createLocation(locationId, location)
                .addOnSuccessListener(unused -> {
                    hideLoading();
                    showToast(R.string.contributor_save_success);
                    if (getView() != null) {
                        navController.popBackStack();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to create location", e);
                    if (photoUploaded) {
                        // Remove the photo so it does not remain without a location document.
                        photoStorageRepository.deletePhoto(locationId)
                                .addOnFailureListener(deleteError ->
                                        Log.w(TAG, "Failed to delete orphaned photo", deleteError));
                    }
                    onSaveFailed(R.string.contributor_save_failed);
                });
    }

    private void onSaveFailed(@StringRes int messageResId) {
        hideLoading();
        showToast(messageResId);
        if (getView() != null) {
            getBinding().btnSaveLocation.setEnabled(true);
        }
    }

    @NonNull
    private static String textOf(@NonNull EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    @Nullable
    private static String emptyToNull(@NonNull String value) {
        return value.isEmpty() ? null : value;
    }
}