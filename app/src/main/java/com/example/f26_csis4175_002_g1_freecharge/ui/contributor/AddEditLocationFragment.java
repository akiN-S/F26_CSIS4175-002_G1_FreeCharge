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
import com.example.f26_csis4175_002_g1_freecharge.util.PhotoLoader;
import com.example.f26_csis4175_002_g1_freecharge.util.PhotoValidator;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;

/**
 * Adds a new location, or edits an existing one when a locationId argument is passed.
 *
 * - Add mode (no argument): generate ID -> upload photo -> create document.
 * - Edit mode (locationId): load the document -> fill the form -> upload a new photo
 *   only if one was chosen -> update the changed fields (createdByUid is never sent).
 */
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

    /** ID of the location being edited. null means Add mode. */
    @Nullable
    private String editingLocationId;

    // Add mode uses the temporary position; Edit mode keeps the saved position.
    private double latitude = TEMP_LATITUDE;
    private double longitude = TEMP_LONGITUDE;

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

        Bundle args = getArguments();
        editingLocationId = args == null ? null : args.getString(MyLocationsFragment.ARG_LOCATION_ID);

        setAppBarTitle(getString(isEditMode()
                ? R.string.contributor_edit_location_title
                : R.string.contributor_add_location_title));

        FragmentAddEditLocationBinding binding = getBinding();
        showSelectedCoordinates();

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

        if (editingLocationId != null) {
            // After rotation the EditTexts and switches restore their own values,
            // so the form is filled from Firestore only on the first creation.
            loadLocationForEdit(editingLocationId, savedInstanceState == null);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedPhotoUri != null) {
            outState.putString(STATE_PHOTO_URI, selectedPhotoUri.toString());
        }
    }

    private boolean isEditMode() {
        return editingLocationId != null;
    }

    private void showSelectedCoordinates() {
        getBinding().tvSelectedLocation.setText(getString(
                R.string.contributor_location_coordinates, latitude, longitude));
    }

    /*
     * Edit mode: load the existing location
     */
    private void loadLocationForEdit(@NonNull String locationId, boolean fillForm) {
        String uid = requireLogin();
        if (uid == null) return;

        getBinding().btnSaveLocation.setEnabled(false); // enabled after the data is shown
        showLoading();

        locationRepository.getLocation(locationId)
                .addOnSuccessListener(snapshot -> onLocationLoaded(snapshot, uid, fillForm))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to load location " + locationId, e);
                    if (getView() == null) return;
                    hideLoading();
                    onLoadFailed();
                });
    }

    private void onLocationLoaded(@NonNull DocumentSnapshot snapshot,
                                  @NonNull String uid,
                                  boolean fillForm) {
        if (getView() == null) return;
        hideLoading();

        ChargingLocation location = snapshot.toObject(ChargingLocation.class);
        // Deleted location, or someone else's (the rules would reject the update anyway).
        if (location == null || !location.isOwnedBy(uid)) {
            onLoadFailed();
            return;
        }

        latitude = location.getLatitude();
        longitude = location.getLongitude();
        showSelectedCoordinates();

        FragmentAddEditLocationBinding binding = getBinding();
        if (fillForm) {
            binding.etPlaceName.setText(location.getPlaceName());
            binding.etAddress.setText(location.getAddress());
            binding.etNeighbourhood.setText(location.getNeighbourhood());
            binding.etDescription.setText(location.getDescription());
            binding.swHasSeat.setChecked(location.getHasSeat());
            binding.swAvailable.setChecked(location.isAvailable());
        }

        // A newly chosen photo takes priority over the saved one.
        if (selectedPhotoUri == null && location.hasPhoto()) {
            PhotoLoader.load(binding.ivPhotoPreview, location.getPhotoUrl());
        }

        binding.btnSaveLocation.setEnabled(true);
    }

    private void onLoadFailed() {
        showToast(R.string.contributor_load_location_failed);
        navController.popBackStack();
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
     * Add:  generate ID -> upload photo -> create document -> delete photo if the write fails.
     * Edit: upload photo (same path, overwrites) if a new one was chosen -> update document.
     */
    private void saveLocation() {
        String uid = requireLogin();
        if (uid == null) return;

        ChargingLocation location = buildLocationFromForm(uid);
        if (location == null) return; // validation failed

        String locationId = isEditMode() ? editingLocationId : locationRepository.newLocationId();

        getBinding().btnSaveLocation.setEnabled(false); // prevent double taps
        showLoading();

        if (selectedPhotoUri == null) {
            writeLocation(locationId, location, false); // photo is optional / unchanged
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
        location.setCreatedByUid(uid); // used on create only; updateLocation() never sends it
        location.setPlaceName(placeName);
        location.setAddress(address);
        location.setNeighbourhood(emptyToNull(textOf(binding.etNeighbourhood)));
        location.setDescription(emptyToNull(textOf(binding.etDescription)));
        location.setLatitude(latitude);
        location.setLongitude(longitude);
        location.setHasSeat(binding.swHasSeat.isChecked());
        location.setAvailable(binding.swAvailable.isChecked());
        // createdAt / updatedAt stay null so @ServerTimestamp sets the server time.
        // photoUrl / photoPath stay null unless a new photo is uploaded.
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
        Task<Void> writeTask = isEditMode()
                ? locationRepository.updateLocation(locationId, location)
                : locationRepository.createLocation(locationId, location);

        writeTask
                .addOnSuccessListener(unused -> {
                    hideLoading();
                    showToast(R.string.contributor_save_success);
                    if (getView() != null) {
                        navController.popBackStack();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to save location", e);
                    // Add mode only: remove the photo so it does not remain without a document.
                    // In Edit mode the photo path is still referenced by the existing document.
                    if (photoUploaded && !isEditMode()) {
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