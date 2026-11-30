package com.example.f26_csis4175_002_g1_freecharge.util;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;

/**
 * Checks a picked photo before upload: image MIME type only, up to 5 MB.
 * storage.rules enforces the same limits on the server.
 */
public final class PhotoValidator {

    public static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;

    public enum Result {
        VALID,
        NOT_IMAGE,
        TOO_LARGE,
        UNREADABLE
    }

    private PhotoValidator() {
        // Utility class
    }

    @NonNull
    public static Result validate(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        String mimeType = resolver.getType(uri);
        if (mimeType == null || !mimeType.startsWith("image/")) {
            return Result.NOT_IMAGE;
        }

        try (Cursor cursor = resolver.query(
                uri, new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) {
                return Result.UNREADABLE;
            }
            int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
            if (sizeIndex < 0 || cursor.isNull(sizeIndex)) {
                // Size unknown: allow it here. storage.rules still rejects files over 5 MB.
                return Result.VALID;
            }
            return cursor.getLong(sizeIndex) > MAX_SIZE_BYTES ? Result.TOO_LARGE : Result.VALID;
        } catch (SecurityException | IllegalArgumentException e) {
            return Result.UNREADABLE;
        }
    }
}
