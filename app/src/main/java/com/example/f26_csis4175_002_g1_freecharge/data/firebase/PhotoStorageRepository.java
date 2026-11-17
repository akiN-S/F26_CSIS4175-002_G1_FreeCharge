package com.example.f26_csis4175_002_g1_freecharge.data.firebase;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;
import com.google.android.gms.tasks.Task;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;

/**
 * Uploads, replaces, and deletes the single photo of a location:
 * Storage path locations/{locationId}/photo1.jpg.
 * Callers must require login and handle Task failures.
 */
public class PhotoStorageRepository {
    private final FirebaseStorage storage = FirebaseStorage.getInstance();

    /**
     * Uploads the image to locations/{locationId}/photo1.jpg and returns its download URL.
     * Uploading to the same path again replaces the existing photo.
     * The content type is sent so storage.rules can check that the file is an image.
     */
    @NonNull
    public Task<Uri> uploadPhoto(@NonNull String locationId,
                                 @NonNull Uri photoUri,
                                 @NonNull String mimeType) {
        StorageReference photoRef = photoRefFor(locationId);
        StorageMetadata metadata = new StorageMetadata.Builder()
                .setContentType(mimeType)
                .build();

        return photoRef.putFile(photoUri, metadata)
                .continueWithTask(uploadTask -> {
                    if (!uploadTask.isSuccessful()) {
                        Exception e = uploadTask.getException();
                        throw e != null ? e : new IllegalStateException("Photo upload was cancelled");
                    }
                    return photoRef.getDownloadUrl();
                });
    }

    /** Deletes locations/{locationId}/photo1.jpg. */
    @NonNull
    public Task<Void> deletePhoto(@NonNull String locationId) {
        return photoRefFor(locationId).delete();
    }

    @NonNull
    private StorageReference photoRefFor(@NonNull String locationId) {
        return storage.getReference(ChargingLocation.photoPathFor(locationId));
    }
}
