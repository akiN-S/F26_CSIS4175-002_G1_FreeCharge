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
import androidx.core.content.FileProvider;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.LocationRepository;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.PhotoStorageRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentAddEditLocationBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.example.f26_csis4175_002_g1_freecharge.ui.map.MapPickerFragment;
import com.example.f26_csis4175_002_g1_freecharge.util.PhotoLoader;
import com.example.f26_csis4175_002_g1_freecharge.util.PhotoValidator;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;

import java.io.File;

/**
 * Adds a new location, or edits an existing one when a locationId argument is passed.
 *
 * - Add mode (no argument): pick a position on the map -> generate ID -> upload photo
 *   -> create document.
 * - Edit mode (locationId): load the document once -> fill the form -> upload a new photo
 *   only if one was chosen -> update the changed fields (createdByUid is never sent).
 */
public class AddEditLocationFragment extends BaseFragment<FragmentAddEditLocationBinding> {

    private static final String TAG = "AddEditLocation";
    private static final String DEFAULT_PHOTO_MIME_TYPE = "image/jpeg";
    private static final String IMAGE_MIME_FILTER = "image/*";
    // Must match the authority in AndroidManifest.xml and the folder in res/xml/file_paths.xml.
    private static final String FILE_PROVIDER_SUFFIX = ".fileprovider";
    private static final String CAMERA_DIR = "camera";

    // Keys for onSaveInstanceState (rotation / process recreation)
    private static final String STATE_PHOTO_URI = "selectedPhotoUri";
    private static final String STATE_LATITUDE = "selectedLatitude";
    private static final String STATE_LONGITUDE = "selectedLongitude";
    private static final String STATE_FORM_LOADED = "formLoaded";
    private static final String STATE_SAVED_PHOTO_URL = "savedPhotoUrl";
    private static final String STATE_CAMERA_URI = "pendingCameraUri";

    private final LocationRepository locationRepository = new LocationRepository();
    private final PhotoStorageRepository photoStorageRepository = new PhotoStorageRepository();

    /** ID of the location being edited. null means Add mode. */
    @Nullable
    private String editingLocationId;

    /** Position chosen in MapPickerFragment (or loaded in Edit mode). Required before saving. */
    @Nullable
    private LatLng selectedLocation;

    /** Photo chosen in the picker. Uploaded only when the user taps Save. */
    @Nullable
    private Uri selectedPhotoUri;

    /** File the camera app writes to. Kept until the camera returns. */
    @Nullable
    private Uri pendingCameraUri;

    /** Edit mode: photo URL already saved in Firestore, shown when no new photo is chosen. */
    @Nullable
    private String savedPhotoUrl;

    /**
     * Edit mode: true after the form has been filled from Firestore.
     * The form is filled only once, so returning from the map picker or rotating the screen
     * keeps the user's edits and the newly picked position.
     */
    private boolean formLoaded;

