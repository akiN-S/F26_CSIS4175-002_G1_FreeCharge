# Android Naming Conventions (Java)

A reference guide to the naming conventions used in Android app development with **Java**. Each element has **one** prefix or pattern so the rules stay simple and consistent. Field names follow the Google Java Style Guide (no `m` / `s` prefixes).

---

## Table of Contents

1. [General Principles](#1-general-principles)
2. [Classes and Interfaces](#2-classes-and-interfaces)
3. [Methods](#3-methods)
4. [Fields and Variables](#4-fields-and-variables)
5. [Constants](#5-constants)
6. [Resource Files](#6-resource-files)
7. [View IDs](#7-view-ids)
8. [Resource Values (strings, colors, dimens, styles)](#8-resource-values)
9. [Database (Room / SQLite / Firebase)](#9-database-room--sqlite--firebase)
10. [Quick Reference Table](#10-quick-reference-table)

---

## 1. General Principles

- **Be descriptive, not short.** `userProfileImage` is better than `upi` or `img1`.
- **Use English** for all identifiers.
- **Avoid abbreviations** unless they are universally understood (`id`, `url`, `db`).
- **Treat acronyms as words** in camel case: `HttpClient`, `userId`, `parseJson()` — not `HTTPClient`, `userID`, `parseJSON()`.

| Style | Example | Used for |
|---|---|---|
| `PascalCase` | `MainActivity` | Classes, interfaces, enums |
| `camelCase` | `userName` | Methods, fields, local variables, parameters |
| `UPPER_SNAKE_CASE` | `MAX_RETRY_COUNT` | Constants (`static final`), enum values |
| `camelCase` (view IDs) | `tvTitle` | View IDs (`android:id`) |
| `lower_snake_case` | `activity_main.xml` | Resource files, resource names |

---

## 2. Classes and Interfaces

Use **PascalCase**: a noun plus a **suffix that describes its role**. One top-level class per `.java` file, and the file name matches the class name (`MainActivity.java`).

| Component | Pattern | Example |
|---|---|---|
| Activity | `<Feature>Activity` | `MainActivity` |
| Fragment | `<Feature>Fragment` | `ProfileFragment` |
| DialogFragment | `<Purpose>DialogFragment` | `ConfirmDeleteDialogFragment` |
| ViewModel | `<Feature>ViewModel` | `HomeViewModel` |
| RecyclerView Adapter | `<Item>Adapter` | `NoteAdapter` |
| ViewHolder | `<Item>ViewHolder` | `NoteViewHolder` |
| Room DAO | `<Entity>Dao` | `NoteDao` |
| Room Database | `<App>Database` | `NotesDatabase` |
| Model / Room Entity | singular noun | `Note` |
| Retrofit interface | `<Name>Api` | `WeatherApi` |

---

## 3. Methods

Use **camelCase**, starting with a **verb**.

| Purpose | Pattern | Example |
|---|---|---|
| Action | `<verb><Noun>()` | `saveNote()`, `loadUsers()` |
| Getter | `get<Name>()` | `getUserName()` |
| Setter | `set<Name>()` | `setUserName(String userName)` |
| Boolean getter / check | `is<Condition>()` | `isValidEmail()`, `isLoggedIn()` |
| Event handler | `on<Event>()` | `onSaveClicked()` |
| Listener setter | `setOn<Event>Listener()` | `setOnNoteClickListener()` |
| Fragment factory | `newInstance()` | `ProfileFragment.newInstance(userId)` |
| Activity Intent factory | `newIntent()` | `DetailActivity.newIntent(context, noteId)` |
| Conversion | `to<Type>()` | `toJson()` |
| Setup (Activity / Fragment) | `setup<Thing>()` | `setupRecyclerView()` |
| Observe LiveData | `observe<Data>()` | `observeNotes()` |

### Fragment `newInstance()`

```java
public static ProfileFragment newInstance(long userId) {
    ProfileFragment fragment = new ProfileFragment();
    Bundle args = new Bundle();
    args.putLong(ARG_USER_ID, userId);
    fragment.setArguments(args);
    return fragment;
}
```

### Activity `newIntent()`

```java
public static Intent newIntent(Context context, long noteId) {
    Intent intent = new Intent(context, DetailActivity.class);
    intent.putExtra(EXTRA_NOTE_ID, noteId);
    return intent;
}
```

---

## 4. Fields and Variables

All fields, local variables, and parameters use plain **camelCase** with **no prefixes**. When a parameter has the same name as a field, use `this.`.

```java
public class HomeActivity extends AppCompatActivity {

    private static final String TAG = "HomeActivity";

    private RecyclerView notesRecyclerView;
    private NoteAdapter noteAdapter;
    private boolean isLoading;

    private void setLoading(boolean isLoading) {
        this.isLoading = isLoading;
    }
}
```

### Rules

| Kind | Pattern | Example |
|---|---|---|
| Boolean | `is<Condition>` | `isLoading`, `isEnabled` |
| Collection | plural noun | `notes`, `selectedIds` |
| View reference | `<description><ViewType>` | `titleTextView`, `saveButton`, `notesRecyclerView` |

✅ `isLoading`  ❌ `loading`, `flag`, `mIsLoading`
✅ `notes`  ❌ `noteList`, `mNotes`
✅ `saveButton`  ❌ `btnSave`, `mSaveButton`

### LiveData in a ViewModel

```java
public class HomeViewModel extends ViewModel {

    private final MutableLiveData<List<Note>> notes = new MutableLiveData<>();

    public LiveData<List<Note>> getNotes() {
        return notes;
    }
}
```

---

## 5. Constants

Use **UPPER_SNAKE_CASE** with `static final`. Define a constant in the class that owns it; put constants shared across many classes in a `<Topic>Constants` class.

```java
public class DetailActivity extends AppCompatActivity {

    private static final String TAG = "DetailActivity";
    public static final String EXTRA_NOTE_ID = "com.example.notesapp.EXTRA_NOTE_ID";
    private static final int REQUEST_CODE_CAMERA = 1001;
}
```

> `TAG` is always a string literal equal to the class name.

### Constant prefixes

| Prefix | Used for | Example |
|---|---|---|
| `EXTRA_` | Intent extras | `EXTRA_NOTE_ID` |
| `ARG_` | Fragment arguments | `ARG_USER_ID` |
| `KEY_` | SharedPreferences and Bundle keys | `KEY_DARK_MODE` |
| `PREF_` | SharedPreferences file names | `PREF_SETTINGS` |
| `ACTION_` | Intent actions | `ACTION_START_SYNC` |
| `REQUEST_CODE_` | Request codes | `REQUEST_CODE_PERMISSION` |
| `CHANNEL_ID_` | Notification channel IDs | `CHANNEL_ID_REMINDERS` |
| `NOTIFICATION_ID_` | Notification IDs | `NOTIFICATION_ID_SYNC` |
| `MSG_` | Handler message `what` values | `MSG_UPDATE_PROGRESS` |
| `COLLECTION_` | Firestore collection names | `COLLECTION_USERS` |
| `FIELD_` | Firestore field names | `FIELD_CREATED_AT` |

---

## 6. Resource Files

All resource file names are **lower_snake_case**. Android does not allow uppercase letters or hyphens in resource names.

### Layouts (`res/layout/`)

The layout name mirrors the class that uses it.

| Component | Pattern | Example |
|---|---|---|
| Activity | `activity_<name>` | `activity_main.xml` (`MainActivity`) |
| Fragment | `fragment_<name>` | `fragment_profile.xml` (`ProfileFragment`) |
| DialogFragment | `dialog_<name>` | `dialog_confirm_delete.xml` |
| RecyclerView item | `item_<name>` | `item_note.xml` (`NoteViewHolder`) |
| Custom view | `view_<name>` | `view_circular_progress.xml` |
| `<include>` layout | `layout_<name>` | `layout_toolbar.xml` |

### Drawables (`res/drawable/`)

| Type | Prefix | Example |
|---|---|---|
| Icon | `ic_` | `ic_add.xml` |
| Background | `bg_` | `bg_button_rounded.xml` |
| Image / illustration | `img_` | `img_onboarding_welcome.png` |
| Selector (state list) | `selector_` | `selector_tab.xml` |
| Shape | `shape_` | `shape_circle.xml` |

### Other directories

| Directory | Pattern | Example |
|---|---|---|
| `menu/` | `menu_<screen>` | `menu_main.xml` |
| `navigation/` | `nav_graph` | `nav_graph.xml` |
| `anim/` | `<effect>_<direction>` | `slide_in_right.xml` |
| `raw/` | `<description>` | `notification_sound.mp3` |
| `font/` | `<family>_<weight>` | `roboto_bold.ttf` |
| `mipmap/` | `ic_launcher` | `ic_launcher.png` |

---

## 7. View IDs

Pattern: **`<prefix><Description>`** in camelCase (lowercase prefix, then each word capitalized).

| View | Prefix | Example |
|---|---|---|
| TextView | `tv` | `tvTitle` |
| EditText | `et` | `etEmail` |
| Button | `btn` | `btnSave` |
| ImageView | `iv` | `ivAvatar` |
| ImageButton | `ib` | `ibClose` |
| RecyclerView | `rv` | `rvNotes` |
| CheckBox | `cb` | `cbRememberMe` |
| RadioButton | `rb` | `rbOptionA` |
| Switch | `sw` | `swNotifications` |
| Spinner | `sp` | `spCategory` |
| ProgressBar | `pb` | `pbLoading` |
| SeekBar | `sb` | `sbVolume` |
| Layout container (any ViewGroup) | `layout` | `layoutHeader` |
| Fragment container | `container` | `containerMain` |
| Toolbar | `toolbar` | `toolbar` |
| FloatingActionButton | `fab` | `fabAddNote` |
| Menu item | `action` | `actionSettings` |

Inside an `item_*.xml` layout, include the item name in the ID so it stays unique across the project: `tvNoteTitle`, not `tvTitle`.

---

## 8. Resource Values

### Strings (`strings.xml`)

Pattern: **`<category>_<description>`**

| Category prefix | Used for | Example |
|---|---|---|
| `<screen>_` | Text specific to one screen | `login_title`, `login_hint_email` |
| `action_` | Button and menu labels | `action_save`, `action_delete` |
| `error_` | Error messages | `error_network` |
| `message_` | Toasts and snackbars | `message_note_saved` |
| `dialog_` | Dialog titles and bodies | `dialog_delete_title` |
| `notification_` | Notification text and channel names | `notification_channel_reminders` |
| `cd_` | Content descriptions | `cd_add_note` |

```xml
<string name="app_name">Notes</string>
<string name="action_save">Save</string>
<string name="error_network">No internet connection</string>
<string name="message_welcome">Welcome, %1$s!</string>
<string name="cd_add_note">Add note</string>
```

### Colors (`colors.xml`)

Pattern: **`color_<role>`** — name by what the color is used for, not by how it looks.

```xml
<color name="color_primary">#2196F3</color>
<color name="color_on_primary">#FFFFFF</color>
<color name="color_background">#F5F5F5</color>
<color name="color_text_primary">#DE000000</color>
<color name="color_error">#D32F2F</color>
```

❌ `<color name="red">`, `<color name="blue_500">`

### Dimensions (`dimens.xml`)

Pattern: **`<category>_<size or target>`**

```xml
<dimen name="spacing_small">8dp</dimen>
<dimen name="spacing_medium">16dp</dimen>
<dimen name="spacing_large">24dp</dimen>
<dimen name="text_size_body">14sp</dimen>
<dimen name="text_size_title">20sp</dimen>
<dimen name="icon_size_default">24dp</dimen>
<dimen name="corner_radius_card">12dp</dimen>
```

### Styles and Themes (`themes.xml`)

Pattern: **`<Type>.<AppName>.<Variant>`** in PascalCase, using dots for inheritance.

```xml
<style name="Theme.NotesApp" parent="Theme.Material3.DayNight.NoActionBar" />
<style name="Widget.NotesApp.Button.Primary" parent="Widget.Material3.Button" />
<style name="TextAppearance.NotesApp.Headline" parent="TextAppearance.Material3.HeadlineSmall" />
```

---

## 9. Database (Room / SQLite / Firebase)

### Room

| Item | Pattern | Example |
|---|---|---|
| Entity class | PascalCase, singular | `Note` |
| Table name | lower_snake_case, plural | `notes` |
| Column name | lower_snake_case | `created_at` |
| DAO query | `get<Data>()` | `getAllNotes()` |
| DAO insert / update / delete | `insert<Entity>()` / `update<Entity>()` / `delete<Entity>()` | `insertNote()` |

```java
@Entity(tableName = "notes")
public class Note {

    @PrimaryKey(autoGenerate = true)
    private long id;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "created_at")
    private long createdAt;

    // getters and setters...
}

@Dao
public interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY created_at DESC")
    LiveData<List<Note>> getAllNotes();

    @Insert
    void insertNote(Note note);

    @Update
    void updateNote(Note note);

    @Delete
    void deleteNote(Note note);
}
```

### SQLite (Contract class)

Pattern: `<App>Contract` with a nested `<Entity>Entry` class; column constants use `COLUMN_`.

```java
public final class NotesContract {

    private NotesContract() {}

    public static class NoteEntry implements BaseColumns {
        public static final String TABLE_NAME = "notes";
        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_CREATED_AT = "created_at";
    }
}
```

### Firebase (Firestore / Realtime Database)

| Item | Pattern | Example |
|---|---|---|
| Collection | lowercase, plural | `users`, `notes` |
| Document field | camelCase (matches Java getters) | `displayName`, `createdAt` |
| Name constants | `FirestoreConstants` class | `COLLECTION_USERS`, `FIELD_CREATED_AT` |

```java
public final class FirestoreConstants {

    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_NOTES = "notes";
    public static final String FIELD_CREATED_AT = "createdAt";

    private FirestoreConstants() {}
}
```

Firestore model classes need a public no-argument constructor and `get<Name>()` getters.

---

## 10. Quick Reference Table

| Element | Pattern | Example |
|---|---|---|
| Class | PascalCase + role suffix | `NoteAdapter` |
| Method | camelCase, verb first | `loadNotes()` |
| Getter / Setter | `get<Name>()` / `set<Name>()` | `getTitle()` |
| Boolean method | `is<Condition>()` | `isLoggedIn()` |
| Field / variable | camelCase, no prefix | `noteAdapter` |
| Boolean field | `is<Condition>` | `isLoading` |
| View field | `<description><ViewType>` | `titleTextView` |
| Constant | `static final` UPPER_SNAKE_CASE | `EXTRA_NOTE_ID` |
| Layout | `<type>_<name>` | `activity_main.xml` |
| RecyclerView item layout | `item_<name>` | `item_note.xml` |
| Drawable | `ic_` / `bg_` / `img_` / `selector_` / `shape_` | `ic_delete.xml` |
| View ID | `<prefix><Description>` | `tvNoteTitle` |
| String | `<category>_<description>` | `error_network` |
| Color | `color_<role>` | `color_primary` |
| Dimension | `<category>_<size>` | `spacing_medium` |
| Style / Theme | `<Type>.<AppName>.<Variant>` | `Theme.NotesApp` |
| Table | lower_snake_case, plural | `notes` |
| Column | lower_snake_case | `created_at` |
| Firestore collection | lowercase, plural | `users` |
| Firestore field | camelCase | `createdAt` |

---

## References

- [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html)
- [App resources overview](https://developer.android.com/guide/topics/resources/providing-resources)
- [Save data in a local database using Room](https://developer.android.com/training/data-storage/room)
