package com.example.f26_csis4175_002_g1_freecharge.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;

/**
 * Firestore document: locations/{locationId}
 *
 * <p>See DESIGN.md section 6.3. Field names must match the Firestore field names exactly.
 * Firestore maps this class automatically, so it needs a public no-argument constructor
 * and a getter/setter pair for every stored field.</p>
 *
 * <p>Notes:</p>
 * <ul>
 *   <li>{@code id} is the document ID (via {@link DocumentId}). It is filled in when reading
 *       and is never written as a field.</li>
 *   <li>{@code createdAt} / {@code updatedAt} use {@link ServerTimestamp}: when the value is
 *       {@code null} at write time, Firestore stores the server time.</li>
 *   <li>For edits, use {@code update()} with a field map and
 *       {@code FieldValue.serverTimestamp()} for {@code updatedAt}. Never send
 *       {@code createdByUid} on edit (DESIGN.md 6.7).</li>
 * </ul>
 */
public class ChargingLocation {

    // ---- Collection and Storage paths ----
    public static final String COLLECTION = "locations";
    public static final String PHOTO_FILE_NAME = "photo1.jpg";

    // ---- Firestore field names (use these in queries and update maps) ----
    public static final String FIELD_CREATED_BY_UID = "createdByUid";
    public static final String FIELD_PLACE_NAME = "placeName";
    public static final String FIELD_ADDRESS = "address";
    public static final String FIELD_NEIGHBOURHOOD = "neighbourhood";
    public static final String FIELD_LATITUDE = "latitude";
    public static final String FIELD_LONGITUDE = "longitude";
    public static final String FIELD_DESCRIPTION = "description";
    public static final String FIELD_HAS_SEAT = "hasSeat";
    public static final String FIELD_IS_AVAILABLE = "isAvailable";
    public static final String FIELD_PHOTO_URL = "photoUrl";
    public static final String FIELD_PHOTO_PATH = "photoPath";
    public static final String FIELD_CREATED_AT = "createdAt";
    public static final String FIELD_UPDATED_AT = "updatedAt";

    private String id;
    private String createdByUid;
    private String placeName;
    private String address;
    private String neighbourhood;
    private double latitude;
    private double longitude;
    private String description;
    private boolean hasSeat;
    private boolean isAvailable;
    private String photoUrl;
    private String photoPath;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    /** Required by Firestore for automatic deserialization. */
    public ChargingLocation() {
    }

    // ---- Helpers (not stored in Firestore) ----

    /** Storage path for a location's single photo: locations/{locationId}/photo1.jpg */
    @NonNull
    public static String photoPathFor(@NonNull String locationId) {
        return COLLECTION + "/" + locationId + "/" + PHOTO_FILE_NAME;
    }

    /** True when the given Firebase UID owns this location. */
    public boolean isOwnedBy(@Nullable String uid) {
        return uid != null && uid.equals(createdByUid);
    }

    /** True when this location has a photo to display. */
    @Exclude
    public boolean hasPhoto() {
        return photoUrl != null && !photoUrl.isEmpty();
    }

    // ---- Getters and setters ----

    @DocumentId
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCreatedByUid() {
        return createdByUid;
    }

    public void setCreatedByUid(String createdByUid) {
        this.createdByUid = createdByUid;
    }

    public String getPlaceName() {
        return placeName;
    }

    public void setPlaceName(String placeName) {
        this.placeName = placeName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getNeighbourhood() {
        return neighbourhood;
    }

    public void setNeighbourhood(String neighbourhood) {
        this.neighbourhood = neighbourhood;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    // Getter named getHasSeat() so Firestore maps it to "hasSeat".
    public boolean getHasSeat() {
        return hasSeat;
    }

    public void setHasSeat(boolean hasSeat) {
        this.hasSeat = hasSeat;
    }

    // Without @PropertyName, Firestore would map isAvailable() to "available".
    // The annotation keeps the field name "isAvailable" as defined in DESIGN.md.
    @PropertyName(FIELD_IS_AVAILABLE)
    public boolean isAvailable() {
        return isAvailable;
    }

    @PropertyName(FIELD_IS_AVAILABLE)
    public void setAvailable(boolean available) {
        this.isAvailable = available;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

    @ServerTimestamp
    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @ServerTimestamp
    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