    // Registered as a field so it is created before the fragment is started.
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    // Fallback for devices without the system photo picker (ACTION_GET_CONTENT).
    private final ActivityResultLauncher<String> getContentLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPhotoPicked);

    // The camera app saves the full-size image to the Uri passed to launch().
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), this::onPhotoTaken);

    @NonNull
    @Override
    protected FragmentAddEditLocationBinding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentAddEditLocationBinding.inflate(inflater, container, false);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle args = getArguments();
        editingLocationId = args == null ? null : args.getString(MyLocationsFragment.ARG_LOCATION_ID);

        // Restore state after rotation or process recreation.
        // Returning from the map picker keeps this instance, so the fields are still set.
        if (savedInstanceState != null) {
            String savedUri = savedInstanceState.getString(STATE_PHOTO_URI);
            if (savedUri != null) {
                selectedPhotoUri = Uri.parse(savedUri);
            }
            if (savedInstanceState.containsKey(STATE_LATITUDE)
                    && savedInstanceState.containsKey(STATE_LONGITUDE)) {
                selectedLocation = new LatLng(
                        savedInstanceState.getDouble(STATE_LATITUDE),
                        savedInstanceState.getDouble(STATE_LONGITUDE));
            }
            formLoaded = savedInstanceState.getBoolean(STATE_FORM_LOADED, false);
            savedPhotoUrl = savedInstanceState.getString(STATE_SAVED_PHOTO_URL);
            // The process can be killed while the camera app is open.
            String cameraUri = savedInstanceState.getString(STATE_CAMERA_URI);
            if (cameraUri != null) {
                pendingCameraUri = Uri.parse(cameraUri);
            }
        }

        // Receive the position from MapPickerFragment.
        // Delivered when this fragment is started again, after its view is recreated.
        getParentFragmentManager().setFragmentResultListener(
                MapPickerFragment.REQUEST_KEY, this, (requestKey, result) -> {
                    selectedLocation = new LatLng(
                            result.getDouble(MapPickerFragment.RESULT_LATITUDE),
                            result.getDouble(MapPickerFragment.RESULT_LONGITUDE));
                    if (getView() != null) {
                        showSelectedLocation();
                    }
                });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setAppBarTitle(getString(isEditMode()
                ? R.string.contributor_edit_location_title
                : R.string.contributor_add_location_title));

        FragmentAddEditLocationBinding binding = getBinding();
        showSelectedLocation();
        showPhotoPreview();

        binding.btnPickLocation.setOnClickListener(v -> openMapPicker());
        binding.btnSelectPhoto.setOnClickListener(v -> choosePhotoSource());
        binding.btnSaveLocation.setOnClickListener(v -> saveLocation());

        // EditTexts and switches restore their own values when the view is recreated,
        // so Firestore data is applied to the form only once.
        if (editingLocationId != null && !formLoaded) {
            loadLocationForEdit(editingLocationId);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedPhotoUri != null) {
            outState.putString(STATE_PHOTO_URI, selectedPhotoUri.toString());
        }
        if (selectedLocation != null) {
            outState.putDouble(STATE_LATITUDE, selectedLocation.latitude);
            outState.putDouble(STATE_LONGITUDE, selectedLocation.longitude);
        }
        outState.putBoolean(STATE_FORM_LOADED, formLoaded);
        if (savedPhotoUrl != null) {
            outState.putString(STATE_SAVED_PHOTO_URL, savedPhotoUrl);
        }
        if (pendingCameraUri != null) {
            outState.putString(STATE_CAMERA_URI, pendingCameraUri.toString());
        }
    }

    private boolean isEditMode() {
        return editingLocationId != null;
    }

    private void showSelectedLocation() {
        FragmentAddEditLocationBinding binding = getBinding();
        if (selectedLocation == null) {
            binding.tvSelectedLocation.setText(R.string.contributor_location_not_selected);
        } else {
            binding.tvSelectedLocation.setText(getString(R.string.contributor_location_coordinates,
                    selectedLocation.latitude, selectedLocation.longitude));
        }
    }

    /** A newly chosen photo takes priority over the saved one. */
    private void showPhotoPreview() {
        FragmentAddEditLocationBinding binding = getBinding();
        if (selectedPhotoUri != null) {
            binding.ivPhotoPreview.setImageURI(selectedPhotoUri);
        } else if (savedPhotoUrl != null) {
            PhotoLoader.load(binding.ivPhotoPreview, savedPhotoUrl);
        }
    }

    /*
     * Map picker
     */
    private void openMapPicker() {
        Bundle args = new Bundle();
        if (selectedLocation != null) {
            // Open the map at the current position
            args.putDouble(MapPickerFragment.ARG_LATITUDE, selectedLocation.latitude);
            args.putDouble(MapPickerFragment.ARG_LONGITUDE, selectedLocation.longitude);
        }
        navController.navigate(R.id.action_addEditLocationFragment_to_mapPickerFragment, args);
    }

    /*
     * Edit mode: load the existing location (once)
     */
    private void loadLocationForEdit(@NonNull String locationId) {
        String uid = requireLogin();
        if (uid == null) return;

        getBinding().btnSaveLocation.setEnabled(false); // enabled after the data is shown
        showLoading();

        locationRepository.getLocation(locationId)
                .addOnSuccessListener(snapshot -> onLocationLoaded(snapshot, uid))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to load location " + locationId, e);
                    if (getView() == null) return;
                    hideLoading();
                    onLoadFailed();
                });
    }

    private void onLocationLoaded(@NonNull DocumentSnapshot snapshot, @NonNull String uid) {
        if (getView() == null) return;
        hideLoading();

        ChargingLocation location = snapshot.toObject(ChargingLocation.class);
        // Deleted location, or someone else's (the rules would reject the update anyway).
        if (location == null || !location.isOwnedBy(uid)) {
            onLoadFailed();
            return;
        }

        formLoaded = true;

        // Keep a position the user already picked; otherwise use the saved one.
        if (selectedLocation == null) {
            selectedLocation = new LatLng(location.getLatitude(), location.getLongitude());
        }
        showSelectedLocation();

        FragmentAddEditLocationBinding binding = getBinding();
        binding.etPlaceName.setText(location.getPlaceName());
        binding.etAddress.setText(location.getAddress());
        binding.etNeighbourhood.setText(location.getNeighbourhood());
        binding.etDescription.setText(location.getDescription());
        binding.swHasSeat.setChecked(location.getHasSeat());
        binding.swAvailable.setChecked(location.isAvailable());

        savedPhotoUrl = location.hasPhoto() ? location.getPhotoUrl() : null;
        showPhotoPreview();

        binding.btnSaveLocation.setEnabled(true);
    }

    private void onLoadFailed() {
        showToast(R.string.contributor_load_location_failed);
        navController.popBackStack();
    }

    /*
     * Photo source: camera or gallery
     */
    private void choosePhotoSource() {
        String[] options = {
                getString(R.string.photo_source_camera),
                getString(R.string.photo_source_gallery)
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.photo_source_title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        openCamera();
                    } else {
                        openPhotoPicker();
                    }
                })
                .show();
    }

    /*
     * Camera
     * No CAMERA permission is needed because the system camera app takes the photo.
     * (If CAMERA is ever declared in the manifest, it must be requested at runtime.)
     */
    private void openCamera() {
        Uri uri = createCameraPhotoUri();
        if (uri == null) {
            showToast(R.string.camera_unavailable);
            return;
        }
        pendingCameraUri = uri;
        try {
            takePictureLauncher.launch(uri);
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "No camera app available", e);
            pendingCameraUri = null;
            showToast(R.string.camera_unavailable);
        }
    }

    /** Creates an empty file in the app cache and returns a content:// Uri for the camera app. */
    @Nullable
    private Uri createCameraPhotoUri() {
        File dir = new File(requireContext().getCacheDir(), CAMERA_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            Log.w(TAG, "Could not create " + dir);
            return null;
        }
        // A new name each time, so the preview does not show a cached old image.
        File file = new File(dir, "capture_" + System.currentTimeMillis() + ".jpg");
        return FileProvider.getUriForFile(requireContext(),
                requireContext().getPackageName() + FILE_PROVIDER_SUFFIX, file);
    }

    private void onPhotoTaken(boolean success) {
        Uri uri = pendingCameraUri;
        pendingCameraUri = null;
        if (!success || uri == null) return; // The user cancelled the camera
        onPhotoPicked(uri); // same validation and preview as a picked photo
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
            showPhotoPreview();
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

    /** Returns null and shows errors when required fields or the position are missing. */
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
        LatLng position = selectedLocation; // local copy for null-safety
        if (position == null) {
            showToast(R.string.contributor_error_location_required);
            isValid = false;
        }
        if (!isValid || position == null) return null;

        ChargingLocation location = new ChargingLocation();
        location.setCreatedByUid(uid); // used on create only; updateLocation() never sends it
        location.setPlaceName(placeName);
        location.setAddress(address);
        location.setNeighbourhood(emptyToNull(textOf(binding.etNeighbourhood)));
        location.setDescription(emptyToNull(textOf(binding.etDescription)));
        location.setLatitude(position.latitude);
        location.setLongitude(position.longitude);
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